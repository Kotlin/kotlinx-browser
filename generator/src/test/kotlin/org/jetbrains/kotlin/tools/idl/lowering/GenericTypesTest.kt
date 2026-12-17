/*
 * Copyright 2010-2026 JetBrains s.r.o. and Kotlin Programming Language contributors.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.
 */

package org.jetbrains.kotlin.tools.idl.lowering

import org.jetbrains.kotlin.tools.idl.GenericDefinition
import org.jetbrains.kotlin.tools.idl.GenericMembers
import org.jetbrains.kotlin.tools.idl.TypeParameter
import org.jetbrains.kotlin.tools.idl.idl
import org.jetbrains.kotlin.tools.idl.invariant
import org.jetbrains.kotlin.tools.idl.members
import org.jetbrains.kotlin.tools.idl.out
import org.jetbrains.kotlin.tools.idl.ir.IdlGenericType
import org.jetbrains.kotlin.tools.idl.lowering.Idl.arg
import org.jetbrains.kotlin.tools.idl.lowering.Idl.attr
import org.jetbrains.kotlin.tools.idl.lowering.Idl.ctor
import org.jetbrains.kotlin.tools.idl.lowering.Idl.iface
import org.jetbrains.kotlin.tools.idl.lowering.Idl.ir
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
        ),
    )
    private val request = GenericDefinition("Request", out("T"), reason = "test") { (T) -> member("result", T) }
    private val init = GenericDefinition("EvInit", invariant("T"), reason = "test")

    private fun of(vararg generics: GenericDefinition) = GenericTypes.of(input, generics.toList())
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
        assertEquals(listOf(out("T")), types.typeParameters("Request"))
        assertEquals(emptyList<TypeParameter>(), types.typeParameters("Store"))
        assertEquals(t("T"), types.member("Request", "result", t("any")))
        assertEquals(IdlGenericType("Request", listOf(t("OpenRequest"))), types.parent("OpenRequest"))
        assertEquals(IdlGenericType("Request", listOf(t("unsigned long"))), types.member("Store", "count", t("Request")))
        assertEquals(
            IdlGenericType("Request", listOf(t("Cursor", nullable = true)), nullable = true),
            types.member("Store", "cursor", t("Request", nullable = true)),
        )
        assertEquals(IdlGenericType("EvInit", listOf(t("T"))), types.constructorArgument("Ev", "init", t("EvInit")))
        assertEquals(t("long"), types.member("Store", "other", t("long")))
    }

    /** A member inherited from a generic definition gets the type arguments of the subclass, or the bound. */
    @Test
    fun inheritedMembersReplaceTypeParameters() {
        val bounded = GenericDefinition("Request", out("T", bound = "Thing"), reason = "test") { (T) ->
            member("result", T)
        }
        val types = of(bounded, members("OpenRequest") { parent(bounded.of(idl("Special"))) })
        val result = t("any", nullable = true)
        assertEquals(t("T", nullable = true), types.inherited("Request", "Request", "result", result))
        assertEquals(t("Special", nullable = true), types.inherited("OpenRequest", "Request", "result", result))
        assertEquals(t("Special", nullable = true), types.inherited("DeepRequest", "Request", "result", result))
        assertEquals(t("Thing", nullable = true), types.inherited("OtherRequest", "Request", "result", result))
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
    }

    @Test
    fun typeArgumentsMustMatchTheTypeParameters() {
        assertFailsWith<IllegalArgumentException> { request.of() }
        assertFailsWith<IllegalStateException> {
            members("Store") {
                member("count", idl("long"))
                member("count", idl("double"))
            }
        }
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
