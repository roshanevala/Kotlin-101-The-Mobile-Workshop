package workshop.studylab.shared

import io.ktor.client.engine.config
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandler
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeoutCapability
import io.ktor.client.plugins.SocketTimeoutException
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.fail

class StudyFeedClientTest {
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val emptyFeed = """{"lessons":[]}"""
    private val firstRow = """{"id":"k1","title":"  Loops  ","estimated_minutes":12}"""

    private suspend fun withFeed(
        handler: MockRequestHandler,
        check: suspend (StudyFeedClient) -> Unit,
    ) {
        val engine = MockEngine.config { addHandler(handler) }
        val feed = StudyFeedClient("https://study.example.test/v1/", engine)
        try {
            check(feed)
        } finally {
            feed.close()
        }
    }

    @Test
    fun requestsJsonAndMapsLessonsInOrder() = runTest {
        val body = """{"lessons":[$firstRow,{"id":"s2","title":"Swift basics","estimated_minutes":1,"level":2}]}"""
        withFeed({ request ->
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("https://study.example.test/v1/lessons", request.url.toString())
            assertEquals("application/json", request.headers[HttpHeaders.Accept])
            respond(body, headers = jsonHeaders)
        }) { feed ->
            assertEquals(
                StudyFeedResult.Content(listOf(StudyLesson("k1", "Loops", 12), StudyLesson("s2", "Swift basics", 1))),
                feed.load(),
            )
        }
    }

    @Test
    fun acceptsAnEmptyList() = runTest {
        withFeed({ respond(emptyFeed, headers = jsonHeaders) }) { feed ->
            assertEquals(StudyFeedResult.Content(emptyList()), feed.load())
        }
    }

    @Test
    fun checksStatusBeforeReadingTheBody() = runTest {
        val responses = listOf(
            HttpStatusCode.ServiceUnavailable to emptyFeed,
            HttpStatusCode.NotFound to "Missing",
            HttpStatusCode.NoContent to "",
        )
        for ((status, body) in responses) {
            withFeed({ respond(body, status, jsonHeaders) }) { feed ->
                assertEquals(StudyFeedResult.HttpError(status.value), feed.load())
            }
        }
    }

    @Test
    fun rejectsTheWholeFeedWhenAnyLessonIsInvalid() = runTest {
        val invalidRows = listOf(
            """{"id":" ","title":"Maps","estimated_minutes":2}""",
            """{"id":"k2","title":"  ","estimated_minutes":2}""",
            """{"id":"k2","title":"Maps","estimated_minutes":0}""",
            """{"id":"k2","title":"Maps","estimated_minutes":-1}""",
        )
        for (invalid in invalidRows) {
            val body = """{"lessons":[$firstRow,$invalid]}"""
            withFeed({ respond(body, headers = jsonHeaders) }) { feed ->
                assertEquals(StudyFeedResult.InvalidData, feed.load(), invalid)
            }
        }
    }

    @Test
    fun rejectsMalformedOrIncompleteJsonAndWrongMediaTypes() = runTest {
        val responses = listOf(
            "application/json" to "",
            "application/json" to "{",
            "application/json" to """{"lessons":[{"id":"k1","title":"Loops"}]}""",
            "text/plain" to emptyFeed,
        )
        for ((type, body) in responses) {
            withFeed({ respond(body, headers = headersOf(HttpHeaders.ContentType, type)) }) { feed ->
                assertEquals(StudyFeedResult.InvalidData, feed.load())
            }
        }
    }

    @Test
    fun classifiesTimeoutsWithAConfiguredRequestDeadline() = runTest {
        val timeouts: List<MockRequestHandler> = listOf(
            { request ->
                val config = request.getCapabilityOrNull(HttpTimeoutCapability)
                assertEquals(5_000L, config?.requestTimeoutMillis)
                assertEquals(5_000L, config?.socketTimeoutMillis)
                throw HttpRequestTimeoutException(request)
            },
            { request -> throw ConnectTimeoutException(request) },
            { request -> throw SocketTimeoutException(request) },
        )
        for (timeout in timeouts) {
            withFeed(timeout) { feed -> assertEquals(StudyFeedResult.TimedOut, feed.load()) }
        }
    }

    @Test
    fun loadsAgainAfterATransportFailure() = runTest {
        var calls = 0
        withFeed({
            calls++
            if (calls == 1) throw IOException("Connection lost")
            respond(emptyFeed, headers = jsonHeaders)
        }) { feed ->
            assertEquals(StudyFeedResult.Unavailable, feed.load())
            assertEquals(StudyFeedResult.Content(emptyList()), feed.load())
            assertEquals(2, calls)
        }
    }

    @Test
    fun cancellationOfAnInFlightLoadPropagates() = runTest {
        val entered = CompletableDeferred<Unit>()
        withFeed({
            entered.complete(Unit)
            awaitCancellation()
        }) { feed ->
            val caller = launch {
                feed.load()
                fail("A cancelled request returned a feed result")
            }
            entered.await()
            caller.cancelAndJoin()
        }
    }

    @Test
    fun unexpectedFailuresPropagate() = runTest {
        withFeed({ throw IllegalStateException("Broken handler") }) { feed ->
            assertFailsWith<IllegalStateException> { feed.load() }
        }
    }
}
