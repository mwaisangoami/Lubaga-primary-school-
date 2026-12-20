package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CloudCampusRepository
import com.example.data.ExamResult
import com.example.data.FeedbackType
import com.example.data.HEAD_BOOTSTRAP_EMAIL
import com.example.data.HeadEmailRecord
import com.example.data.LearnerRecord
import com.example.data.NewsCategory
import com.example.data.RequestStatus
import com.example.data.SchoolFeedbackItem
import com.example.data.SchoolNewsItem
import com.example.data.TimetableEntry
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class MainTab(val label: String) {
    HOME("Home"),
    TIMETABLE("Schedule"),
    RESULTS("Results"),
    NEWS("News"),
    VOICE("Voice")
}

data class CampusUiState(
    val isReady: Boolean = false,
    val currentUser: UserProfile? = null,
    val isBootstrappedHead: Boolean = false,
    val isDesigner: Boolean = false,
    val headEmails: List<HeadEmailRecord> = emptyList(),
    val loadError: String? = null,
    val selectableLearners: List<LearnerRecord> = emptyList(),
    val activeLearner: LearnerRecord? = null,
    val timetable: List<TimetableEntry> = emptyList(),
    val results: List<ExamResult> = emptyList(),
    val news: List<SchoolNewsItem> = emptyList(),
    val bookmarkedNewsIds: Set<String> = emptySet(),
    val readNewsIds: Set<String> = emptySet(),
    val boardFeedback: List<SchoolFeedbackItem> = emptyList(),
    val allFeedback: List<SchoolFeedbackItem> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val authError: String? = null,
    val authBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val selectedTab: MainTab = MainTab.HOME,
    val selectedDayOfWeek: Int = defaultWeekday(),
    val selectedTerm: String = "Term 3",
    val selectedNewsCategory: String = "ALL",
    val newsSearchQuery: String = "",
    val showBookmarkedOnly: Boolean = false,
    val openArticleId: String? = null,
    val showProfileScreen: Boolean = false
) {
    val isHeadOfSchool: Boolean
        get() = isBootstrappedHead || currentUser?.userRole?.canManageDatabase == true
}

private fun defaultWeekday(): Int {
    return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        else -> 1
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CampusViewModel(
    private val firebaseUser: FirebaseUser,
    private val repository: CloudCampusRepository
) : ViewModel() {

    private val uid: String = firebaseUser.uid
    private val emailLower: String = firebaseUser.email?.trim()?.lowercase().orEmpty()
    private val _isHeadVerified = MutableStateFlow(
        firebaseUser.isEmailVerified && emailLower == HEAD_BOOTSTRAP_EMAIL
    )
    private val _authError = MutableStateFlow<String?>(null)
    private val _authBusy = MutableStateFlow(false)
    private val _feedback = MutableStateFlow<String?>(null)

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    private val _selectedDay = MutableStateFlow(defaultWeekday())
    private val _selectedTerm = MutableStateFlow("Term 3")
    private val _selectedNewsCategory = MutableStateFlow("ALL")
    private val _newsSearchQuery = MutableStateFlow("")
    private val _showBookmarkedOnly = MutableStateFlow(false)
    private val _openArticleId = MutableStateFlow<String?>(null)
    private val _showProfile = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            try {
                val head = repository.checkIsHeadUser(firebaseUser)
                _isHeadVerified.value = head
                if (head) {
                    repository.ensureHeadProfileIfEligible(firebaseUser)
                        .onFailure { _authError.value = it.message }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _authError.value = e.message
            }
        }
    }

    val uiState: StateFlow<CampusUiState> = buildUiStateFlow()

    private fun buildUiStateFlow(): StateFlow<CampusUiState> {
        val profileResultFlow = repository.observeMyProfile(uid)

        val effectiveHeadFlow = combine(_isHeadVerified, profileResultFlow) { isVerifiedHead, profRes ->
            isVerifiedHead || profRes.getOrNull()?.userRole == UserRole.HEAD
        }

        val selectableLearnersFlow = effectiveHeadFlow.flatMapLatest { isHead ->
            repository.observeLearners(isHead = isHead, emailLower = emailLower)
        }

        val headEmailsFlow = effectiveHeadFlow.flatMapLatest { isHead ->
            repository.observeHeadEmails(isHead = isHead)
        }

        val activeLearnerFlow = combine(
            selectableLearnersFlow,
            repository.activeChildId
        ) { learners, chosenId ->
            learners.firstOrNull { it.schoolId == chosenId } ?: learners.firstOrNull()
        }

        val timetableFlow = combine(effectiveHeadFlow, activeLearnerFlow) { isHead, learner ->
            isHead to learner?.schoolId
        }.flatMapLatest { (isHead, schoolId) ->
            repository.observeTimetable(isHead = isHead, emailLower = emailLower, learnerSchoolId = schoolId)
        }

        val resultsFlow = combine(effectiveHeadFlow, activeLearnerFlow) { isHead, learner ->
            isHead to learner?.schoolId
        }.flatMapLatest { (isHead, schoolId) ->
            repository.observeResults(isHead = isHead, emailLower = emailLower, learnerSchoolId = schoolId)
        }

        val navStateFlow = combine(
            _selectedTab,
            _selectedDay,
            _selectedTerm,
            _selectedNewsCategory,
            _newsSearchQuery
        ) { tab, day, term, cat, query ->
            NavSnapshot(tab, day, term, cat, query)
        }

        val metaStateFlow = combine(
            _authError,
            _authBusy,
            _feedback,
            repository.themeMode,
            effectiveHeadFlow
        ) { authErr, authBusy, fb, theme, isHead ->
            MetaSnapshot(authErr, authBusy, fb, theme, isHead)
        }

        val overlayFlow = combine(
            _showBookmarkedOnly,
            _openArticleId,
            _showProfile,
            repository.bookmarkedNewsIds,
            repository.readNewsIds
        ) { bookmarked, articleId, profile, bmIds, readIds ->
            OverlaySnapshot(bookmarked, articleId, profile, bmIds, readIds)
        }

        val contentFlow = combine(
            timetableFlow,
            resultsFlow,
            repository.observeNews(),
            repository.observeFeedback(),
            headEmailsFlow
        ) { tt, res, newsRes, fbRes, headList ->
            val allFb = fbRes.getOrElse { emptyList() }
            ContentSnapshot(
                timetable = tt,
                results = res,
                news = newsRes.getOrElse { emptyList() },
                boardFeedback = allFb.filter { it.targetType == "BOARD" },
                allFeedback = allFb,
                headEmails = headList,
                error = newsRes.exceptionOrNull()?.message ?: fbRes.exceptionOrNull()?.message
            )
        }

        return combine(
            combine(profileResultFlow, selectableLearnersFlow, activeLearnerFlow, ::Triple),
            contentFlow,
            navStateFlow,
            metaStateFlow,
            overlayFlow
        ) { userTriple, content, nav, meta, overlay ->
            val profRes = userTriple.first
            val loadErr = profRes.exceptionOrNull()?.message ?: content.error
            CampusUiState(
                isReady = true,
                currentUser = profRes.getOrNull(),
                isBootstrappedHead = meta.isHead,
                isDesigner = firebaseUser.isEmailVerified && emailLower == HEAD_BOOTSTRAP_EMAIL,
                headEmails = content.headEmails,
                loadError = loadErr,
                selectableLearners = userTriple.second,
                activeLearner = userTriple.third,
                timetable = content.timetable,
                results = content.results,
                news = content.news,
                bookmarkedNewsIds = overlay.bookmarkedIds,
                readNewsIds = overlay.readIds,
                boardFeedback = content.boardFeedback,
                allFeedback = content.allFeedback,
                themeMode = meta.themeMode,
                authError = meta.authError,
                authBusy = meta.authBusy,
                feedbackMessage = meta.feedback,
                selectedTab = nav.tab,
                selectedDayOfWeek = nav.day,
                selectedTerm = nav.term,
                selectedNewsCategory = nav.newsCategory,
                newsSearchQuery = nav.newsQuery,
                showBookmarkedOnly = overlay.showBookmarkedOnly,
                openArticleId = overlay.openArticleId,
                showProfileScreen = overlay.showProfile
            )
        }.catch { err ->
            if (err is CancellationException) throw err
            emit(CampusUiState(isReady = true, loadError = err.message ?: "Unable to sync with cloud."))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CampusUiState()
        )
    }

    private data class ContentSnapshot(
        val timetable: List<TimetableEntry>,
        val results: List<ExamResult>,
        val news: List<SchoolNewsItem>,
        val boardFeedback: List<SchoolFeedbackItem>,
        val allFeedback: List<SchoolFeedbackItem>,
        val headEmails: List<HeadEmailRecord>,
        val error: String?
    )

    private data class NavSnapshot(
        val tab: MainTab,
        val day: Int,
        val term: String,
        val newsCategory: String,
        val newsQuery: String
    )

    private data class MetaSnapshot(
        val authError: String?,
        val authBusy: Boolean,
        val feedback: String?,
        val themeMode: ThemeMode,
        val isHead: Boolean
    )

    private data class OverlaySnapshot(
        val showBookmarkedOnly: Boolean,
        val openArticleId: String?,
        val showProfile: Boolean,
        val bookmarkedIds: Set<String>,
        val readIds: Set<String>
    )

    // Profile Setup (after Google Sign-In for first-time Students/Pupils/Parents)
    fun clearAuthError() {
        _authError.value = null
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun completeProfileSetup(
        fullName: String,
        schoolId: String,
        role: UserRole,
        className: String
    ) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            repository.createOrUpdateMyProfile(
                user = firebaseUser,
                fullName = fullName,
                schoolId = schoolId,
                role = role,
                className = className
            ).onSuccess { saved ->
                _feedback.value = "Welcome to Lubaga Primary School, ${saved.fullName}"
            }.onFailure { err ->
                _authError.value = err.message ?: "Could not save profile."
            }
            _authBusy.value = false
        }
    }

    // Navigation & Filters
    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        _showProfile.value = false
        _openArticleId.value = null
    }

    fun selectDay(day: Int) {
        _selectedDay.value = day.coerceIn(1, 5)
    }

    fun selectTerm(term: String) {
        _selectedTerm.value = term
    }

    fun selectNewsCategory(category: String) {
        _selectedNewsCategory.value = category
    }

    fun updateNewsSearch(query: String) {
        _newsSearchQuery.value = query
    }

    fun toggleBookmarkedFilter() {
        _showBookmarkedOnly.value = !_showBookmarkedOnly.value
    }

    fun openArticle(article: SchoolNewsItem) {
        _openArticleId.value = article.id
        if (article.id !in uiState.value.readNewsIds) {
            viewModelScope.launch { repository.markArticleRead(article.id) }
        }
    }

    fun closeArticle() {
        _openArticleId.value = null
    }

    fun openProfile() {
        _showProfile.value = true
    }

    fun closeProfile() {
        _showProfile.value = false
    }

    fun selectActiveChild(childSchoolId: String) {
        viewModelScope.launch {
            repository.selectActiveChild(childSchoolId)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun clearAllSchoolData() {
        if (!uiState.value.isHeadOfSchool) return
        viewModelScope.launch {
            repository.clearAllSchoolData()
                .onSuccess {
                    _showProfile.value = false
                    _openArticleId.value = null
                    _selectedTab.value = MainTab.HOME
                    _feedback.value = "All Lubaga Primary School cloud records cleared"
                }
                .onFailure {
                    _feedback.value = it.message ?: "Action denied"
                }
        }
    }

    // --- Head of School Transfer / Assignment ---

    fun assignHeadEmail(email: String, label: String) {
        if (!uiState.value.isHeadOfSchool && !uiState.value.isDesigner) return
        viewModelScope.launch {
            repository.assignHeadEmail(email, label)
                .onSuccess { _feedback.value = "Head of School assigned to ${email.trim().lowercase()}" }
                .onFailure { _feedback.value = it.message ?: "Could not assign Head of School" }
        }
    }

    fun removeHeadEmail(email: String) {
        if (!uiState.value.isHeadOfSchool && !uiState.value.isDesigner) return
        viewModelScope.launch {
            repository.removeHeadEmail(email)
                .onSuccess { _feedback.value = "Removed ${email.trim().lowercase()} from Head of School access" }
                .onFailure { _feedback.value = it.message ?: "Could not remove Head email" }
        }
    }

    // --- Head of School Learner Management ---

    fun addLearner(
        fullName: String,
        schoolId: String,
        role: UserRole,
        className: String,
        attendancePercent: Int,
        classRank: String,
        learnerEmail: String,
        parentEmailsCsv: String
    ) {
        if (!uiState.value.isHeadOfSchool) return
        viewModelScope.launch {
            repository.headAddLearner(
                fullName = fullName,
                schoolId = schoolId,
                role = role,
                className = className,
                attendancePercent = attendancePercent,
                classRank = classRank,
                learnerEmail = learnerEmail,
                parentEmailsCsv = parentEmailsCsv
            ).onSuccess { learner ->
                _feedback.value = "Synced ${learner.fullName} (${learner.schoolId}) to cloud"
            }.onFailure {
                _feedback.value = it.message ?: "Could not add learner"
            }
        }
    }

    fun updateLearner(
        schoolId: String,
        className: String,
        attendancePercent: Int,
        classRank: String,
        learnerEmail: String,
        parentEmailsCsv: String
    ) {
        if (!uiState.value.isHeadOfSchool) return
        viewModelScope.launch {
            repository.headUpdateLearner(
                schoolId = schoolId,
                className = className,
                attendancePercent = attendancePercent,
                classRank = classRank,
                learnerEmail = learnerEmail,
                parentEmailsCsv = parentEmailsCsv
            ).onSuccess {
                _feedback.value = "Updated learner & synced access emails"
            }.onFailure {
                _feedback.value = it.message ?: "Could not update learner"
            }
        }
    }

    fun deleteLearner(schoolId: String, fullName: String) {
        if (!uiState.value.isHeadOfSchool) return
        viewModelScope.launch {
            repository.headDeleteLearner(schoolId)
                .onSuccess { _feedback.value = "Removed $fullName" }
                .onFailure { _feedback.value = it.message ?: "Could not remove learner" }
        }
    }

    // --- Head of School Official Records ---

    fun addTimetablePeriod(
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        subject: String,
        teacher: String,
        room: String,
        entryType: String,
        accentKey: String
    ) {
        if (!uiState.value.isHeadOfSchool) return
        val learner = uiState.value.activeLearner ?: return
        if (subject.isBlank()) {
            _feedback.value = "Subject name is required"
            return
        }
        val existingCount = uiState.value.timetable.count { it.dayOfWeek == dayOfWeek }
        viewModelScope.launch {
            repository.addTimetableEntry(
                learner = learner,
                dayOfWeek = dayOfWeek,
                periodNumber = existingCount + 1,
                startTime = startTime,
                endTime = endTime,
                subject = subject,
                teacher = teacher,
                room = room,
                entryType = entryType,
                accentKey = accentKey
            ).onSuccess {
                _selectedDay.value = dayOfWeek
                _feedback.value = "Published ${subject.trim()} for ${learner.fullName}"
            }.onFailure {
                _feedback.value = it.message ?: "Action denied"
            }
        }
    }

    fun deleteTimetablePeriod(entry: TimetableEntry) {
        if (!uiState.value.isHeadOfSchool) return
        viewModelScope.launch {
            repository.deleteTimetableEntry(entry.id)
                .onSuccess { _feedback.value = "Removed ${entry.subject}" }
                .onFailure { _feedback.value = it.message ?: "Action denied" }
        }
    }

    fun addExamResult(
        term: String,
        subject: String,
        subjectCode: String,
        courseworkScore: Int,
        examScore: Int,
        teacher: String,
        remark: String,
        accentKey: String
    ) {
        if (!uiState.value.isHeadOfSchool) return
        val learner = uiState.value.activeLearner ?: return
        if (subject.isBlank()) {
            _feedback.value = "Subject name is required"
            return
        }
        val total = (courseworkScore.coerceIn(0, 30) + examScore.coerceIn(0, 70)).coerceIn(0, 100)
        viewModelScope.launch {
            repository.addExamResult(
                learner = learner,
                term = term,
                subject = subject,
                subjectCode = subjectCode,
                courseworkScore = courseworkScore,
                examScore = examScore,
                teacher = teacher,
                remark = remark,
                accentKey = accentKey
            ).onSuccess {
                _selectedTerm.value = term
                _feedback.value = "Published $total% in ${subject.trim()} for ${learner.fullName}"
            }.onFailure {
                _feedback.value = it.message ?: "Action denied"
            }
        }
    }

    fun deleteExamResult(result: ExamResult) {
        if (!uiState.value.isHeadOfSchool) return
        viewModelScope.launch {
            repository.deleteExamResult(result.id)
                .onSuccess { _feedback.value = "Removed ${result.subject} result" }
                .onFailure { _feedback.value = it.message ?: "Action denied" }
        }
    }

    fun toggleBookmark(article: SchoolNewsItem) {
        viewModelScope.launch { repository.toggleBookmark(article.id) }
    }

    fun postNotice(
        title: String,
        summary: String,
        body: String,
        category: NewsCategory,
        audience: String,
        eventDate: String,
        venue: String
    ) {
        val actor = uiState.value.currentUser ?: return
        if (!uiState.value.isHeadOfSchool) return
        if (title.isBlank() || summary.isBlank()) {
            _feedback.value = "Title and summary are required"
            return
        }
        viewModelScope.launch {
            repository.addNewsArticle(actor, title, summary, body, category, audience, eventDate, venue)
                .onSuccess { _feedback.value = "Official notice synced live to all devices" }
                .onFailure { _feedback.value = it.message ?: "Action denied" }
        }
    }

    fun deleteNotice(article: SchoolNewsItem) {
        if (!uiState.value.isHeadOfSchool) return
        viewModelScope.launch {
            repository.deleteNewsArticle(article.id)
                .onSuccess {
                    if (_openArticleId.value == article.id) _openArticleId.value = null
                    _feedback.value = "Notice removed"
                }
                .onFailure { _feedback.value = it.message ?: "Action denied" }
        }
    }

    // --- Shared Community Actions ---

    fun submitBoardFeedback(type: FeedbackType, title: String, message: String) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.submitFeedback(user, "BOARD", "", type, title, message)
                .onSuccess {
                    _feedback.value = if (type == FeedbackType.IDEA) {
                        "Idea shared with Head of School"
                    } else {
                        "Comment posted live"
                    }
                }
                .onFailure { _feedback.value = it.message ?: "Could not post" }
        }
    }

    fun submitArticleComment(articleId: String, message: String) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.submitFeedback(user, "NEWS", articleId, FeedbackType.COMMENT, "", message)
                .onSuccess { _feedback.value = "Comment added live" }
                .onFailure { _feedback.value = it.message ?: "Could not post comment" }
        }
    }

    fun toggleSupportFeedback(item: SchoolFeedbackItem) {
        viewModelScope.launch {
            repository.toggleSupportFeedback(item)
                .onFailure { _feedback.value = it.message ?: "Could not update support" }
        }
    }

    fun moderateFeedback(feedbackId: String, status: RequestStatus, reply: String) {
        if (!uiState.value.isHeadOfSchool) return
        viewModelScope.launch {
            repository.moderateFeedback(feedbackId, status, reply)
                .onSuccess { _feedback.value = "Updated status to ${status.label}" }
                .onFailure { _feedback.value = it.message ?: "Action denied" }
        }
    }

    fun deleteFeedback(item: SchoolFeedbackItem) {
        viewModelScope.launch {
            repository.deleteFeedback(item.id)
                .onSuccess { _feedback.value = "Removed entry" }
                .onFailure { _feedback.value = it.message ?: "Action denied" }
        }
    }

    class Factory(
        private val firebaseUser: FirebaseUser,
        private val repository: CloudCampusRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CampusViewModel(firebaseUser, repository) as T
        }
    }
}
