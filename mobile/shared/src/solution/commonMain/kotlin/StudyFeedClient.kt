package workshop.studylab.shared

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode

internal suspend fun fetchStudyFeed(http: HttpClient, lessonsUrl: String): StudyFeedResult {
    val response = http.get(lessonsUrl) { accept(ContentType.Application.Json) }
    if (response.status != HttpStatusCode.OK) return StudyFeedResult.HttpError(response.status.value)

    val lessons = response.body<StudyFeedDto>().lessons.map { row ->
        val title = row.title.trim()
        if (row.id.isBlank() || title.isEmpty() || row.estimatedMinutes <= 0) {
            return StudyFeedResult.InvalidData
        }
        StudyLesson(row.id, title, row.estimatedMinutes)
    }
    return StudyFeedResult.Content(lessons)
}
