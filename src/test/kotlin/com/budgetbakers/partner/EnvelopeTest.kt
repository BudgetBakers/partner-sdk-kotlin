// The API wraps every single resource in {data}. The methods that used to read a
// bare body take both shapes, so an SDK on either side of the deploy works.

package com.budgetbakers.partner

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

class EnvelopeTest {

    private val server = StubServer()
    private val bb get() = stubClient(server, RecordingSleeper())

    @AfterEach
    fun stop() = server.close()

    private class Case(val name: String, val status: Int, val resource: String, val want: Any, val call: (BudgetBakers) -> Any)

    private val cases = listOf(
        Case(
            "partner.getConfig", 200, CONFIG_BODY,
            PartnerConfigResponse(
                "p1", "Acme", "sandbox",
                PartnerCapabilities(refresh = true, reconnect = true, enrichment = false, autoRevokeAfterCreate = false, nonRegulatedProviders = false),
                WebhookConfig("v1"), "P90D", listOf("CZ"),
            ),
        ) { it.partner.getConfig() },
        Case(
            "connectSessions.create", 201, SESSION_CREATE_BODY,
            ConnectSessionCreateResponse("s1", "https://connect.test/s1", "2026-10-01T10:00:00Z"),
        ) { it.client("c1").connectSessions.create("https://partner.test/cb") },
        Case(
            "connectSessions.get", 200,
            """{"sessionId":"s1","state":"Failed","connectionId":null,"resultCode":"Error","error":"provider_unavailable"}""",
            ConnectSession("s1", "Failed", null, "Error", "provider_unavailable"),
        ) { it.client("c1").connectSessions.get("s1") },
        Case(
            "connections.create", 200, CREATE_CONNECTION_BODY,
            ConnectionCreateResponse("x1", "https://bank.test/auth", "2026-10-01T10:00:00Z"),
        ) { it.client("c1").connections.create("p1") },
        Case(
            "connections.reconnect", 200, CREATE_CONNECTION_BODY,
            ConnectionCreateResponse("x1", "https://bank.test/auth", "2026-10-01T10:00:00Z"),
        ) { it.client("c1").connections.reconnect("x1") },
        Case(
            "connections.refresh", 202,
            """{"connectionId":"x1","status":"Accepted","nextRefreshPossibleAt":null}""",
            RefreshAccepted(status = "Accepted", nextRefreshPossibleAt = null, connectionId = "x1"),
        ) { it.client("c1").connections.refresh("x1") },
    )

    @TestFactory
    fun `a data body returns the resource`(): List<DynamicTest> = cases.map { c ->
        DynamicTest.dynamicTest(c.name) {
            server.reply(c.status, """{"data":${c.resource}}""")
            assertEquals(c.want, c.call(bb))
        }
    }

    @TestFactory
    fun `a bare body is still read`(): List<DynamicTest> = cases.map { c ->
        DynamicTest.dynamicTest(c.name) {
            server.reply(c.status, c.resource)
            assertEquals(c.want, c.call(bb))
        }
    }

    @Test
    fun `waitForTerminal reads wrapped sessions`() {
        server.reply(200, """{"data":${sessionBody("Fetching")}}""").reply(200, """{"data":${sessionBody("Completed", "conn1")}}""")
        val done = bb.client("c1").connectSessions.waitForTerminal("s1", 1, 5)
        assertEquals("Completed", done.state)
        assertEquals("conn1", done.connectionId)
    }

    @Test
    fun `connections get carries the refresh timestamps`() {
        server.reply(
            200,
            """{"data":{"id":"x1","state":"Active","providerId":"p1","consentExpiresAt":null,""" +
                """"lastRefreshedAt":"2026-11-12T08:00:00Z","nextRefreshPossibleAt":null}}""",
        )
        val conn = bb.client("c1").connections.get("x1")
        assertEquals("2026-11-12T08:00:00Z", conn.lastRefreshedAt)
        assertNull(conn.nextRefreshPossibleAt)
        assertNull(conn.refreshState)
    }

    @Test
    fun `connections get carries the refresh state`() {
        server.reply(
            200,
            """{"data":{"id":"x1","state":"Active","providerId":"p1","consentExpiresAt":null,""" +
                """"lastRefreshedAt":"2026-11-12T08:00:00Z","nextRefreshPossibleAt":null,"refreshState":"running"}}""",
        ).reply(
            200,
            """{"data":{"id":"x1","state":"Active","providerId":"p1","consentExpiresAt":null,""" +
                """"lastRefreshedAt":null,"nextRefreshPossibleAt":null,"refreshState":null}}""",
        )
        assertEquals("running", bb.client("c1").connections.get("x1").refreshState)
        assertNull(bb.client("c1").connections.get("x1").refreshState)
    }
}
