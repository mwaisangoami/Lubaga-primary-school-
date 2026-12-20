package com.example.data

import android.content.Context
import com.example.R
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CloudCampusRepository(
    context: Context,
    private val preferences: SessionPreferences
) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    private val usersCol = db.collection("users")
    private val adminsCol = db.collection("admins")
    private val headEmailsCol = db.collection("head_emails")
    private val learnersCol = db.collection("learners")
    private val timetablesCol = db.collection("timetables")
    private val resultsCol = db.collection("exam_results")
    private val newsCol = db.collection("school_news")
    private val feedbackCol = db.collection("feedback")

    val activeChildId: Flow<String?> = preferences.activeChildId
    val themeMode: Flow<ThemeMode> = preferences.themeMode
    val bookmarkedNewsIds: Flow<Set<String>> = preferences.bookmarkedNewsIds
    val readNewsIds: Flow<Set<String>> = preferences.readNewsIds

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid ?: error("User must be signed in")

    private fun isEmailBootstrappedHead(user: FirebaseUser): Boolean =
        user.isEmailVerified && user.email?.trim()?.lowercase() == HEAD_BOOTSTRAP_EMAIL

    suspend fun checkIsHeadUser(user: FirebaseUser): Boolean {
        if (isEmailBootstrappedHead(user)) return true
        val emailLower = user.email?.trim()?.lowercase().orEmpty()
        val hasAppointedEmail = if (user.isEmailVerified && emailLower.isNotEmpty()) {
            try {
                headEmailsCol.document(emailLower).get().await().exists()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, "head_emails/$emailLower")
                false
            }
        } else {
            false
        }
        if (hasAppointedEmail) return true

        return try {
            adminsCol.document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, "admins/${user.uid}")
            false
        }
    }

    fun observeHeadEmails(isHead: Boolean): Flow<List<HeadEmailRecord>> {
        if (!isHead) return callbackFlow { trySend(emptyList()); awaitClose {} }
        return headEmailsCol.snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toHeadEmailRecord() }
                    .sortedBy { it.email.lowercase() }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "head_emails")
                emit(emptyList())
            }
    }

    suspend fun assignHeadEmail(email: String, label: String): Result<Unit> {
        val uid = requireUserId()
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".") || cleanEmail.length < 5) {
            return Result.failure(Exception("Please enter a valid Google email address."))
        }
        val cleanLabel = label.trim().take(80).ifBlank { "Head of School" }
        return try {
            val payload = mapOf(
                "email" to cleanEmail,
                "label" to cleanLabel,
                "addedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            headEmailsCol.document(cleanEmail).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "head_emails/$cleanEmail")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun removeHeadEmail(email: String): Result<Unit> {
        requireUserId()
        val cleanEmail = email.trim().lowercase()
        return try {
            headEmailsCol.document(cleanEmail).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "head_emails/$cleanEmail")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun ensureHeadProfileIfEligible(user: FirebaseUser): Result<UserProfile?> {
        if (!checkIsHeadUser(user)) return Result.success(null)
        return try {
            val docRef = usersCol.document(user.uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toUserProfile()
                if (existing != null && existing.userRole != UserRole.HEAD) {
                    docRef.update(
                        mapOf(
                            "role" to UserRole.HEAD.storageKey,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(existing?.copy(role = UserRole.HEAD.storageKey))
            }
            val now = FieldValue.serverTimestamp()
            val payload = mapOf(
                "ownerUid" to user.uid,
                "schoolId" to "HEAD-001",
                "email" to (user.email?.trim()?.lowercase() ?: ""),
                "fullName" to (user.displayName?.trim().takeIf { !it.isNullOrBlank() } ?: "Head of School"),
                "role" to UserRole.HEAD.storageKey,
                "className" to "Head of School Office",
                "createdAt" to now,
                "updatedAt" to now
            )
            docRef.set(payload).await()
            Result.success(docRef.get().await().toUserProfile())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/${user.uid}")
            Result.failure(Exception(msg, e))
        }
    }

    fun observeMyProfile(uid: String): Flow<Result<UserProfile?>> =
        usersCol.document(uid).snapshots()
            .map { snap -> Result.success(if (snap.exists()) snap.toUserProfile() else null) }
            .catch { err ->
                if (err is CancellationException) throw err
                val msg = FirestoreErrorHandler.handleFirestoreError(err, OperationType.GET, "users/$uid")
                emit(Result.failure(Exception(msg, err)))
            }

    suspend fun createOrUpdateMyProfile(
        user: FirebaseUser,
        fullName: String,
        schoolId: String,
        role: UserRole,
        className: String
    ): Result<UserProfile> {
        val uid = user.uid
        val isHead = checkIsHeadUser(user)
        val safeRole = if (isHead) UserRole.HEAD else if (role == UserRole.HEAD) UserRole.STUDENT else role
        val cleanName = fullName.trim().take(120)
        val cleanId = schoolId.trim().uppercase(Locale.ROOT).take(40)
        val cleanClass = className.trim().take(80)
        if (cleanName.isBlank()) return Result.failure(Exception("Please enter your full name."))
        if (cleanId.length < 2) return Result.failure(Exception("Please enter a valid School ID (min 2 chars)."))

        return try {
            val docRef = usersCol.document(uid)
            val snap = docRef.get().await()
            val emailLower = user.email?.trim()?.lowercase() ?: ""
            val now = FieldValue.serverTimestamp()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "schoolId" to cleanId,
                    "fullName" to cleanName,
                    "className" to cleanClass,
                    "email" to emailLower,
                    "updatedAt" to now
                )
                if (isHead) updates["role"] = safeRole.storageKey
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "ownerUid" to uid,
                    "schoolId" to cleanId,
                    "email" to emailLower,
                    "fullName" to cleanName,
                    "role" to safeRole.storageKey,
                    "className" to cleanClass,
                    "createdAt" to now,
                    "updatedAt" to now
                )
                docRef.set(payload).await()
            }
            val saved = docRef.get().await().toUserProfile()
                ?: return Result.failure(Exception("Profile could not be loaded."))
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(Exception(msg, e))
        }
    }

    fun observeLearners(isHead: Boolean, emailLower: String): Flow<List<LearnerRecord>> {
        if (isHead) {
            return learnersCol.snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { it.toLearnerRecord() }
                        .sortedBy { it.fullName.lowercase() }
                }
                .catch { err ->
                    if (err is CancellationException) throw err
                    FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "learners")
                    emit(emptyList())
                }
        }
        val cleanEmail = emailLower.trim().lowercase()
        if (cleanEmail.isEmpty()) return callbackFlow { trySend(emptyList()); awaitClose {} }

        val asLearner = learnersCol.whereEqualTo("learnerEmail", cleanEmail).snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toLearnerRecord() } }
            .catch { err ->
                if (err is CancellationException) throw err
                FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "learners?learnerEmail")
                emit(emptyList())
            }

        val asParent = learnersCol.whereArrayContains("parentEmails", cleanEmail).snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toLearnerRecord() } }
            .catch { err ->
                if (err is CancellationException) throw err
                FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "learners?parentEmails")
                emit(emptyList())
            }

        return combine(asLearner, asParent) { a, b ->
            (a + b).distinctBy { it.schoolId }.sortedBy { it.fullName.lowercase() }
        }
    }

    fun observeTimetable(
        isHead: Boolean,
        emailLower: String,
        learnerSchoolId: String?
    ): Flow<List<TimetableEntry>> {
        if (learnerSchoolId.isNullOrBlank()) {
            return callbackFlow { trySend(emptyList()); awaitClose {} }
        }
        val query = if (isHead) {
            timetablesCol.whereEqualTo("ownerSchoolId", learnerSchoolId)
        } else {
            val cleanEmail = emailLower.trim().lowercase()
            if (cleanEmail.isEmpty()) return callbackFlow { trySend(emptyList()); awaitClose {} }
            timetablesCol.whereArrayContains("viewerEmails", cleanEmail)
        }
        return query.snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toTimetableEntry() }
                    .filter { it.ownerSchoolId == learnerSchoolId }
                    .sortedWith(compareBy({ it.dayOfWeek }, { it.startTime }, { it.periodNumber }))
            }
            .catch { err ->
                if (err is CancellationException) throw err
                FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "timetables")
                emit(emptyList())
            }
    }

    fun observeResults(
        isHead: Boolean,
        emailLower: String,
        learnerSchoolId: String?
    ): Flow<List<ExamResult>> {
        if (learnerSchoolId.isNullOrBlank()) {
            return callbackFlow { trySend(emptyList()); awaitClose {} }
        }
        val query = if (isHead) {
            resultsCol.whereEqualTo("ownerSchoolId", learnerSchoolId)
        } else {
            val cleanEmail = emailLower.trim().lowercase()
            if (cleanEmail.isEmpty()) return callbackFlow { trySend(emptyList()); awaitClose {} }
            resultsCol.whereArrayContains("viewerEmails", cleanEmail)
        }
        return query.snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toExamResult() }
                    .filter { it.ownerSchoolId == learnerSchoolId }
                    .sortedWith(compareByDescending<ExamResult> { it.term }.thenBy { it.subject })
            }
            .catch { err ->
                if (err is CancellationException) throw err
                FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "exam_results")
                emit(emptyList())
            }
    }

    fun observeNews(): Flow<Result<List<SchoolNewsItem>>> =
        newsCol.snapshots()
            .map { snap ->
                val items = snap.documents.mapNotNull { it.toSchoolNewsItem() }
                    .sortedWith(
                        compareByDescending<SchoolNewsItem> { it.pinned }
                            .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    )
                Result.success(items)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                val msg = FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "school_news")
                emit(Result.failure(Exception(msg, err)))
            }

    fun observeFeedback(): Flow<Result<List<SchoolFeedbackItem>>> =
        feedbackCol.snapshots()
            .map { snap ->
                val items = snap.documents.mapNotNull { it.toFeedbackItem() }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                Result.success(items)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                val msg = FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, "feedback")
                emit(Result.failure(Exception(msg, err)))
            }

    // --- Head of School Learner Management ---

    suspend fun headAddLearner(
        fullName: String,
        schoolId: String,
        role: UserRole,
        className: String,
        attendancePercent: Int,
        classRank: String,
        learnerEmail: String,
        parentEmailsCsv: String
    ): Result<LearnerRecord> {
        requireUserId()
        val cleanId = schoolId.trim().uppercase(Locale.ROOT).take(40)
        val cleanName = fullName.trim().take(120)
        val cleanClass = className.trim().take(80)
        if (cleanName.isBlank()) return Result.failure(Exception("Learner full name is required."))
        if (cleanId.length < 2) return Result.failure(Exception("Learner ID must be at least 2 characters."))
        if (cleanClass.isBlank()) return Result.failure(Exception("Class / Grade is required."))

        val safeRole = if (role == UserRole.PUPIL) UserRole.PUPIL else UserRole.STUDENT
        val cleanLearnerEmail = learnerEmail.trim().lowercase()
        val parents = parseEmails(parentEmailsCsv)

        return try {
            val docRef = learnersCol.document(cleanId)
            val now = FieldValue.serverTimestamp()
            val payload = mapOf(
                "schoolId" to cleanId,
                "fullName" to cleanName,
                "role" to safeRole.storageKey,
                "className" to cleanClass,
                "attendancePercent" to attendancePercent.coerceIn(0, 100),
                "classRank" to classRank.trim().take(40).ifBlank { "—" },
                "learnerEmail" to cleanLearnerEmail,
                "parentEmails" to parents,
                "createdAt" to now,
                "updatedAt" to now
            )
            docRef.set(payload).await()
            preferences.setActiveChild(cleanId)
            val record = LearnerRecord(
                id = cleanId,
                schoolId = cleanId,
                fullName = cleanName,
                role = safeRole.storageKey,
                className = cleanClass,
                attendancePercent = attendancePercent.coerceIn(0, 100),
                classRank = classRank.trim().take(40).ifBlank { "—" },
                learnerEmail = cleanLearnerEmail,
                parentEmails = parents
            )
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "learners/$cleanId")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun headUpdateLearner(
        schoolId: String,
        className: String,
        attendancePercent: Int,
        classRank: String,
        learnerEmail: String,
        parentEmailsCsv: String
    ): Result<Unit> {
        requireUserId()
        val cleanLearnerEmail = learnerEmail.trim().lowercase()
        val parents = parseEmails(parentEmailsCsv)
        val viewerEmails = (listOf(cleanLearnerEmail).filter { it.isNotEmpty() } + parents)
            .distinct()
            .take(12)

        return try {
            val now = FieldValue.serverTimestamp()
            val updates = mapOf(
                "className" to className.trim().take(80).ifBlank { "Class" },
                "attendancePercent" to attendancePercent.coerceIn(0, 100),
                "classRank" to classRank.trim().take(40).ifBlank { "—" },
                "learnerEmail" to cleanLearnerEmail,
                "parentEmails" to parents,
                "updatedAt" to now
            )
            learnersCol.document(schoolId).update(updates).await()

            // Propagate viewerEmails to this learner's existing timetables and exam results
            val ttDocs = timetablesCol.whereEqualTo("ownerSchoolId", schoolId).get().await()
            val resDocs = resultsCol.whereEqualTo("ownerSchoolId", schoolId).get().await()
            val allDocs = ttDocs.documents + resDocs.documents
            allDocs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { d ->
                    batch.update(
                        d.reference,
                        mapOf(
                            "viewerEmails" to viewerEmails,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "learners/$schoolId")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun headDeleteLearner(schoolId: String): Result<Unit> {
        requireUserId()
        return try {
            val ttDocs = timetablesCol.whereEqualTo("ownerSchoolId", schoolId).get().await()
            val resDocs = resultsCol.whereEqualTo("ownerSchoolId", schoolId).get().await()
            val allRefs = (ttDocs.documents + resDocs.documents).map { it.reference } + learnersCol.document(schoolId)
            allRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "learners/$schoolId")
            Result.failure(Exception(msg, e))
        }
    }

    // --- Head of School Official Records ---

    suspend fun addTimetableEntry(
        learner: LearnerRecord,
        dayOfWeek: Int,
        periodNumber: Int,
        startTime: String,
        endTime: String,
        subject: String,
        teacher: String,
        room: String,
        entryType: String,
        accentKey: String
    ): Result<Unit> {
        requireUserId()
        val now = FieldValue.serverTimestamp()
        val payload = mapOf(
            "ownerSchoolId" to learner.schoolId,
            "viewerEmails" to learner.viewerEmails,
            "dayOfWeek" to dayOfWeek.coerceIn(1, 5),
            "periodNumber" to periodNumber.coerceIn(1, 20),
            "startTime" to startTime.trim().take(20).ifBlank { "08:00" },
            "endTime" to endTime.trim().take(20).ifBlank { "08:45" },
            "subject" to subject.trim().take(100),
            "teacher" to teacher.trim().take(100).ifBlank { "Assigned Teacher" },
            "room" to room.trim().take(60).ifBlank { "TBD" },
            "entryType" to entryType.takeIf { it in listOf("LESSON", "LAB", "ASSEMBLY", "BREAK", "CLUB") }.orEmpty().ifBlank { "LESSON" },
            "accentKey" to accentKey.trim().take(24).ifBlank { "blue" },
            "createdAt" to now,
            "updatedAt" to now
        )
        return try {
            timetablesCol.add(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "timetables")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun deleteTimetableEntry(entryId: String): Result<Unit> {
        requireUserId()
        return try {
            timetablesCol.document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "timetables/$entryId")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun addExamResult(
        learner: LearnerRecord,
        term: String,
        subject: String,
        subjectCode: String,
        courseworkScore: Int,
        examScore: Int,
        teacher: String,
        remark: String,
        accentKey: String
    ): Result<Unit> {
        requireUserId()
        val cw = courseworkScore.coerceIn(0, 30)
        val ex = examScore.coerceIn(0, 70)
        val total = (cw + ex).coerceIn(0, 100)
        val safeTerm = if (term in listOf("Term 1", "Term 2", "Term 3")) term else "Term 3"
        val cleanSub = subject.trim().take(100)
        val cleanCode = subjectCode.trim().uppercase(Locale.ROOT).take(24)
            .ifBlank { cleanSub.take(3).uppercase(Locale.ROOT) + "-01" }
        val now = FieldValue.serverTimestamp()
        val payload = mapOf(
            "ownerSchoolId" to learner.schoolId,
            "viewerEmails" to learner.viewerEmails,
            "term" to safeTerm,
            "subject" to cleanSub,
            "subjectCode" to cleanCode,
            "score" to total,
            "courseworkScore" to cw,
            "examScore" to ex,
            "teacher" to teacher.trim().take(100).ifBlank { "Class Teacher" },
            "remark" to remark.trim().take(500).ifBlank { "Published by Head of School." },
            "accentKey" to accentKey.trim().take(24).ifBlank { "teal" },
            "createdAt" to now,
            "updatedAt" to now
        )
        return try {
            resultsCol.add(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "exam_results")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun deleteExamResult(resultId: String): Result<Unit> {
        requireUserId()
        return try {
            resultsCol.document(resultId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "exam_results/$resultId")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun addNewsArticle(
        actor: UserProfile,
        title: String,
        summary: String,
        body: String,
        category: NewsCategory,
        audience: String,
        eventDate: String,
        venue: String
    ): Result<Unit> {
        requireUserId()
        val todayStr = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
        val safeAudience = if (audience in listOf("ALL", "STUDENTS", "PUPILS", "PARENTS")) audience else "ALL"
        val now = FieldValue.serverTimestamp()
        val payload = mapOf(
            "title" to title.trim().take(160),
            "summary" to summary.trim().take(400),
            "body" to body.trim().take(4000).ifBlank { summary.trim().take(400) },
            "category" to category.storageKey,
            "audience" to safeAudience,
            "author" to "${actor.fullName} • Head of School".take(120),
            "publishedDate" to todayStr,
            "eventDate" to eventDate.trim().take(80),
            "venue" to venue.trim().take(120),
            "imageKey" to "",
            "pinned" to false,
            "createdAt" to now,
            "updatedAt" to now
        )
        return try {
            newsCol.add(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "school_news")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun deleteNewsArticle(newsId: String): Result<Unit> {
        requireUserId()
        return try {
            newsCol.document(newsId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "school_news/$newsId")
            Result.failure(Exception(msg, e))
        }
    }

    // --- Shared Community Feedback (Student, Pupil, Parent, Head) ---

    suspend fun submitFeedback(
        author: UserProfile,
        targetType: String,
        targetId: String,
        feedbackType: FeedbackType,
        title: String,
        message: String
    ): Result<Unit> {
        val uid = requireUserId()
        val cleanMsg = message.trim().take(2000)
        if (cleanMsg.length < 3) return Result.failure(Exception("Please write at least 3 characters."))
        val safeTarget = if (targetType == "NEWS") "NEWS" else "BOARD"
        val now = FieldValue.serverTimestamp()
        val payload = mapOf(
            "authorUid" to uid,
            "authorSchoolId" to author.schoolId.ifBlank { uid.take(10) },
            "authorName" to author.fullName.take(120),
            "authorRole" to author.userRole.storageKey,
            "targetType" to safeTarget,
            "targetId" to targetId.take(128),
            "feedbackType" to feedbackType.storageKey,
            "title" to title.trim().take(140),
            "message" to cleanMsg,
            "supportCount" to 0,
            "supporterUids" to emptyList<String>(),
            "status" to RequestStatus.OPEN.storageKey,
            "headReply" to "",
            "createdAt" to now,
            "updatedAt" to now
        )
        return try {
            feedbackCol.add(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "feedback")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun toggleSupportFeedback(item: SchoolFeedbackItem): Result<Unit> {
        val uid = requireUserId()
        val alreadySupported = uid in item.supporterUids
        val updates = mapOf(
            "supporterUids" to if (alreadySupported) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid),
            "supportCount" to FieldValue.increment(if (alreadySupported) -1L else 1L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            feedbackCol.document(item.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "feedback/${item.id}")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun moderateFeedback(
        feedbackId: String,
        status: RequestStatus,
        reply: String
    ): Result<Unit> {
        requireUserId()
        return try {
            feedbackCol.document(feedbackId).update(
                mapOf(
                    "status" to status.storageKey,
                    "headReply" to reply.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "feedback/$feedbackId")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun deleteFeedback(feedbackId: String): Result<Unit> {
        requireUserId()
        return try {
            feedbackCol.document(feedbackId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "feedback/$feedbackId")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun clearAllSchoolData(): Result<Unit> {
        requireUserId()
        return try {
            val collections = listOf(learnersCol, timetablesCol, resultsCol, newsCol, feedbackCol)
            for (col in collections) {
                val snap = col.get().await()
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            preferences.clearActiveChild()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "school_database")
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun selectActiveChild(childSchoolId: String) {
        preferences.setActiveChild(childSchoolId)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        preferences.setThemeMode(mode)
    }

    suspend fun toggleBookmark(newsId: String) {
        preferences.toggleBookmark(newsId)
    }

    suspend fun markArticleRead(newsId: String) {
        preferences.markNewsRead(newsId)
    }

    private fun parseEmails(csv: String): List<String> =
        csv.split(",", ";", "\n")
            .map { it.trim().lowercase() }
            .filter { it.contains("@") && it.length <= 200 }
            .distinct()
            .take(10)

    // --- Safe Snapshot Mappers (ESTIMATE pending server timestamps) ---

    private fun DocumentSnapshot.toUserProfile(): UserProfile? {
        val data = data ?: return null
        return UserProfile(
            id = id,
            ownerUid = data["ownerUid"] as? String ?: id,
            schoolId = data["schoolId"] as? String ?: "",
            email = data["email"] as? String ?: "",
            fullName = data["fullName"] as? String ?: "",
            role = data["role"] as? String ?: UserRole.STUDENT.storageKey,
            className = data["className"] as? String ?: "",
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toLearnerRecord(): LearnerRecord? {
        val data = data ?: return null
        val parents = (data["parentEmails"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return LearnerRecord(
            id = id,
            schoolId = data["schoolId"] as? String ?: id,
            fullName = data["fullName"] as? String ?: "",
            role = data["role"] as? String ?: UserRole.STUDENT.storageKey,
            className = data["className"] as? String ?: "",
            attendancePercent = (data["attendancePercent"] as? Number)?.toInt() ?: 100,
            classRank = data["classRank"] as? String ?: "—",
            learnerEmail = data["learnerEmail"] as? String ?: "",
            parentEmails = parents,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toTimetableEntry(): TimetableEntry? {
        val data = data ?: return null
        val viewers = (data["viewerEmails"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return TimetableEntry(
            id = id,
            ownerSchoolId = data["ownerSchoolId"] as? String ?: "",
            viewerEmails = viewers,
            dayOfWeek = (data["dayOfWeek"] as? Number)?.toInt() ?: 1,
            periodNumber = (data["periodNumber"] as? Number)?.toInt() ?: 1,
            startTime = data["startTime"] as? String ?: "",
            endTime = data["endTime"] as? String ?: "",
            subject = data["subject"] as? String ?: "",
            teacher = data["teacher"] as? String ?: "",
            room = data["room"] as? String ?: "",
            entryType = data["entryType"] as? String ?: "LESSON",
            accentKey = data["accentKey"] as? String ?: "blue",
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toExamResult(): ExamResult? {
        val data = data ?: return null
        val viewers = (data["viewerEmails"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return ExamResult(
            id = id,
            ownerSchoolId = data["ownerSchoolId"] as? String ?: "",
            viewerEmails = viewers,
            term = data["term"] as? String ?: "Term 3",
            subject = data["subject"] as? String ?: "",
            subjectCode = data["subjectCode"] as? String ?: "",
            score = (data["score"] as? Number)?.toInt() ?: 0,
            courseworkScore = (data["courseworkScore"] as? Number)?.toInt() ?: 0,
            examScore = (data["examScore"] as? Number)?.toInt() ?: 0,
            teacher = data["teacher"] as? String ?: "",
            remark = data["remark"] as? String ?: "",
            accentKey = data["accentKey"] as? String ?: "teal",
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toSchoolNewsItem(): SchoolNewsItem? {
        val data = data ?: return null
        return SchoolNewsItem(
            id = id,
            title = data["title"] as? String ?: "",
            summary = data["summary"] as? String ?: "",
            body = data["body"] as? String ?: "",
            category = data["category"] as? String ?: NewsCategory.CIRCULARS.storageKey,
            audience = data["audience"] as? String ?: "ALL",
            author = data["author"] as? String ?: "",
            publishedDate = data["publishedDate"] as? String ?: "",
            eventDate = data["eventDate"] as? String ?: "",
            venue = data["venue"] as? String ?: "",
            imageKey = data["imageKey"] as? String ?: "",
            pinned = data["pinned"] as? Boolean ?: false,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toFeedbackItem(): SchoolFeedbackItem? {
        val data = data ?: return null
        val supporters = (data["supporterUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return SchoolFeedbackItem(
            id = id,
            authorUid = data["authorUid"] as? String ?: "",
            authorSchoolId = data["authorSchoolId"] as? String ?: "",
            authorName = data["authorName"] as? String ?: "",
            authorRole = data["authorRole"] as? String ?: UserRole.STUDENT.storageKey,
            targetType = data["targetType"] as? String ?: "BOARD",
            targetId = data["targetId"] as? String ?: "",
            feedbackType = data["feedbackType"] as? String ?: FeedbackType.IDEA.storageKey,
            title = data["title"] as? String ?: "",
            message = data["message"] as? String ?: "",
            supportCount = (data["supportCount"] as? Number)?.toInt() ?: 0,
            supporterUids = supporters,
            status = data["status"] as? String ?: RequestStatus.OPEN.storageKey,
            headReply = data["headReply"] as? String ?: "",
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toHeadEmailRecord(): HeadEmailRecord? {
        val data = data ?: return null
        return HeadEmailRecord(
            id = id,
            email = data["email"] as? String ?: id,
            label = data["label"] as? String ?: "Head of School",
            addedByUid = data["addedByUid"] as? String ?: "",
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }
}
