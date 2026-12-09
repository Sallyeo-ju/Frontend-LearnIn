package com.learnin.teacher.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.learnin.core.ui.LearnInTopBar
import java.util.UUID

data class CourseOutlineItem(
    val id: String,
    val subject: String,
    val topic: String,
    val level: String,
    val summary: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherCourseOutlineScreen(
    onBack: () -> Unit,
    initialOutlines: List<CourseOutlineItem> = emptyList(),
) {
    var outlines by remember { mutableStateOf(initialOutlines) }
    var showSheet by remember { mutableStateOf(false) }

    Scaffold (
        topBar = {
            LearnInTopBar(title = "Course Outline", onBack = onBack)
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showSheet = true }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Tambah Course Outline",
                )
            }
        },
    ) { padding ->
        if (outlines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Belum ada course outline. Tekan + untuk menambahkan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(outlines, key = { it.id }) { outline ->
                    CourseOutlineCard(outline = outline)
                }
            }
        }

        if (showSheet) {
            ModalBottomSheet(onDismissRequest = { showSheet = false }) {
                CourseOutlineFormSheet(
                    onDismiss = { showSheet = false },
                    onSave = { newOutline ->
                        outlines = listOf(newOutline) + outlines
                        showSheet = false
                    },
                )
            }
        }
    }
}

@Composable
private fun CourseOutlineCard(outline: CourseOutlineItem) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = outline.subject,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${outline.level} · ${outline.topic}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            if (outline.summary.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = outline.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CourseOutlineFormSheet(
    onDismiss: () -> Unit,
    onSave: (CourseOutlineItem) -> Unit,
) {
    var subject by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Buat Course Outline",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
            value = subject,
            onValueChange = { subject = it },
            label = { Text("Mata Pelajaran") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text("Topik/Materi") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = level,
            onValueChange = { level = it },
            label = { Text("Tingkat") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        OutlinedTextField(
            value = summary,
            onValueChange = { summary = it },
            label = { Text("Ringkasan Pertemuan") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) { Text("Batal") }
            Spacer(Modifier.width(8.dp))
            Button(
                enabled = subject.isNotBlank() && topic.isNotBlank(),
                onClick = {
                    onSave(
                        CourseOutlineItem(
                            id = UUID.randomUUID().toString(),
                            subject = subject.trim(),
                            topic = topic.trim(),
                            level = level.trim().ifBlank { "Umum" },
                            summary = summary.trim(),
                        )
                    )
                },
            ) {
                Text("Simpan")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}