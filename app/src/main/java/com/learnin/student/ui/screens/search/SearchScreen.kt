package com.learnin.student.ui.screens.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.learnin.core.ui.LearnInTopBar
import com.learnin.core.ui.SearchField
import com.learnin.core.ui.SubjectCatalog
import com.learnin.student.ui.components.TeacherCard
import com.learnin.student.ui.screens.home.TeacherListViewModel

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onTeacherClick: (String) -> Unit,
    initialSubject: String? = null,
    vm: TeacherListViewModel = viewModel()
){
    val state by vm.state.collectAsState()

    LaunchedEffect(initialSubject) {
        if (initialSubject.isNullOrBlank()){
            vm.selectOnlySubject(SubjectCatalog.ALL_LABEL)
        } else{
            vm.selectOnlySubject(initialSubject)
        }
    }
    Scaffold(
        topBar = {
            LearnInTopBar(
                title = "Cari Guru",
                onBack = onBack,
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SearchField(
                    value = state.query,
                    onValueChange = vm::search,
                    placeholder = "Cari guru atau mata pelajaran",
                )
            }
            item{
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(vm.subjects) { subject ->
                        val isAll = subject.equals(SubjectCatalog.ALL_LABEL, ignoreCase = true) || subject.equals("Semua", ignoreCase = true)
                        val isSelected = if (isAll) {
                            state.selectedSubjects.isEmpty()
                        } else {
                            state.selectedSubjects.any { it.equals(subject, ignoreCase = true) }
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { vm.selectSubject(subject) },
                            label = { Text(subject) },
                        )
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Guru yang cocok untukmu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (state.loading && state.teachers.isEmpty()) {
                item { CircularProgressIndicator(Modifier.padding(24.dp)) }
            } else if (state.teachers.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Guru tidak ditemukan",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(state.teachers, key = { it.id }) { teacher ->
                    TeacherCard(teacher, onClick = { onTeacherClick(teacher.id) })
                }
            }
        }
    }
}