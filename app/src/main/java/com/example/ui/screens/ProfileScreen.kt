package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LearnerRecord
import com.example.data.UserRole
import com.example.ui.CampusUiState
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LocalModeNoticeBanner
import com.example.ui.components.RoleBadge
import com.example.ui.theme.AcademicGoldSoft
import com.example.ui.theme.ThemeMode

@Composable
fun ProfileScreen(
    state: CampusUiState,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onAddLearner: (String, String, UserRole, String, Int, String, String, String) -> Unit,
    onUpdateLearner: (String, String, Int, String, String, String) -> Unit,
    onDeleteLearner: (String, String) -> Unit,
    onAssignHeadEmail: (String, String) -> Unit,
    onRemoveHeadEmail: (String) -> Unit,
    onClearAllData: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val user = state.currentUser ?: return
    val isHead = state.isHeadOfSchool

    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var showAddLearner by rememberSaveable { mutableStateOf(false) }
    var editingLearner by remember { mutableStateOf<LearnerRecord?>(null) }
    var headEmailInput by rememberSaveable { mutableStateOf("") }
    var headLabelInput by rememberSaveable { mutableStateOf("Head of School") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = stringResource(R.string.profile_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    InitialsAvatar(
                        fullName = user.fullName,
                        size = 64.dp,
                        containerColor = if (isHead) AcademicGoldSoft else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (isHead) Color(0xFF6B4800) else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(user.fullName, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                        RoleBadge(role = user.userRole)
                        Text(
                            text = "${user.schoolId}  •  ${user.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = user.className,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = if (isHead) Icons.Rounded.AdminPanelSettings else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (isHead) Color(0xFF8A5D00) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isHead) "Head of School Authority" else "Access Permissions",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isHead) {
                                "Full control over Lubaga Primary School (Nnyelele, Bujonde, Kyela, Mbeya) learners, timetables, exam results, school news, and community responses."
                            } else {
                                "Timetables, results, and official news are read-only and controlled by the Head of School. You can share comments and things you want to do in the Voice tab and on news articles."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Designer / Head of School: Assign or Change Head of School Google Email
            if (isHead || state.isDesigner) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Assign / Change Head of School",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Not the Head of School? Enter the real Head's Google email below. When they sign in with Google, they automatically receive full Head of School control.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.headEmails.isEmpty()) {
                            Text(
                                text = "No external Head of School assigned yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            state.headEmails.forEach { head ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(head.email, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = head.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onRemoveHeadEmail(head.email) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove ${head.email}",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = headEmailInput,
                            onValueChange = { headEmailInput = it },
                            label = { Text("Head of School Google Email") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assign_head_email_input")
                        )
                        OutlinedTextField(
                            value = headLabelInput,
                            onValueChange = { headLabelInput = it },
                            label = { Text("Title (e.g. Head of School)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (headEmailInput.isNotBlank()) {
                                    onAssignHeadEmail(headEmailInput, headLabelInput)
                                    headEmailInput = ""
                                }
                            },
                            enabled = headEmailInput.contains("@") && headEmailInput.contains("."),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("assign_head_button")
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Set as Head of School")
                        }
                    }
                }
            }

            // Head of School: Manage Learners
            if (isHead) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Students & Pupils (${state.selectableLearners.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(onClick = { showAddLearner = true }) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                        if (state.selectableLearners.isEmpty()) {
                            Text(
                                text = "No learners registered yet. Add your first Student or Pupil to assign timetables and results.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            state.selectableLearners.forEach { learner ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(learner.fullName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${learner.schoolId} • ${learner.className} • ${learner.attendancePercent}% att",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingLearner = learner }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit ${learner.fullName}", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteLearner(learner.schoolId, learner.fullName) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove ${learner.fullName}", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Parent: Linked Children synced automatically via Google email
            if (user.userRole == UserRole.PARENT) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.linked_children),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (state.selectableLearners.isEmpty()) {
                            Text(
                                text = "No children linked yet. Ask the Head of School to add your Google email (${user.email}) to your child's Lubaga Primary School record.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            state.selectableLearners.forEach { child ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(child.fullName, style = MaterialTheme.typography.titleSmall)
                                        Text("${child.userRole.displayLabel} • ${child.schoolId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    RoleBadge(role = child.userRole, compact = true)
                                }
                            }
                        }
                    }
                }
            }

            // Appearance Settings
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.appearance_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.SYSTEM to "System",
                            ThemeMode.LIGHT to "Light",
                            ThemeMode.DARK to "Dark"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = state.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            LocalModeNoticeBanner(text = stringResource(R.string.local_mode_detail))

            if (isHead) {
                OutlinedButton(
                    onClick = { confirmClear = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.reset_sample_data))
                }
            }

            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.sign_out))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAddLearner) {
        AddLearnerDialog(
            onDismiss = { showAddLearner = false },
            onSave = { name, id, role, className, att, rank, learnerEmail, parentEmails ->
                onAddLearner(name, id, role, className, att, rank, learnerEmail, parentEmails)
                showAddLearner = false
            }
        )
    }

    editingLearner?.let { target ->
        var classText by rememberSaveable(target.schoolId) { mutableStateOf(target.className) }
        var attText by rememberSaveable(target.schoolId) { mutableStateOf(target.attendancePercent.toString()) }
        var rankText by rememberSaveable(target.schoolId) { mutableStateOf(target.classRank) }
        var learnerEmailText by rememberSaveable(target.schoolId) { mutableStateOf(target.learnerEmail) }
        var parentEmailsText by rememberSaveable(target.schoolId) { mutableStateOf(target.parentEmails.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { editingLearner = null },
            title = { Text("Update ${target.fullName}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = classText,
                        onValueChange = { classText = it },
                        label = { Text("Class / Grade") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = attText,
                        onValueChange = { attText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Attendance %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rankText,
                        onValueChange = { rankText = it },
                        label = { Text("Class Rank") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = learnerEmailText,
                        onValueChange = { learnerEmailText = it },
                        label = { Text("Student/Pupil Google Email") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = parentEmailsText,
                        onValueChange = { parentEmailsText = it },
                        label = { Text("Parent Google Email(s)") },
                        supportingText = { Text("Comma-separated emails grant live read-only access") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateLearner(
                            target.schoolId,
                            classText,
                            attText.toIntOrNull()?.coerceIn(0, 100) ?: target.attendancePercent,
                            rankText,
                            learnerEmailText,
                            parentEmailsText
                        )
                        editingLearner = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingLearner = null }) { Text("Cancel") }
            }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear All School Data?") },
            text = { Text("This deletes every account, timetable, result, notice, and comment so Lubaga Primary School returns to a completely empty first-time setup.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearAllData()
                    }
                ) { Text("Clear All") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}
