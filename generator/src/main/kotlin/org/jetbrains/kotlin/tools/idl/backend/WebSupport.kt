/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.backend

import org.jetbrains.kotlin.tools.idl.MemberRef
import org.jetbrains.kotlin.tools.idl.SupportedDespiteBcd
import org.jetbrains.kotlin.tools.idl.frontend.BcdEntry
import org.jetbrains.kotlin.tools.idl.frontend.WebDocs
import org.jetbrains.kotlin.tools.idl.ir.*
import org.jetbrains.kotlin.tools.idl.frontend.WebrefEvent

/** The browsers a declaration must ship in to be stable, by BCD key, with the names the KDoc uses. */
internal val BROWSERS: Map<String, String> = mapOf("chrome" to "Chrome", "firefox" to "Firefox", "safari" to "Safari")

/** The annotation of what not every one of [BROWSERS] ships (hand-written in `kotlinx.browser`). */
internal const val EXPERIMENTAL_WEB_API = "ExperimentalWebApi"

/** The enum of [BROWSERS] its `missingIn` parameter takes (hand-written next to it); constants are upper-cased names. */
internal const val BROWSER_ENUM = "Browser"

/**
 * Why a declaration is marked `@ExperimentalWebApi`: the [missing] browsers (their KDoc names), or `null` if BCD has
 * no support data for it (drafts such as `GroupEffect`, legacy aliases such as `Document.charset`).
 */
internal data class Experimental(val missing: List<String>?) {
    /** The arguments of `@ExperimentalWebApi`: `missingIn = [Browser.SAFARI]`, or `noSupportData = true`. */
    val arguments: String
        get() = when (missing) {
            null -> "noSupportData = true"
            else -> missing.joinToString(", ", "missingIn = [", "]") { "$BROWSER_ENUM.${it.uppercase()}" }
        }

    val note: String
        get() = when (missing) {
            null -> "Experimental: browser-compat-data has no support data for it."
            else -> "Experimental: not available in ${missing.dropLast(1).joinToString(", ").let {
                if (it.isEmpty()) {
                    missing.last()
                } else {
                    "$it and ${missing.last()}"
                }
            }}, according to browser-compat-data."
        }
}

/**
 * Which declarations are marked `@ExperimentalWebApi`: an interface or namespace, and a member of one, that BCD does
 * not list as shipped (in a release, without a flag) by all of [BROWSERS], counting their mobile versions. A member is
 * stable if any of its BCD entries is (see [DocLookup.entries]): `onclick`, declared by a mixin, is `click_event` of
 * `Element`. Only interfaces with an interface object are checked: not mixins and callback interfaces, which scripts
 * never see by name, and not dictionaries, enums and callbacks, which BCD does not track.
 *
 * Users are warned through signatures too: Kotlin reports a call whose return or parameter type needs an opt-in. An
 * `override` is not covered by the member it overrides, so it is checked (and marked) itself.
 *
 * Without BCD ([WebDocs.hasSupportData]) nothing is marked.
 */
internal class WebSupport(
    private val docs: WebDocs,
    private val lookup: DocLookup,
    ir: IdlIR,
    events: List<WebrefEvent>,
    exceptions: List<SupportedDespiteBcd>,
) {
    /** The `@webref/events` entries by event type (`play`), for event handlers BCD has no entry of their own for. */
    private val eventsByType = events.groupBy { it.type }

    private val enabled = docs.hasSupportData
    private val exemptDefinitions = exceptions.filter { it.member == null }.map { it.owner }.toSet()
    private val exemptMembers = exceptions.mapNotNull { e -> e.member?.let { MemberRef(e.owner, it) } }.toSet()

    /** Callback interfaces: their members are implemented by the user, not shipped by browsers. */
    private val callbackInterfaces = ir.definitions
        .filterIsInstance<IdlInterface>()
        .filter { it.kind == IdlInterfaceKind.CALLBACK_INTERFACE }
        .map { it.name }
        .toSet()

    init {
        if (enabled) {
            val definitions = ir.definitions
                .filterIsInstance<IdlNamedDefinition>()
                .associateBy { it.name }

            val stale = exceptions.filter { e ->
                val definition = definitions[e.owner]
                when {
                    definition == null -> true
                    e.member == null -> rawOfDefinition(e.owner) == null
                    else -> membersOf(definition)
                        .filter { nameOf(it) == e.member }
                        .none { rawOfMember(e.owner, e.owner, it) != null }
                }
            }

            check(stale.isEmpty()) {
                "SUPPORTED_DESPITE_BCD entries that keep nothing from being marked (remove them): ${stale.map { it.name }}"
            }
        }
    }

    /** Whether [d] is marked: an interface (not a mixin or callback interface) or a namespace. */
    fun ofDefinition(d: IdlNamedDefinition): Experimental? = when {
        !enabled || d.name in exemptDefinitions -> null
        d is IdlInterface && d.kind == IdlInterfaceKind.INTERFACE -> rawOfDefinition(d.name)
        d is IdlNamespace -> rawOfDefinition(d.name)
        else -> null
    }

    /**
     * Whether [member], printed on [owner] and declared by [declaredIn], is marked. Constants are not: BCD does not
     * track them, and their type is their interface's.
     */
    fun ofMember(owner: String, declaredIn: String, member: IdlMember): Experimental? {
        if (!enabled || member is IdlConstant || declaredIn in callbackInterfaces) return null
        val name = nameOf(member)
        if (name != null && (MemberRef(owner, name) in exemptMembers || MemberRef(declaredIn, name) in exemptMembers)) return null
        return rawOfMember(owner, declaredIn, member)
    }

    private fun rawOfDefinition(name: String): Experimental? = experimental(listOfNotNull(docs.interfaceEntry(name)))

    /**
     * The entries [DocLookup.entries] finds on [owner] and [declaredIn]; for an event handler without one, the events
     * it handles where they are fired (`GlobalEventHandlers.onplay`: `HTMLMediaElement.play_event`).
     */
    private fun rawOfMember(owner: String, declaredIn: String, member: IdlMember): Experimental? {
        val entries = (lookup.entries(owner, member) + lookup.entries(declaredIn, member)).distinct()
        val type = (member as? IdlAttribute)?.name?.takeIf { it.startsWith("on") }?.removePrefix("on")
        if (entries.isNotEmpty() || type == null) return experimental(entries)
        val targets = eventsByType[type]
            .orEmpty()
            .flatMap { e ->
                e.targets
            }.distinct()
        return experimental(targets.mapNotNull { docs.memberEntry(it.target, "${type}_event") })
    }

    /** Marked unless one of [entries] lists every browser; the missing browsers are those of the best entry. */
    private fun experimental(entries: List<BcdEntry>): Experimental? {
        val best = entries.maxByOrNull { e -> BROWSERS.keys.count { it in e.browsers } } ?: return Experimental(null)
        val missing = BROWSERS.filterKeys { it !in best.browsers }.values.toList()
        return if (missing.isEmpty()) null else Experimental(missing)
    }

    private fun membersOf(d: IdlNamedDefinition): List<IdlMember> = when (d) {
        is IdlInterface -> d.members
        is IdlNamespace -> d.members
        else -> emptyList()
    }

    private fun nameOf(m: IdlMember): String? = when (m) {
        is IdlAttribute -> m.name
        is IdlOperation -> m.name
        is IdlConstant -> m.name
        else -> null
    }
}
