package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val HEAD_BOOTSTRAP_EMAIL = "mwaisangoami@gmail.com"

enum class UserRole(val storageKey: String, val displayLabel: String) {
    STUDENT("STUDENT", "Student"),
    PUPIL("PUPIL", "Pupil"),
    PARENT("PARENT", "Parent"),
    HEAD("HEAD", "Head of School");

    val canManageDatabase: Boolean get() = this == HEAD

    companion object {
        fun fromKey(key: String?): UserRole =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: STUDENT
    }
}

enum class NewsCategory(val storageKey: String, val label: String) {
    ACADEMIC("ACADEMIC", "Academic"),
    EVENTS("EVENTS", "Events"),
    SPORTS("SPORTS", "Sports"),
    CIRCULARS("CIRCULARS", "Circulars");

    companion object {
        fun fromKey(key: String?): NewsCategory =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: ACADEMIC
    }
}

enum class FeedbackType(val storageKey: String, val label: String) {
    COMMENT("COMMENT", "Comment"),
    IDEA("IDEA", "Thing to Do");

    companion object {
        fun fromKey(key: String?): FeedbackType =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: COMMENT
    }
}

enum class RequestStatus(val storageKey: String, val label: String) {
    OPEN("OPEN", "Open"),
    REVIEWING("REVIEWING", "In Review"),
    PLANNED("PLANNED", "Planned"),
    DONE("DONE", "Completed");

    companion object {
        fun fromKey(key: String?): RequestStatus =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val schoolId: String = "",
    val email: String = "",
    val fullName: String = "",
    val role: String = UserRole.STUDENT.storageKey,
    val className: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val userRole: UserRole get() = UserRole.fromKey(role)
}

@Keep
@IgnoreExtraProperties
data class HeadEmailRecord(
    @DocumentId val id: String = "",
    val email: String = "",
    val label: String = "Head of School",
    val addedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearnerRecord(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val fullName: String = "",
    val role: String = UserRole.STUDENT.storageKey,
    val className: String = "",
    val attendancePercent: Int = 100,
    val classRank: String = "—",
    val learnerEmail: String = "",
    val parentEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val userRole: UserRole get() = UserRole.fromKey(role)

    val viewerEmails: List<String>
        get() = buildList {
            val l = learnerEmail.trim().lowercase()
            if (l.isNotEmpty()) add(l)
            parentEmails.forEach { p ->
                val clean = p.trim().lowercase()
                if (clean.isNotEmpty()) add(clean)
            }
        }.distinct().take(12)
}

@Keep
@IgnoreExtraProperties
data class TimetableEntry(
    @DocumentId val id: String = "",
    val ownerSchoolId: String = "",
    val viewerEmails: List<String> = emptyList(),
    val dayOfWeek: Int = 1,
    val periodNumber: Int = 1,
    val startTime: String = "",
    val endTime: String = "",
    val subject: String = "",
    val teacher: String = "",
    val room: String = "",
    val entryType: String = "LESSON",
    val accentKey: String = "blue",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val ownerSchoolId: String = "",
    val viewerEmails: List<String> = emptyList(),
    val term: String = "Term 3",
    val subject: String = "",
    val subjectCode: String = "",
    val score: Int = 0,
    val courseworkScore: Int = 0,
    val examScore: Int = 0,
    val teacher: String = "",
    val remark: String = "",
    val accentKey: String = "teal",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val letterGrade: String
        get() = when {
            score >= 90 -> "A+"
            score >= 82 -> "A"
            score >= 75 -> "B+"
            score >= 68 -> "B"
            score >= 60 -> "C+"
            score >= 52 -> "C"
            score >= 45 -> "D"
            else -> "E"
        }

    val gradePoint: Double
        get() = when {
            score >= 90 -> 4.0
            score >= 82 -> 3.8
            score >= 75 -> 3.4
            score >= 68 -> 3.0
            score >= 60 -> 2.5
            score >= 52 -> 2.0
            score >= 45 -> 1.5
            else -> 1.0
        }
}

@Keep
@IgnoreExtraProperties
data class SchoolNewsItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val body: String = "",
    val category: String = NewsCategory.CIRCULARS.storageKey,
    val audience: String = "ALL",
    val author: String = "",
    val publishedDate: String = "",
    val eventDate: String = "",
    val venue: String = "",
    val imageKey: String = "",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val newsCategory: NewsCategory get() = NewsCategory.fromKey(category)
}

@Keep
@IgnoreExtraProperties
data class SchoolFeedbackItem(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorSchoolId: String = "",
    val authorName: String = "",
    val authorRole: String = UserRole.STUDENT.storageKey,
    val targetType: String = "BOARD",
    val targetId: String = "",
    val feedbackType: String = FeedbackType.IDEA.storageKey,
    val title: String = "",
    val message: String = "",
    val supportCount: Int = 0,
    val supporterUids: List<String> = emptyList(),
    val status: String = RequestStatus.OPEN.storageKey,
    val headReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val type: FeedbackType get() = FeedbackType.fromKey(feedbackType)
    val requestStatus: RequestStatus get() = RequestStatus.fromKey(status)
    val role: UserRole get() = UserRole.fromKey(authorRole)
}
