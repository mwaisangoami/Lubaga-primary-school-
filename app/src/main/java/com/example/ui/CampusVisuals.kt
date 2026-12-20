package com.example.ui

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.GradeAverage
import com.example.ui.theme.GradeExcellent
import com.example.ui.theme.GradeGood
import com.example.ui.theme.GradeNeedsFocus
import com.example.ui.theme.SubjectAmber
import com.example.ui.theme.SubjectBlue
import com.example.ui.theme.SubjectOlive
import com.example.ui.theme.SubjectPlum
import com.example.ui.theme.SubjectSlate
import com.example.ui.theme.SubjectTeal
import com.example.ui.theme.SubjectTerracotta

object CampusVisuals {
    fun subjectColor(accentKey: String): Color = when (accentKey.lowercase()) {
        "blue" -> SubjectBlue
        "teal" -> SubjectTeal
        "amber" -> SubjectAmber
        "terracotta" -> SubjectTerracotta
        "plum" -> SubjectPlum
        "olive" -> SubjectOlive
        else -> SubjectSlate
    }

    fun gradeColor(score: Int): Color = when {
        score >= 82 -> GradeExcellent
        score >= 68 -> GradeGood
        score >= 52 -> GradeAverage
        else -> GradeNeedsFocus
    }

    fun gradeBandLabel(score: Int): String = when {
        score >= 90 -> "Distinction (A+)"
        score >= 82 -> "Excellence (A)"
        score >= 75 -> "Merit (B+)"
        score >= 68 -> "Good (B)"
        score >= 60 -> "Satisfactory (C+)"
        score >= 52 -> "Pass (C)"
        else -> "Needs Focus"
    }

    @DrawableRes
    fun newsDrawable(imageKey: String): Int? = when (imageKey.lowercase()) {
        "science" -> R.drawable.img_news_science
        "sports" -> R.drawable.img_news_sports
        "library" -> R.drawable.img_news_library
        "campus" -> R.drawable.img_school_hero
        else -> null
    }

    fun dayShortLabel(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        else -> "Mon"
    }

    fun dayFullLabel(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        else -> "Monday"
    }

    fun initials(fullName: String): String {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "CH"
            parts.size == 1 -> parts.first().take(2).uppercase()
            else -> (parts.first().first().toString() + parts.last().first().toString()).uppercase()
        }
    }

    fun sharePlainText(context: Context, subject: String, body: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(sendIntent, subject))
    }

    val accentOptions = listOf(
        "blue" to "Blue",
        "teal" to "Teal",
        "terracotta" to "Terracotta",
        "plum" to "Plum",
        "olive" to "Olive",
        "amber" to "Amber"
    )
}
