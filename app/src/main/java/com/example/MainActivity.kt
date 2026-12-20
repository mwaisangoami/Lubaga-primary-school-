package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CloudCampusRepository
import com.example.data.GoogleAuthHelper
import com.example.data.GoogleSignInResult
import com.example.data.SessionPreferences
import com.example.ui.CampusUiState
import com.example.ui.CampusViewModel
import com.example.ui.MainTab
import com.example.ui.screens.ArticleReaderScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.theme.CampusHubTheme
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = SessionPreferences(applicationContext)
        val repository = CloudCampusRepository(applicationContext, prefs)

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val themeMode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)

            var firebaseUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
            var authBusy by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    firebaseUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            CampusHubTheme(themeMode = themeMode) {
                val activeUser = firebaseUser
                if (activeUser == null) {
                    val snackbarHostState = remember { SnackbarHostState() }
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets(0, 0, 0, 0)
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            AuthScreen(
                                isSignedInNeedsProfile = false,
                                signedInEmail = "",
                                initialDisplayName = "",
                                authError = authError,
                                isBusy = authBusy,
                                onGoogleSignIn = {
                                    scope.launch {
                                        authBusy = true
                                        authError = null
                                        when (val res = GoogleAuthHelper.signInWithGoogle(context)) {
                                            is GoogleSignInResult.Success -> firebaseUser = res.user
                                            is GoogleSignInResult.Cancelled -> Unit
                                            is GoogleSignInResult.Error -> authError = res.message
                                        }
                                        authBusy = false
                                    }
                                },
                                onCompleteProfile = { _, _, _, _ -> },
                                onSignOut = {},
                                onClearError = { authError = null }
                            )
                        }
                    }
                } else {
                    key(activeUser.uid) {
                        val vm: CampusViewModel = viewModel(
                            key = activeUser.uid,
                            factory = CampusViewModel.Factory(activeUser, repository)
                        )
                        val state by vm.uiState.collectAsStateWithLifecycle()

                        LubagaSchoolRoot(
                            firebaseUser = activeUser,
                            state = state,
                            viewModel = vm,
                            onSignOut = {
                                scope.launch {
                                    GoogleAuthHelper.signOut(context)
                                    firebaseUser = null
                                    authError = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private data class NavItem(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItem(MainTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItem(MainTab.TIMETABLE, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavItem(MainTab.RESULTS, Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    NavItem(MainTab.NEWS, Icons.Rounded.Newspaper, Icons.Outlined.Newspaper),
    NavItem(MainTab.VOICE, Icons.Rounded.Forum, Icons.Outlined.Forum)
)

@Composable
private fun LubagaSchoolRoot(
    firebaseUser: FirebaseUser,
    state: CampusUiState,
    viewModel: CampusViewModel,
    onSignOut: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val textToolbar = LocalTextToolbar.current

    LaunchedEffect(state.selectedTab, state.openArticleId, state.showProfileScreen, state.currentUser?.id) {
        textToolbar.hide()
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(state.loadError) {
        val err = state.loadError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
        }
    }

    if (!state.isReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val currentUser = state.currentUser
    if (currentUser == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                AuthScreen(
                    isSignedInNeedsProfile = true,
                    signedInEmail = firebaseUser.email.orEmpty(),
                    initialDisplayName = firebaseUser.displayName.orEmpty(),
                    authError = state.authError,
                    isBusy = state.authBusy || state.isBootstrappedHead,
                    onGoogleSignIn = {},
                    onCompleteProfile = viewModel::completeProfileSetup,
                    onSignOut = onSignOut,
                    onClearError = viewModel::clearAuthError
                )
            }
        }
        return
    }

    val openArticle = state.openArticleId?.let { id -> state.news.firstOrNull { it.id == id } }
    if (openArticle != null) {
        val articleComments = remember(state.allFeedback, openArticle.id) {
            state.allFeedback.filter { it.targetType == "NEWS" && it.targetId == openArticle.id }
        }
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            ArticleReaderScreen(
                article = openArticle,
                isBookmarked = openArticle.id in state.bookmarkedNewsIds,
                comments = articleComments,
                currentUser = currentUser,
                onBack = viewModel::closeArticle,
                onToggleBookmark = { viewModel.toggleBookmark(openArticle) },
                onPostComment = { msg -> viewModel.submitArticleComment(openArticle.id, msg) },
                onDeleteComment = viewModel::deleteFeedback,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    if (state.showProfileScreen) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            ProfileScreen(
                state = state,
                onBack = viewModel::closeProfile,
                onThemeChange = viewModel::setThemeMode,
                onAddLearner = viewModel::addLearner,
                onUpdateLearner = viewModel::updateLearner,
                onDeleteLearner = viewModel::deleteLearner,
                onAssignHeadEmail = viewModel::assignHeadEmail,
                onRemoveHeadEmail = viewModel::removeHeadEmail,
                onClearAllData = viewModel::clearAllSchoolData,
                onSignOut = onSignOut,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { item ->
                            val selected = state.selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                    MainTabContent(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = state.selectedTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                MainTabContent(
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun MainTabContent(
    state: CampusUiState,
    viewModel: CampusViewModel,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        when (state.selectedTab) {
            MainTab.HOME -> HomeDashboardScreen(
                state = state,
                onNavigateTab = viewModel::selectTab,
                onSelectChild = viewModel::selectActiveChild,
                onOpenArticle = viewModel::openArticle,
                onOpenProfile = viewModel::openProfile,
                onAddLearner = viewModel::addLearner
            )
            MainTab.TIMETABLE -> TimetableScreen(
                state = state,
                onSelectDay = viewModel::selectDay,
                onSelectChild = viewModel::selectActiveChild,
                onAddPeriod = viewModel::addTimetablePeriod,
                onDeletePeriod = viewModel::deleteTimetablePeriod
            )
            MainTab.RESULTS -> ResultsScreen(
                state = state,
                onSelectTerm = viewModel::selectTerm,
                onSelectChild = viewModel::selectActiveChild,
                onAddResult = viewModel::addExamResult,
                onDeleteResult = viewModel::deleteExamResult
            )
            MainTab.NEWS -> NewsScreen(
                state = state,
                onSelectCategory = viewModel::selectNewsCategory,
                onSearchChange = viewModel::updateNewsSearch,
                onToggleBookmarkedFilter = viewModel::toggleBookmarkedFilter,
                onOpenArticle = viewModel::openArticle,
                onToggleBookmark = viewModel::toggleBookmark,
                onPostNotice = viewModel::postNotice,
                onDeleteNotice = viewModel::deleteNotice
            )
            MainTab.VOICE -> VoiceScreen(
                state = state,
                onSubmitFeedback = viewModel::submitBoardFeedback,
                onToggleSupport = viewModel::toggleSupportFeedback,
                onModerate = viewModel::moderateFeedback,
                onDelete = viewModel::deleteFeedback
            )
        }
    }
}
