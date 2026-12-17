/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.GenericDefinition
import org.jetbrains.kotlin.tools.idl.GenericMembers
import org.jetbrains.kotlin.tools.idl.TypeParameter
import org.jetbrains.kotlin.tools.idl.`in`
import org.jetbrains.kotlin.tools.idl.idl
import org.jetbrains.kotlin.tools.idl.invariant
import org.jetbrains.kotlin.tools.idl.members
import org.jetbrains.kotlin.tools.idl.out
import org.jetbrains.kotlin.tools.idl.ir.IdlDictionary
import org.jetbrains.kotlin.tools.idl.ir.IdlField
import org.jetbrains.kotlin.tools.idl.ir.IdlGenericType
import org.jetbrains.kotlin.tools.idl.ir.IdlInterface
import org.jetbrains.kotlin.tools.idl.lowering.Idl.arg
import org.jetbrains.kotlin.tools.idl.lowering.Idl.attr
import org.jetbrains.kotlin.tools.idl.lowering.Idl.ctor
import org.jetbrains.kotlin.tools.idl.lowering.Idl.iface
import org.jetbrains.kotlin.tools.idl.lowering.Idl.includes
import org.jetbrains.kotlin.tools.idl.lowering.Idl.ir
import org.jetbrains.kotlin.tools.idl.lowering.Idl.mixin
import org.jetbrains.kotlin.tools.idl.lowering.Idl.op
import org.jetbrains.kotlin.tools.idl.lowering.Idl.spec
import org.jetbrains.kotlin.tools.idl.lowering.Idl.t
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GenericTypesTest {
    private val input = ir(
        spec(
            "s",
            iface("Request", attr("result", t("any"))),
            iface("OpenRequest", inheritance = "Request"),
            iface("OtherRequest", inheritance = "Request"),
            iface("DeepRequest", inheritance = "OpenRequest"),
            iface(
                "Store",
                op("count", t("Request")),
                op("count", t("Request"), arg("query", t("any"))),
                op("cursor", t("Request", nullable = true)),
            ),
            iface("Ev", ctor(arg("type", t("DOMString")), arg("init", t("EvInit"), optional = true))),
            iface("Stream", op("pipe", t("Stream"), arg("transform", t("Pair")))),
            mixin("Transform", attr("readable", t("Stream"))),
            iface("Decoder"),
            includes("Decoder", "Transform"),
            iface("Identity", attr("readable", t("Stream"))),
            IdlDictionary("Pair", false, null, listOf(IdlField("readable", t("Stream"), true, null, emptyList())), emptyList()),
        ),
    )
    private val request = GenericDefinition("Request", out("T"), reason = "test") { (T) -> member("result", T) }
    private val init = GenericDefinition("EvInit", invariant("T"), reason = "test")

    private fun of(vararg generics: GenericDefinition) = GenericTypes.of(input, generics.toList())
    private val declarations = NamedDeclarations(input)
    private fun d(name: String) = input.definition(name)
    private fun members(name: String, block: GenericMembers.() -> Unit) = members(name, reason = "test", block)

    @Test
    fun membersGetTheirTypeAndKeepNullability() {
        val types = of(
            request,
            members("OpenRequest") { parent(request.of(idl("OpenRequest"))) },
            members("Store") {
                member("count", request.of(idl("unsigned long")))
                member("cursor", request.of(idl("Cursor?")))
            },
            GenericDefinition("Ev", out("T"), reason = "test") { (T) -> constructorArgument("init", init.of(T)) },
        )
        assertEquals(listOf(out("T")), types.typeParameters(d("Request")))
        assertEquals(emptyList<TypeParameter>(), types.typeParameters(d("Store")))
        assertEquals(t("T"), types.member(d("Request"), "result", t("any")))
        assertEquals(listOf(IdlGenericType("Request", listOf(t("OpenRequest")))), types.supertypes(d("OpenRequest")))
        assertEquals(IdlGenericType("Request", listOf(t("unsigned long"))), types.member(d("Store"), "count", t("Request")))
        assertEquals(
            IdlGenericType("Request", listOf(t("Cursor", nullable = true)), nullable = true),
            types.member(d("Store"), "cursor", t("Request", nullable = true)),
        )
        assertEquals(IdlGenericType("EvInit", listOf(t("T"))), types.constructorArgument(d("Ev") as IdlInterface, "init", t("EvInit")))
        assertEquals(t("long"), types.member(d("Store"), "other", t("long")))
    }

    /** A member inherited from a generic definition gets the type arguments of the subclass, or the bound. */
    @Test
    fun inheritedMembersReplaceTypeParameters() {
        val bounded = GenericDefinition("Request", out("T", bound = "Thing"), reason = "test") { (T) ->
            member("result", T)
        }
        val types = of(bounded, members("OpenRequest") { parent(bounded.of(idl("Special"))) })
        val result = t("any", nullable = true)
        assertEquals(t("T", nullable = true), types.inherited(declarations["Request"], declarations["Request"], "result", result))
        assertEquals(t("Special", nullable = true), types.inherited(declarations["OpenRequest"], declarations["Request"], "result", result))
        assertEquals(t("Special", nullable = true), types.inherited(declarations["DeepRequest"], declarations["Request"], "result", result))
        assertEquals(t("Thing", nullable = true), types.inherited(declarations["OtherRequest"], declarations["Request"], "result", result))
    }

    @Test
    fun staleEntriesFail() {
        fun fails(generic: GenericDefinition) = assertFailsWith<LoweringException> { of(generic) }
        fails(members("Store") { member("missing", request.of(idl("any"))) })
        fails(members("Request") { member("result", idl("any")) })
        fails(members("Ev") { constructorArgument("missing", init.of(idl("any"))) })
        fails(members("Store") { parent(request.of(idl("any"))) })
        fails(members("OpenRequest") { parent(init.of(idl("any"))) })
        fails(GenericDefinition("Missing", out("T"), reason = "test"))
        assertFailsWith<LoweringException> { of(request, members("Request") { member("result", idl("long")) }) }
    }

    @Test
    fun typeArgumentsMustMatchTheTypeParameters() {
        assertFailsWith<IllegalArgumentException> { request.of() }
        assertFailsWith<IllegalStateException> {
            members("Store") {
                member("count", idl("long"))
                member("count", idl("double"))
            }.members
        }
    }

    /** `pipeThrough<T>(transform: GenericTransformStream<R, T>): ReadableStream<T>`, in miniature. */
    @Test
    fun operationsGetTypeParametersAndArgumentTypes() {
        lateinit var stream: GenericDefinition
        lateinit var transform: GenericDefinition
        stream = GenericDefinition("Stream", out("R"), reason = "test") { (R) ->
            operation("pipe", invariant("T")) { (T) ->
                result(stream.of(T))
                argument("transform", transform.of(R, T))
            }
        }
        transform = GenericDefinition("Transform", `in`("I"), out("O"), reason = "test") { (_, O) ->
            member("readable", stream.of(O))
        }
        val types = of(
            stream, transform,
            members("Decoder") { includes(transform.of(idl("any"), idl("DOMString"))) },
            GenericDefinition("Identity", invariant("X"), reason = "test") { (X) ->
                implements(transform.of(X, X))
                member("readable", stream.of(X))
            },
        )
        assertEquals(listOf(invariant("T")), types.typeParameters(declarations["Stream"], "pipe"))
        assertEquals(IdlGenericType("Stream", listOf(t("T"))), types.member(d("Stream"), "pipe", t("Stream")))
        assertEquals(
            IdlGenericType("Transform", listOf(t("R"), t("T"))),
            types.argument(declarations["Stream"], declarations["Stream"], "pipe", "transform", t("Pair")),
        )
        assertEquals(t("Pair"), types.argument(declarations["Stream"], declarations["Stream"], "pipe", "other", t("Pair")))
        // The mixin's member in a class that includes it, with the type arguments it gives.
        assertEquals(
            IdlGenericType("Stream", listOf(t("DOMString"))),
            types.inherited(declarations["Decoder"], declarations["Transform"], "readable", t("Stream")),
        )
        assertEquals(listOf("Transform"), types.implements(d("Identity")).map { it.name })
        // A dictionary can implement a mixin too (`ReadableWritablePair`).
        val pair = of(
            stream, transform,
            GenericDefinition("Pair", invariant("R"), reason = "test") { (R) ->
                implements(transform.of(idl("any"), R))
                member("readable", stream.of(R))
            },
        )
        assertEquals(listOf("Transform"), pair.implements(d("Pair")).map { it.name })
        assertEquals(emptyList(), types.implements(d("Decoder")).map { it.name })
        assertEquals(
            listOf("type parameters: X", "implements: Transform<X, X>", "readable: Stream<X>"),
            types.render(d("Identity")),
        )
    }

    @Test
    fun supertypesMustMatchTheIdl() {
        val transform = GenericDefinition("Transform", out("O"), reason = "test")
        fun fails(generic: GenericDefinition) = assertFailsWith<LoweringException> { of(transform, generic) }
        fails(members("Identity") { includes(transform.of(idl("any"))) })
        fails(members("Decoder") { implements(transform.of(idl("any"))) })
        fails(members("Identity") { implements(request.of(idl("any"))) })
        fails(members("Stream") { operation("missing", invariant("T")) {} })
        fails(members("Stream") { operation("pipe") { argument("missing", idl("any")) } })
    }

    @Test
    fun parsesCuratedTypes() {
        assertEquals(t("unsigned long"), parseCuratedType("unsigned long"))
        assertEquals(
            IdlGenericType("Request", listOf(IdlGenericType("sequence", listOf(t("any"))), t("A", nullable = true))),
            parseCuratedType("Request<sequence<any>, A?>"),
        )
        assertFailsWith<IllegalArgumentException> { parseCuratedType("Request<any") }
        assertFailsWith<IllegalArgumentException> { parseCuratedType("Request<any>>") }
    }
}
