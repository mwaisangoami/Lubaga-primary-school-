package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExamResult
import com.example.data.UserRole
import com.example.ui.CampusUiState
import com.example.ui.CampusVisuals
import com.example.ui.components.DatabaseAuthorityBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ParentChildSwitcher
import java.util.Locale

@Composable
fun ResultsScreen(
    state: CampusUiState,
    onSelectTerm: (String) -> Unit,
    onSelectChild: (String) -> Unit,
    onAddResult: (
        term: String,
        subject: String,
        subjectCode: String,
        courseworkScore: Int,
        examScore: Int,
        teacher: String,
        remark: String,
        accentKey: String
    ) -> Unit,
    onDeleteResult: (ExamResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val user = state.currentUser ?: return
    val learner = state.activeLearner
    val isHead = state.isHeadOfSchool
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

    val termOptions = listOf("Term 3", "Term 2", "Term 1", "All")
    val filteredResults = remember(state.results, state.selectedTerm) {
        if (state.selectedTerm == "All") state.results
        else state.results.filter { it.term == state.selectedTerm }
    }
    val averageScore = remember(filteredResults) {
        if (filteredResults.isEmpty()) 0 else filteredResults.map { it.score }.average().toInt()
    }
    val averageGpa = remember(filteredResults) {
        if (filteredResults.isEmpty()) 0.0 else filteredResults.map { it.gradePoint }.average()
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
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = if (isHead) 96.dp else 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Exam Results",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = learner?.let { "${it.fullName} • ${it.className}" } ?: "No learner selected",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (filteredResults.isNotEmpty() && learner != null) {
                        IconButton(
                            onClick = {
                                val report = buildString {
                                    appendLine("Lubaga Primary School — Nnyelele, Bujonde, Kyela, Mbeya")
                                    appendLine("Report Card: ${learner.fullName}")
                                    appendLine("${learner.className} | ${state.selectedTerm}")
                                    appendLine("Average: $averageScore% (${String.format(Locale.getDefault(), "%.2f", averageGpa)} GPA)")
                                    appendLine("Attendance: ${learner.attendancePercent}% | Rank: ${learner.classRank}")
                                    appendLine()
                                    filteredResults.forEach { r ->
                                        appendLine("• ${r.subject} (${r.subjectCode}): ${r.score}% [${r.letterGrade}] — CW ${r.courseworkScore}/30, Exam ${r.examScore}/70")
                                    }
                                }
                                CampusVisuals.sharePlainText(
                                    context,
                                    "Report Card: ${learner.fullName} (${state.selectedTerm})",
                                    report
                                )
                            },
                            modifier = Modifier.testTag("share_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share report card",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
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
                        headerLabel = if (isHead) "Publishing Results For" else "Child Report Card"
                    )
                }
            }

            // Term Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    termOptions.forEach { term ->
                        FilterChip(
                            selected = state.selectedTerm == term,
                            onClick = { onSelectTerm(term) },
                            label = { Text(if (term == "All") "All Terms" else term) },
                            modifier = Modifier.testTag("term_chip_${term.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            if (filteredResults.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Assessment,
                        title = "No Results for ${state.selectedTerm}",
                        subtitle = if (isHead) {
                            "Publish coursework and exam scores for this learner."
                        } else {
                            "Official grades appear here once published by the Head of School."
                        },
                        actionLabel = if (isHead) "Publish Result" else null,
                        onAction = if (isHead) ({ showAddDialog = true }) else null
                    )
                }
            } else {
                // Hero Radial Summary Card
                item {
                    PerformanceSummaryCard(
                        termLabel = state.selectedTerm,
                        averageScore = averageScore,
                        gpa = averageGpa,
                        rank = learner?.classRank ?: "—",
                        attendance = learner?.attendancePercent ?: 96,
                        subjectCount = filteredResults.size
                    )
                }

                // Canvas Bar Chart
                item {
                    SubjectBarChartCard(results = filteredResults.take(8))
                }

                // Detailed Subject Rows
                item {
                    Text(
                        text = "Subject Breakdown",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(filteredResults, key = { it.id }) { result ->
                    SubjectResultCard(
                        result = result,
                        canDelete = isHead,
                        onDelete = { onDeleteResult(result) }
                    )
                }
            }
        }

        if (isHead && learner != null) {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Publish Result") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_result_fab")
            )
        }
    }

    if (showAddDialog) {
        AddResultDialog(
            initialTerm = if (state.selectedTerm == "All") "Term 3" else state.selectedTerm,
            learnerName = learner?.fullName.orEmpty(),
            onDismiss = { showAddDialog = false },
            onSave = { term, subject, code, cw, ex, teacher, remark, accent ->
                onAddResult(term, subject, code, cw, ex, teacher, remark, accent)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun PerformanceSummaryCard(
    termLabel: String,
    averageScore: Int,
    gpa: Double,
    rank: String,
    attendance: Int,
    subjectCount: Int
) {
    val sweepTarget = (averageScore / 100f).coerceIn(0f, 1f) * 360f
    val animatedSweep by animateFloatAsState(
        targetValue = sweepTarget,
        animationSpec = tween(durationMillis = 700),
        label = "gpa_ring_sweep"
    )
    val ringColor = CampusVisuals.gradeColor(averageScore)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier.size(106.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 11.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$averageScore%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (termLabel == "All") "Overall" else termLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ringColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = CampusVisuals.gradeBandLabel(averageScore),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ringColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "GPA ${String.format(Locale.getDefault(), "%.2f", gpa)} / 4.0",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$subjectCount subjects • Rank $rank\nAttendance $attendance%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SubjectBarChartCard(results: List<ExamResult>) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Subject Comparison",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                val h = size.height
                val w = size.width
                // Subtle gridlines at 50% and 100%
                drawLine(gridColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(0f, h), Offset(w, h), strokeWidth = 1.dp.toPx())

                val count = results.size.coerceAtLeast(1)
                val slotWidth = w / count
                val barWidth = (slotWidth * 0.56f).coerceAtMost(38.dp.toPx())

                results.forEachIndexed { index, item ->
                    val ratio = (item.score / 100f).coerceIn(0.05f, 1f)
                    val barH = (h - 6.dp.toPx()) * ratio
                    val x = index * slotWidth + (slotWidth - barWidth) / 2f
                    val y = h - barH
                    drawRoundRect(
                        color = CampusVisuals.subjectColor(item.accentKey),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                results.forEach { item ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${item.score}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = item.subjectCode.substringBefore("-"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectResultCard(
    result: ExamResult,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val gradeColor = CampusVisuals.gradeColor(result.score)
    val subjectColor = CampusVisuals.subjectColor(result.accentKey)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = gradeColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = result.letterGrade,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = gradeColor
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.subject,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${result.subjectCode} • ${result.term} • ${result.teacher}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (result.score / 100f).coerceIn(0f, 1f) },
                        color = subjectColor,
                        trackColor = subjectColor.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${result.score}%",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse details" else "Expand details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Coursework", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${result.courseworkScore} / 30", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Final Exam", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${result.examScore} / 70", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Teacher Remark",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = result.remark,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (canDelete) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onDelete) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Remove Entry")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddResultDialog(
    initialTerm: String,
    learnerName: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Int, String, String, String) -> Unit
) {
    var term by rememberSaveable { mutableStateOf(initialTerm) }
    var subject by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var cwText by rememberSaveable { mutableStateOf("24") }
    var exText by rememberSaveable { mutableStateOf("56") }
    var teacher by rememberSaveable { mutableStateOf("") }
    var remark by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Result • $learnerName") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Term 1", "Term 2", "Term 3").forEach { t ->
                        FilterChip(
                            selected = term == t,
                            onClick = { term = t },
                            label = { Text(t) }
                        )
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Code (e.g. MTH-10)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cwText,
                        onValueChange = { cwText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Coursework /30") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = exText,
                        onValueChange = { exText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Exam /70") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    label = { Text("Teacher Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = remark,
                    onValueChange = { remark = it },
                    label = { Text("Teacher Remark") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cw = cwText.toIntOrNull()?.coerceIn(0, 30) ?: 0
                    val ex = exText.toIntOrNull()?.coerceIn(0, 70) ?: 0
                    onSave(term, subject, code, cw, ex, teacher, remark, "teal")
                },
                enabled = subject.isNotBlank()
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
