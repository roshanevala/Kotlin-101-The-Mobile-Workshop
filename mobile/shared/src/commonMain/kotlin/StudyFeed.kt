package workshop.studylab.shared

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class StudyLesson(val id: String, val title: String, val minutes: Int)

sealed interface StudyFeedResult {
    data class Content(val lessons: List<StudyLesson>) : StudyFeedResult
    data class HttpError(val status: Int) : StudyFeedResult
    data object InvalidData : StudyFeedResult
    data object TimedOut : StudyFeedResult
    data object Unavailable : StudyFeedResult
}

@Serializable
internal data class StudyFeedDto(val lessons: List<StudyLessonDto>)

@Serializable
internal data class StudyLessonDto(
    val id: String,
    val title: String,
    @SerialName("estimated_minutes") val estimatedMinutes: Int,
)
