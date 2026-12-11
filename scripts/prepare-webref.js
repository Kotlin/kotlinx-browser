// Writes the generator's inputs from the webref packages pinned in package-lock.json into the directory given as the
// only argument (Gradle passes generator/build/webref):
//  - webref-idl.json: the Web IDL of every spec in @webref/idl, parsed by webidl2 (spec shortname → definitions);
//  - webref-events.json: @webref/events, the event each `on…` handler receives;
//  - webref-css.json: the properties of @webref/css, for the CSSStyleProperties attributes that CSSOM defines in prose
//    rather than IDL;
//  - bcd-api.json: from @mdn/browser-compat-data (BCD), the MDN page, status and supporting browsers of every Web API
//    interface and of its members, constructors (`Element.Element`), static members (`URL.canParse_static`) and events
//    (`Element.click_event`), for the KDoc of the generated declarations and to mark what not every browser ships.
//    A feature also shipped under another name gets an entry of that name, with the browsers that ship it so, and
//    without an MDN page (`Window.pageXOffset` from `Window.scrollX`, `-webkit-line-clamp` from `line-clamp`). The
//    support of each CSS property (`css.properties.align-content`) is added as the member of `CSSStyleProperties`
//    named after its camel-cased attribute (`alignContent`), without an MDN page: BCD does not list them there.
// Run by `./gradlew :generator:prepareWebref` with the Node.js of gradle-node-plugin; not committed.
// @webref/idl, @webref/events and @webref/css must come from the same webref crawl (compare `npm view <pkg> time`).

import fs from 'node:fs/promises';
import path from 'node:path';
import {listAll as listIdl} from '@webref/idl';
import events from '@webref/events';
import css from '@webref/css';
import {parse} from 'webidl2';
import bcd from '@mdn/browser-compat-data/forLegacyNode';

async function write(outDir, name, value) {
    await fs.writeFile(path.join(outDir, name), JSON.stringify(value, null, 2) + '\n', 'utf-8');
}

/** The browsers whose support counts, each with its mobile version: one per engine (Blink, Gecko, WebKit). */
const BROWSERS = {
    chrome: ['chrome', 'chrome_android'],
    firefox: ['firefox', 'firefox_android'],
    safari: ['safari', 'safari_ios']
};

/**
 * Whether a BCD support statement says the feature ships: in a release (not `preview`), not removed, and not only
 * behind a flag, with a prefix or under another name.
 */
function ships(statement) {
    return [statement ?? []]
        .flat()
        .some(s =>
            typeof s.version_added === 'string' &&
            s.version_added !== 'preview' &&
            !s.version_removed &&
            !s.flags &&
            !s.prefix && !s.alternative_name
        );
}

/**
 * The other names [name] ships under, with the browsers that ship it so: `alternative_name`, and for CSS the
 * `prefix` before the name (`-webkit-line-clamp`).
 */
function aliases(compat, name, css) {
    const result = {};
    for (const [browser, names] of Object.entries(BROWSERS)) {
        for (const statement of names.flatMap(n => [compat.support?.[n] ?? []].flat())) {
            const alias = statement.alternative_name ?? (css && statement.prefix ? statement.prefix + name : null);

            if (alias && ships({...statement, alternative_name: undefined, prefix: undefined})) {
                const browsers = (result[alias] ??= []);
                if (!browsers.includes(browser)) browsers.push(browser);
            }
        }
    }
    return result;
}

/** [aliases] as entries without an MDN page, added to [entries] where they have no entry of their own. */
function addAliases(entries, compat, name, css) {
    for (const [alias, browsers] of Object.entries(aliases(compat, name, css))) {
        entries[alias] ??= {mdnUrl: null, deprecated: compat.status?.deprecated ?? false, browsers};
    }
}

/**
 * What the generator uses of a BCD compat statement: the MDN page, if there is one, whether it is deprecated, and
 * which of [BROWSERS] ship it.
 */
function entry(compat) {
    const browsers = Object.keys(BROWSERS)
        .filter(b => BROWSERS[b].some(name => ships(compat.support?.[name])));
    return {mdnUrl: compat.mdn_url ?? null, deprecated: compat.status?.deprecated ?? false, browsers};
}

async function main() {
    const outDir = process.argv[2];
    if (!outDir) throw new Error('usage: node scripts/prepare-webref.js <output directory>');
    await fs.mkdir(outDir, {recursive: true});

    const idlFiles = await listIdl();
    const idl = {};
    const errors = [];

    const specs = Object.keys(idlFiles).sort();

    for (const spec of specs) {
        try {
            idl[spec] = parse(await idlFiles[spec].text());
        } catch (err) {
            errors.push(`${spec}: ${err.message}`);
        }
    }

    if (errors.length > 0) throw new Error(`webidl2 cannot parse ${errors.length} spec(s):\n${errors.join('\n')}`);
    await write(outDir, 'webref-idl.json', idl);

    await write(outDir, 'webref-events.json', await events.listAll());

    const {properties} = await css.listAll();
    await write(outDir, 'webref-css.json', properties);

    const api = {};
    for (const [name, feature] of Object.entries(bcd.api)) {
        const members = {};
        for (const [key, member] of Object.entries(feature)) {
            if (key !== '__compat' && member.__compat) {
                members[key] = entry(member.__compat);
                addAliases(members, member.__compat, key, false);
            }
        }
        api[name] = {...entry(feature.__compat), members};
    }
    const cssProperties = {};
    for (const [name, property] of Object.entries(bcd.css.properties)) {
        if (property.__compat) {
            cssProperties[name] = {...entry(property.__compat), mdnUrl: null};
            addAliases(cssProperties, property.__compat, name, true);
        }
    }
    // A legacy alias can be recorded on a subfeature of its property: `grid-gap` on `gap.grid_context`. Only aliases
    // webref names as legacy aliases of that property count; others are values (`-webkit-flex` on `display.flex`).
    for (const legacy of properties.filter(p => p.legacyAliasOf && !cssProperties[p.name])) {
        const subfeatures = Object.entries(bcd.css.properties[legacy.legacyAliasOf] ?? {})
            .filter(([key, sub]) => key !== '__compat' && sub.__compat);
        const found = {};
        for (const [key, sub] of subfeatures) addAliases(found, sub.__compat, key, false);
        if (found[legacy.name]) cssProperties[legacy.name] = found[legacy.name];
    }
    const styleProperties = api.CSSStyleProperties.members;
    for (const property of properties) {
        const support = cssProperties[property.name];
        if (!support) continue;
        for (const attribute of property.styleDeclaration ?? []) {
            if (/^[a-z][a-zA-Z0-9]*$/.test(attribute)) styleProperties[attribute] ??= support;
        }
    }
    await write(outDir, 'bcd-api.json', api);

    console.log(`Wrote ${Object.keys(idl).length} specs, events, ${properties.length} CSS properties and BCD for ${Object.keys(api).length} interfaces to ${outDir}.`);
}

main().catch(err => {
    console.error(err.message);
    process.exit(1);
});
