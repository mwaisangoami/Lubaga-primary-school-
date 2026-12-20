package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FeedbackType
import com.example.data.RequestStatus
import com.example.data.SchoolFeedbackItem
import com.example.ui.CampusUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.RoleBadge
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.AcademicGoldSoft
import com.example.ui.theme.EmeraldSage
import com.example.ui.theme.EmeraldSageSoft
import com.example.ui.theme.OxfordContainerLight
import com.example.ui.theme.OxfordIndigo

@Composable
fun VoiceScreen(
    state: CampusUiState,
    onSubmitFeedback: (FeedbackType, String, String) -> Unit,
    onToggleSupport: (SchoolFeedbackItem) -> Unit,
    onModerate: (String, RequestStatus, String) -> Unit,
    onDelete: (SchoolFeedbackItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val user = state.currentUser ?: return
    val isHead = state.isHeadOfSchool

    var filterType by rememberSaveable { mutableStateOf("ALL") } // ALL, IDEA, COMMENT
    var showShareDialog by rememberSaveable { mutableStateOf(false) }
    var moderatingItem by remember { mutableStateOf<SchoolFeedbackItem?>(null) }

    val filtered = remember(state.boardFeedback, filterType) {
        when (filterType) {
            FeedbackType.IDEA.storageKey -> state.boardFeedback.filter { it.type == FeedbackType.IDEA }
            FeedbackType.COMMENT.storageKey -> state.boardFeedback.filter { it.type == FeedbackType.COMMENT }
            else -> state.boardFeedback
        }
    }

    val openCount = state.boardFeedback.count { it.requestStatus == RequestStatus.OPEN }
    val plannedCount = state.boardFeedback.count { it.requestStatus == RequestStatus.PLANNED }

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
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isHead) "Community Voice • Admin" else "School Voice & Ideas",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isHead) {
                            "Respond to student, pupil, and parent comments & wish-list requests"
                        } else {
                            "Share comments and things you want to do — reviewed by the Head of School"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Summary strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "${state.boardFeedback.size}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Total Shared",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "$openCount",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Open Items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldSageSoft
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "$plannedCount",
                                style = MaterialTheme.typography.headlineSmall,
                                color = EmeraldSage
                            )
                            Text(
                                text = "Planned",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSage
                            )
                        }
                    }
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterType == "ALL",
                        onClick = { filterType = "ALL" },
                        label = { Text("All (${state.boardFeedback.size})") }
                    )
                    FilterChip(
                        selected = filterType == FeedbackType.IDEA.storageKey,
                        onClick = { filterType = FeedbackType.IDEA.storageKey },
                        label = { Text("Things to Do") },
                        leadingIcon = { Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = filterType == FeedbackType.COMMENT.storageKey,
                        onClick = { filterType = FeedbackType.COMMENT.storageKey },
                        label = { Text("Comments") },
                        leadingIcon = { Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Forum,
                        title = "Nothing Shared Yet",
                        subtitle = "Post a comment or suggest an activity, club, or school improvement.",
                        actionLabel = "Share Idea or Comment",
                        onAction = { showShareDialog = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val canDelete = isHead || item.authorUid == user.ownerUid
                    val isSupported = user.ownerUid in item.supporterUids
                    FeedbackCard(
                        item = item,
                        isHead = isHead,
                        isSupported = isSupported,
                        canDelete = canDelete,
                        onUpvote = { onToggleSupport(item) },
                        onRespond = { moderatingItem = item },
                        onDelete = { onDelete(item) }
                    )
                }
            }
        }

        // EVERYONE (Student, Pupil, Parent, and Head) can share comments and things wanted to do!
        ExtendedFloatingActionButton(
            onClick = { showShareDialog = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Share Comment / Idea") },
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("share_feedback_fab")
        )
    }

    if (showShareDialog) {
        ShareFeedbackDialog(
            onDismiss = { showShareDialog = false },
            onSubmit = { type, title, message ->
                onSubmitFeedback(type, title, message)
                showShareDialog = false
            }
        )
    }

    moderatingItem?.let { target ->
        HeadModerateDialog(
            item = target,
            onDismiss = { moderatingItem = null },
            onSave = { status, reply ->
                onModerate(target.id, status, reply)
                moderatingItem = null
            }
        )
    }
}

@Composable
private fun FeedbackCard(
    item: SchoolFeedbackItem,
    isHead: Boolean,
    isSupported: Boolean,
    canDelete: Boolean,
    onUpvote: () -> Unit,
    onRespond: () -> Unit,
    onDelete: () -> Unit
) {
    val (statusBg, statusFg) = when (item.requestStatus) {
        RequestStatus.OPEN -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
        RequestStatus.REVIEWING -> AcademicGoldSoft to Color(0xFF6B4800)
        RequestStatus.PLANNED -> OxfordContainerLight to OxfordIndigo
        RequestStatus.DONE -> EmeraldSageSoft to EmeraldSage
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: Author + Role + Type + Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InitialsAvatar(fullName = item.authorName, size = 36.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        RoleBadge(role = item.role, compact = true)
                    }
                    Text(
                        text = item.type.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = statusBg
                ) {
                    Text(
                        text = item.requestStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (item.title.isNotBlank()) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = item.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Official Head of School Response
            if (item.headReply.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AcademicGoldSoft.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, AcademicGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = Color(0xFF8A5D00),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Head of School Response",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6B4800)
                            )
                        }
                        Text(
                            text = item.headReply,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF3E2B00)
                        )
                    }
                }
            }

            // Action row: Support/Upvote + Head Respond + Owner/Head Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (isSupported) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (isSupported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(onClick = onUpvote)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ThumbUp,
                            contentDescription = "Support this idea",
                            tint = if (isSupported) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isSupported) "Supported (${item.supportCount})" else "Support (${item.supportCount})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSupported) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isHead) {
                        OutlinedButton(
                            onClick = onRespond,
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Icon(Icons.Outlined.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Respond", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareFeedbackDialog(
    onDismiss: () -> Unit,
    onSubmit: (FeedbackType, String, String) -> Unit
) {
    var type by rememberSaveable { mutableStateOf(FeedbackType.IDEA) }
    var title by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share with School") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == FeedbackType.IDEA,
                        onClick = { type = FeedbackType.IDEA },
                        label = { Text("Thing to Do") },
                        leadingIcon = { Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = type == FeedbackType.COMMENT,
                        onClick = { type = FeedbackType.COMMENT },
                        label = { Text("Comment") },
                        leadingIcon = { Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(if (type == FeedbackType.IDEA) "Idea or Activity Title" else "Topic (optional)")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feedback_title_input")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = {
                        Text(
                            if (type == FeedbackType.IDEA) "Describe what you'd like to do..."
                            else "Write your comment for the Head of School..."
                        )
                    },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feedback_message_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(type, title, message) },
                enabled = message.trim().length >= 3,
                modifier = Modifier.testTag("feedback_submit_button")
            ) {
                Text("Post")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun HeadModerateDialog(
    item: SchoolFeedbackItem,
    onDismiss: () -> Unit,
    onSave: (RequestStatus, String) -> Unit
) {
    var selectedStatus by rememberSaveable { mutableStateOf(item.requestStatus) }
    var replyText by rememberSaveable { mutableStateOf(item.headReply) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Head of School Review") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = item.title.ifBlank { item.message },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Update Status",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RequestStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Official Reply") },
                    placeholder = { Text("Write a response for students & parents...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedStatus, replyText) }) {
                Text("Save Response")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
