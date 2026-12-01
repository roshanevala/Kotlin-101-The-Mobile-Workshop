package workshop.studylab.shared

import io.ktor.client.HttpClient
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.ContentConvertException
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.io.IOException
import kotlinx.serialization.json.Json

internal fun createStudyHttpClient(engine: HttpClientEngineFactory<*>): HttpClient = HttpClient(engine) {
    expectSuccess = false
    followRedirects = false
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    install(HttpTimeout) {
        requestTimeoutMillis = 5_000
        socketTimeoutMillis = 5_000
    }
}

class StudyFeedClient internal constructor(baseUrl: String, engine: HttpClientEngineFactory<*>) {
    constructor(baseUrl: String) : this(baseUrl, platformHttpEngine())

    private val http = createStudyHttpClient(engine)
    private val lessonsUrl = "${baseUrl.trimEnd('/')}/lessons"

    suspend fun load(): StudyFeedResult {
        val result = try {
            fetchStudyFeed(http, lessonsUrl)
        } catch (_: ContentConvertException) {
            StudyFeedResult.InvalidData
        } catch (_: NoTransformationFoundException) {
            StudyFeedResult.InvalidData
        } catch (failure: IOException) {
            when (failure) {
                is HttpRequestTimeoutException, is ConnectTimeoutException, is SocketTimeoutException ->
                    StudyFeedResult.TimedOut
                else -> StudyFeedResult.Unavailable
            }
        }
        currentCoroutineContext().ensureActive()
        return result
    }

    fun close() = http.close()
}
