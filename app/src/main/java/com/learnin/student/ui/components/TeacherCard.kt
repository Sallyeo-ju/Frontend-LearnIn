package com.learnin.student.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.learnin.core.ui.Avatar
import com.learnin.core.ui.rupiah
import com.learnin.student.data.model.Teacher

@Composable
fun TeacherCard(teacher: Teacher, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Avatar()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(teacher.name, fontWeight = FontWeight.Bold)
                Text(
                    "${teacher.subjects.joinToString()} · ${teacher.levels.joinToString()}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "★ ${teacher.rating} (${teacher.reviewCount} ulasan)",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "${teacher.pricePerHour.rupiah()} / jam",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

