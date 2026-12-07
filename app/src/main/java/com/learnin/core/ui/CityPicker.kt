package com.learnin.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.learnin.core.model.EducationOptions

/**
 * Read-only field that opens a searchable list of cities (Jakarta, Bandung, ...). Used for the required "Kota"
 * step in both account setups and in Edit Profil. The chosen city is saved as plain text in the profile's location.
 */
@Composable
fun CityPickerField(
    value: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Kota",
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value, onValueChange = {}, readOnly = true, singleLine = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, null) },
            modifier = Modifier.fillMaxWidth(),
        )
        // Transparent click-catcher over the read-only field
        Box(Modifier.matchParentSize().clickable { open = true })
    }
    if (open) CityPickerSheet(selected = value, onSelect = { onSelect(it); open = false }, onDismiss = { open = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CityPickerSheet(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val cities = remember(query) {
        val q = query.trim()
        if (q.isEmpty()) EducationOptions.cities else EducationOptions.cities.filter { it.contains(q, ignoreCase = true) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.85f).imePadding().padding(horizontal = 24.dp)) {
            Text(
                "Pilih Kota", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(12.dp))
            SearchField(query, { query = it }, "Cari kota")
            Spacer(Modifier.height(8.dp))
            if (cities.isEmpty()) {
                Text("Kota tidak ditemukan.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 16.dp))
            }
            LazyColumn(Modifier.weight(1f)) {
                items(cities, key = { it }) { city ->
                    ListItem(
                        headlineContent = { Text(city) },
                        trailingContent = { if (city == selected) Icon(Icons.Filled.Check, "Dipilih") },
                        modifier = Modifier.clickable { onSelect(city) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
