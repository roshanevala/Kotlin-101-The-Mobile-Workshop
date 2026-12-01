package workshop.studylab.shared

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.http.ContentType

internal suspend fun fetchStudyFeed(http: HttpClient, lessonsUrl: String): StudyFeedResult {
    val response = http.get(lessonsUrl) { accept(ContentType.Application.Json) }
    val lessons = response.body<StudyFeedDto>().lessons.map { row ->
        StudyLesson(row.id, row.title, row.estimatedMinutes)
    }
    return StudyFeedResult.Content(lessons)
}
