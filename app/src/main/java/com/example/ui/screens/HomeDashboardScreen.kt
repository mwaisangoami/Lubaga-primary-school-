package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.RequestStatus
import com.example.data.SchoolNewsItem
import com.example.data.UserRole
import com.example.ui.CampusUiState
import com.example.ui.CampusVisuals
import com.example.ui.MainTab
import com.example.ui.components.DatabaseAuthorityBanner
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.ParentChildSwitcher
import com.example.ui.components.RoleBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.AcademicGoldSoft
import com.example.ui.theme.OxfordIndigo
import com.example.ui.theme.OxfordIndigoLight

@Composable
fun HomeDashboardScreen(
    state: CampusUiState,
    onNavigateTab: (MainTab) -> Unit,
    onSelectChild: (String) -> Unit,
    onOpenArticle: (SchoolNewsItem) -> Unit,
    onOpenProfile: () -> Unit,
    onAddLearner: (
        fullName: String,
        schoolId: String,
        role: UserRole,
        className: String,
        attendancePercent: Int,
        classRank: String,
        learnerEmail: String,
        parentEmailsCsv: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val user = state.currentUser ?: return
    val learner = state.activeLearner
    val isHead = state.isHeadOfSchool
    var showAddLearnerDialog by rememberSaveable { mutableStateOf(false) }

    val todayPeriods = remember(state.timetable, state.selectedDayOfWeek) {
        state.timetable.filter { it.dayOfWeek == state.selectedDayOfWeek && it.entryType != "BREAK" }
    }
    val nextClass = todayPeriods.firstOrNull()

    val termResults = remember(state.results) {
        val t3 = state.results.filter { it.term == "Term 3" }
        if (t3.isNotEmpty()) t3 else state.results
    }
    val averageScore = remember(termResults) {
        if (termResults.isEmpty()) 0 else termResults.map { it.score }.average().toInt()
    }
    val unreadNews = remember(state.news, state.readNewsIds) {
        state.news.count { it.id !in state.readNewsIds }
    }
    val openRequests = remember(state.boardFeedback) {
        state.boardFeedback.count { it.requestStatus == RequestStatus.OPEN || it.requestStatus == RequestStatus.REVIEWING }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Lubaga Primary School",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            RoleBadge(role = user.userRole, compact = true)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Hello, ${user.fullName.substringBefore(" ")}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${user.className} • Nnyelele, Bujonde, Kyela, Mbeya",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("profile_avatar_button"),
                        shape = CircleShape,
                        color = Color.Transparent
                    ) {
                        InitialsAvatar(
                            fullName = user.fullName,
                            size = 50.dp,
                            containerColor = if (isHead) AcademicGoldSoft else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (isHead) Color(0xFF6B4800) else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            item { DatabaseAuthorityBanner(isHeadOfSchool = isHead) }

            if ((user.userRole == UserRole.PARENT || isHead) && state.selectableLearners.isNotEmpty()) {
                item {
                    ParentChildSwitcher(
                        children = state.selectableLearners,
                        activeChildId = learner?.schoolId,
                        onSelectChild = onSelectChild,
                        headerLabel = if (isHead) "Managing Learner Records" else "Viewing Child Profile"
                    )
                }
            }

            item {
                if (isHead) {
                    HeadSpotlightCard(
                        learnerCount = state.selectableLearners.size,
                        newsCount = state.news.size,
                        openRequests = openRequests,
                        assignedHeadEmail = state.headEmails.firstOrNull()?.email,
                        onAddLearner = { showAddLearnerDialog = true },
                        onOpenNews = { onNavigateTab(MainTab.NEWS) },
                        onOpenVoice = { onNavigateTab(MainTab.VOICE) },
                        onAssignHead = onOpenProfile
                    )
                } else {
                    NextClassSpotlightCard(
                        learnerName = learner?.fullName ?: user.fullName,
                        dayLabel = CampusVisuals.dayFullLabel(state.selectedDayOfWeek),
                        periodCount = todayPeriods.size,
                        subject = nextClass?.subject ?: "No Classes Scheduled Yet",
                        timeRange = nextClass?.let { "${it.startTime} – ${it.endTime}" } ?: "Head of School will add timetable",
                        room = nextClass?.room ?: "Nnyelele, Bujonde, Kyela",
                        teacher = nextClass?.teacher ?: "Official Schedule",
                        onClick = { onNavigateTab(MainTab.TIMETABLE) }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricSnapshotCard(
                        label = if (termResults.isNotEmpty()) "Average" else "Results",
                        value = if (termResults.isNotEmpty()) "$averageScore%" else "—",
                        subtitle = if (termResults.isNotEmpty()) CampusVisuals.gradeBandLabel(averageScore).substringBefore(" ") else "None yet",
                        icon = Icons.Rounded.TrendingUp,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = { onNavigateTab(MainTab.RESULTS) },
                        modifier = Modifier.weight(1f)
                    )
                    MetricSnapshotCard(
                        label = "Attendance",
                        value = if (learner != null) "${learner.attendancePercent}%" else "—",
                        subtitle = if (learner != null) "This term" else "No learner",
                        icon = Icons.Rounded.CheckCircle,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onNavigateTab(MainTab.RESULTS) },
                        modifier = Modifier.weight(1f)
                    )
                    MetricSnapshotCard(
                        label = "Notices",
                        value = "$unreadNews",
                        subtitle = "Unread",
                        icon = Icons.Rounded.Newspaper,
                        accent = MaterialTheme.colorScheme.tertiary,
                        onClick = { onNavigateTab(MainTab.NEWS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onNavigateTab(MainTab.VOICE) }
                        .testTag("home_voice_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.tertiary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isHead) Icons.Rounded.Forum else Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHead) "Review Student & Parent Requests" else "Share a Comment or Idea",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = if (isHead) {
                                    if (openRequests == 0) "No open comments or ideas yet"
                                    else "$openRequests open items waiting for your response"
                                } else {
                                    "Tell the Head of School what you'd like to do next"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Voice board",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            if (termResults.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recent Results",
                        actionLabel = "Full report",
                        onAction = { onNavigateTab(MainTab.RESULTS) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(termResults.take(5), key = { it.id }) { result ->
                            val gradeColor = CampusVisuals.gradeColor(result.score)
                            Surface(
                                modifier = Modifier
                                    .width(142.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onNavigateTab(MainTab.RESULTS) },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = result.subjectCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = gradeColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = result.letterGrade,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = gradeColor,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${result.score}%",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = result.subject,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.news.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Campus Highlights",
                        actionLabel = "All news",
                        onAction = { onNavigateTab(MainTab.NEWS) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.news.take(4), key = { it.id }) { article ->
                            val drawableRes = CampusVisuals.newsDrawable(article.imageKey)
                            Surface(
                                modifier = Modifier
                                    .width(250.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onOpenArticle(article) },
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column {
                                    if (drawableRes != null) {
                                        Image(
                                            painter = painterResource(id = drawableRes),
                                            contentDescription = article.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(120.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(OxfordIndigo, OxfordIndigoLight)
                                                    )
                                                )
                                                .padding(14.dp),
                                            contentAlignment = Alignment.BottomStart
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Newspaper,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.7f),
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = article.newsCategory.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = article.publishedDate,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = article.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddLearnerDialog) {
        AddLearnerDialog(
            onDismiss = { showAddLearnerDialog = false },
            onSave = { name, id, role, className, att, rank, learnerEmail, parentEmails ->
                onAddLearner(name, id, role, className, att, rank, learnerEmail, parentEmails)
                showAddLearnerDialog = false
            }
        )
    }
}

@Composable
private fun HeadSpotlightCard(
    learnerCount: Int,
    newsCount: Int,
    openRequests: Int,
    assignedHeadEmail: String?,
    onAddLearner: () -> Unit,
    onOpenNews: () -> Unit,
    onOpenVoice: () -> Unit,
    onAssignHead: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = OxfordIndigo,
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(OxfordIndigo, OxfordIndigoLight)))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = AcademicGold.copy(alpha = 0.25f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = Color(0xFFFFD875),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Database Controller",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFE59D)
                            )
                        }
                    }
                    Text(
                        text = "$learnerCount Learners",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Text(
                    text = if (learnerCount == 0) {
                        "Lubaga Primary School is empty & ready for your records"
                    } else {
                        "Manage Schedules, Results & School Notices"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = buildString {
                        append("$newsCount notices published • $openRequests open community items")
                        if (!assignedHeadEmail.isNullOrBlank()) {
                            append("\nHead: $assignedHeadEmail")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .clickable(onClick = onAddLearner)
                            .testTag("home_add_learner_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = OxfordIndigo, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Add Learner",
                                style = MaterialTheme.typography.labelMedium,
                                color = OxfordIndigo,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = AcademicGold.copy(alpha = 0.28f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .clickable(onClick = onAssignHead)
                            .testTag("home_assign_head_button")
                    ) {
                        Text(
                            text = if (assignedHeadEmail.isNullOrBlank()) "Assign Head" else "Change Head",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFFE59D),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .clickable(onClick = if (openRequests > 0) onOpenVoice else onOpenNews)
                    ) {
                        Text(
                            text = if (openRequests > 0) "Requests" else "Notice",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddLearnerDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, UserRole, String, Int, String, String, String) -> Unit
) {
    var role by rememberSaveable { mutableStateOf(UserRole.STUDENT) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var schoolId by rememberSaveable { mutableStateOf("") }
    var className by rememberSaveable { mutableStateOf("") }
    var attendance by rememberSaveable { mutableStateOf("100") }
    var rank by rememberSaveable { mutableStateOf("") }
    var learnerEmail by rememberSaveable { mutableStateOf("") }
    var parentEmails by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Learner • Lubaga Primary School") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == UserRole.STUDENT,
                        onClick = { role = UserRole.STUDENT },
                        label = { Text("Student") }
                    )
                    FilterChip(
                        selected = role == UserRole.PUPIL,
                        onClick = { role = UserRole.PUPIL },
                        label = { Text("Pupil") }
                    )
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = schoolId,
                    onValueChange = { schoolId = it },
                    label = { Text(if (role == UserRole.STUDENT) "Student ID (e.g. LUB-S01)" else "Pupil ID (e.g. LUB-P01)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it },
                    label = { Text("Class / Grade") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = attendance,
                        onValueChange = { attendance = it.filter(Char::isDigit).take(3) },
                        label = { Text("Attendance %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rank,
                        onValueChange = { rank = it },
                        label = { Text("Rank (opt)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = learnerEmail,
                    onValueChange = { learnerEmail = it },
                    label = { Text("Student/Pupil Google Email (opt)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = parentEmails,
                    onValueChange = { parentEmails = it },
                    label = { Text("Parent Google Email(s) (opt)") },
                    supportingText = { Text("Separate multiple emails with commas") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val att = attendance.toIntOrNull()?.coerceIn(0, 100) ?: 100
                    onSave(fullName, schoolId, role, className, att, rank, learnerEmail, parentEmails)
                },
                enabled = fullName.isNotBlank() && schoolId.trim().length >= 2 && className.isNotBlank()
            ) {
                Text("Add Learner")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun NextClassSpotlightCard(
    learnerName: String,
    dayLabel: String,
    periodCount: Int,
    subject: String,
    timeRange: String,
    room: String,
    teacher: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("home_next_class_card"),
        shape = RoundedCornerShape(24.dp),
        color = OxfordIndigo,
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(OxfordIndigo, OxfordIndigoLight)))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFFFD875),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$dayLabel • $periodCount Classes",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    Text(
                        text = learnerName.substringBefore(" "),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
                Text(
                    text = subject,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = timeRange,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFFFFE59D)
                        )
                        Text(
                            text = "$room  •  $teacher",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Open timetable",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricSnapshotCard(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = "$label\n$subtitle",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}
