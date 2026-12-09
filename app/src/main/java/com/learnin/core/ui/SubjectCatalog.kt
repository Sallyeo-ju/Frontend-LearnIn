package com.learnin.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

data class SubjectItem(
    val label: String,
    val icon: ImageVector,
)

object SubjectCatalog {
    const val ALL_LABEL = "Semua"

    val subjects: List<SubjectItem> = listOf(
        SubjectItem("Matematika", Icons.Outlined.Add),
        SubjectItem("IPA", Icons.Outlined.Search),
        SubjectItem("IPS", Icons.Outlined.Home),
        SubjectItem("B. Inggris", Icons.Outlined.MenuBook),
        SubjectItem("B. Indonesia", Icons.Outlined.AccountBalance),
        SubjectItem("Fisika", Icons.Outlined.Bolt),
        SubjectItem("Sejarah", Icons.Outlined.DateRange),
        SubjectItem("Informatika", Icons.Outlined.Settings),
    )

    val chipLabels: List<String> = listOf(ALL_LABEL) + subjects.map { it.label }

    val gridItems: List<SubjectItem> = subjects.take(8)
}