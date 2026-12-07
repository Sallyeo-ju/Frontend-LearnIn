package com.learnin.core.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.learnin.core.location.LocationHelper
import com.learnin.core.model.BookingDraft
import com.learnin.core.model.EducationOptions
import com.learnin.core.model.TeacherUnavailability
import com.learnin.core.model.bookingLabel
import com.learnin.core.model.slotRangesLabel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

/**
 * State of the "Buat Booking" sheet. One date, one or more 1-hour [slots] on it (a "Buat Booking" can cover several
 * sessions on the same day), and the [location] where the two meet.
 */
data class BookingForm(
    val subject: String = "",
    val topic: String = "",
    val level: String = "",
    val date: LocalDate? = null,
    val slots: Set<String> = emptySet(),
    val location: String = "",
) {
    val dateLabel: String get() = date?.bookingLabel().orEmpty()
    val timeLabel: String get() = slotRangesLabel(slots)
    val durationHours: Int get() = slots.size
    val schedule: String get() = if (date == null || slots.isEmpty()) "" else "$dateLabel, $timeLabel"
    val isValid: Boolean
        get() = subject.isNotBlank() && topic.isNotBlank() && level.isNotBlank() &&
            date != null && slots.isNotEmpty() && location.isNotBlank()

    /** What goes to the repository; null until the form is complete. */
    fun toDraft(): BookingDraft? =
        if (!isValid) null
        else BookingDraft(subject, topic.trim(), level, date!!, slots.sorted(), location.trim())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingSheet(
    subjectOptions: List<String>,
    form: BookingForm,
    unavailability: TeacherUnavailability,
    onChange: ((BookingForm) -> BookingForm) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    var showSchedule by remember { mutableStateOf(false) }

    // ---- Lokasi: asks for permission when first tapped, auto-fills, but always stays editable ----
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var detecting by remember { mutableStateOf(false) }
    var askedOnce by remember { mutableStateOf(false) }
    var locationHint by remember { mutableStateOf<String?>(null) }

    fun detect() {
        scope.launch {
            detecting = true
            val address = LocationHelper.currentAddress(context)
            detecting = false
            if (address != null) {
                locationHint = null
                onChange { it.copy(location = address) }
            } else {
                locationHint = "Lokasi tidak terdeteksi. Isi lokasi secara manual."
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) detect()
        else locationHint = "Izin lokasi ditolak. Isi lokasi secara manual."
    }

    fun requestOrDetect() {
        if (LocationHelper.hasPermission(context)) detect() else permissionLauncher.launch(LocationHelper.permissions)
    }

    val hint = locationHint

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Buat Booking", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally))

            OutlinedBox {
                SectionLabel("Request")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormRow("Pelajaran") {
                        DropdownField(form.subject, "Pilih pelajaran", subjectOptions) { v -> onChange { it.copy(subject = v) } }
                    }
                    FormRow("Topik") {
                        OutlinedTextField(
                            value = form.topic, onValueChange = { v -> onChange { it.copy(topic = v) } },
                            placeholder = { Text("Masukkan topik") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    FormRow("Jenjang") {
                        DropdownField(form.level, "Pilih jenjang", EducationOptions.bookingLevels) { v -> onChange { it.copy(level = v) } }
                    }
                    FormRow("Jadwal") {
                        Box {
                            OutlinedTextField(
                                value = form.schedule, onValueChange = {}, readOnly = true, singleLine = true,
                                placeholder = { Text("Pilih tanggal & waktu") },
                                trailingIcon = { Icon(Icons.Outlined.CalendarMonth, null) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Box(Modifier.matchParentSize().clickable { showSchedule = true })
                        }
                    }
                    FormRow("Lokasi") {
                        OutlinedTextField(
                            value = form.location,
                            onValueChange = { v -> locationHint = null; onChange { it.copy(location = v) } },
                            placeholder = { Text("Pilih lokasi") },
                            singleLine = true,
                            trailingIcon = {
                                if (detecting) {
                                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    IconButton(onClick = { askedOnce = true; requestOrDetect() }) {
                                        Icon(Icons.Outlined.LocationOn, "Gunakan lokasi saya")
                                    }
                                }
                            },
                            supportingText = if (hint != null) { { Text(hint) } } else null,
                            modifier = Modifier.fillMaxWidth().onFocusChanged { state ->
                                // The first tap on the field is what triggers the system permission prompt.
                                if (state.isFocused && !askedOnce && form.location.isBlank()) {
                                    askedOnce = true
                                    requestOrDetect()
                                }
                            },
                        )
                    }
                }
            }
            PrimaryButton("Kirim", onClick = onSubmit, enabled = form.isValid)
        }
    }

    if (showSchedule) {
        ScheduleDialog(
            initialDate = form.date,
            initialSlots = form.slots,
            unavailability = unavailability,
            onDismiss = { showSchedule = false },
            onSave = { date, slots -> onChange { it.copy(date = date, slots = slots) }; showSchedule = false },
        )
    }
}

@Composable
private fun FormRow(label: String, field: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        // Aligned with the 56dp text field, not with a possible supporting text under it.
        Text(label, modifier = Modifier.width(80.dp).height(56.dp).wrapContentHeight(Alignment.CenterVertically),
            style = MaterialTheme.typography.bodyMedium)
        Box(Modifier.weight(1f)) { field() }
    }
}

@Composable
private fun DropdownField(value: String, placeholder: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedTextField(
            value = value, onValueChange = {}, readOnly = true, singleLine = true,
            placeholder = { Text(placeholder) },
            trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, null) },
            modifier = Modifier.fillMaxWidth(),
        )
        // Transparent click-catcher over the read-only field
        Box(Modifier.matchParentSize().clickable { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(text = { Text(opt) }, onClick = { onSelect(opt); expanded = false })
            }
        }
    }
}

private fun Long.toUtcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** Slots on [date] that can't be picked: the teacher's blocked periods, plus times that have already passed today. */
private fun disabledSlots(date: LocalDate, unavailability: TeacherUnavailability): Set<String> {
    val now = LocalDateTime.now()
    val past = EducationOptions.timeSlots.filter { LocalDateTime.of(date, LocalTime.parse(it)).isBefore(now) }
    return unavailability.on(date) + past
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleDialog(
    initialDate: LocalDate?,
    initialSlots: Set<String>,
    unavailability: TeacherUnavailability,
    onDismiss: () -> Unit,
    onSave: (LocalDate, Set<String>) -> Unit,
) {
    val allSlots = EducationOptions.timeSlots
    val dateState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        selectableDates = object : SelectableDates {
            // Days in the past and days where the teacher has nothing left are greyed out and can't be picked.
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val date = utcTimeMillis.toUtcDate()
                return !date.isBefore(LocalDate.now()) && !disabledSlots(date, unavailability).containsAll(allSlots)
            }
        },
    )
    val date = dateState.selectedDateMillis?.toUtcDate()
    val disabled = if (date == null) allSlots.toSet() else disabledSlots(date, unavailability)

    // Slots belong to one date: picking another date starts the slot choice over.
    var slots by remember { mutableStateOf(initialSlots) }
    LaunchedEffect(date) {
        slots = if (date == initialDate) initialSlots - disabled else emptySet()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Pilih Tanggal & Waktu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                DatePicker(state = dateState, showModeToggle = false, title = null, headline = null)

                Text("Pilih Jam", fontWeight = FontWeight.Bold)
                Text(
                    if (date == null) "Pilih tanggal dulu."
                    else "Bisa pilih lebih dari satu jam di hari yang sama. Jam abu-abu tidak tersedia.",
                    style = MaterialTheme.typography.bodySmall,
                )
                allSlots.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { slot ->
                            SlotChip(
                                label = slot,
                                selected = slot in slots,
                                enabled = slot !in disabled,
                                onClick = { slots = if (slot in slots) slots - slot else slots + slot },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        // Keep the last row's chips the same width as the others.
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                if (slots.isNotEmpty()) {
                    Text("${slots.size} sesi dipilih (${slots.size} jam): ${slotRangesLabel(slots)}", style = MaterialTheme.typography.bodySmall)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Batal") }
                    Button(
                        onClick = { if (date != null) onSave(date, slots) },
                        enabled = date != null && slots.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) { Text("Simpan") }
                }
            }
        }
    }
}

/** One hour slot: outlined when free, filled when picked, greyed out and not clickable when the teacher can't take it. */
@Composable
private fun SlotChip(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = when {
            !enabled -> colors.surfaceVariant
            selected -> colors.primary
            else -> colors.surface
        },
        contentColor = when {
            !enabled -> colors.onSurface.copy(alpha = 0.38f)
            selected -> colors.onPrimary
            else -> colors.onSurface
        },
        border = if (enabled && !selected) BorderStroke(1.dp, colors.outline) else null,
    ) {
        Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
