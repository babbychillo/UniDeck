package com.unideck.app.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.unideck.app.data.local.ComponentType
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.ImportedTimetableSlot
import com.unideck.app.domain.TimetableImportParser

/**
 * Fully offline timetable import & review dialog supporting:
 * (a) CSV template import via SAF document picker
 * (b) Photo / screenshot import via bundled on-device ML Kit Text Recognition (zero network)
 * Never saves any slot until the user explicitly taps Confirm & Import.
 */
@Composable
fun TimetableImportReviewDialog(
    onDismiss: () -> Unit,
    onConfirmImport: (List<ImportedTimetableSlot>) -> Unit,
    use24Hour: Boolean = false
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val slots = remember { mutableStateListOf<ImportedTimetableSlot>() }
    var nextId by remember { mutableLongStateOf(1000L) }
    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var editingTimeForSlot by remember { mutableStateOf<Pair<Long, Boolean>?>(null) } // (slotId, isStart)

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessing = true
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
        }.onSuccess { text ->
            val parsed = TimetableImportParser.parseCsv(text)
            slots.clear()
            slots.addAll(parsed)
            statusMessage = if (parsed.isEmpty()) {
                "No valid slots found. Expected format: ${TimetableImportParser.CSV_TEMPLATE_HEADER}"
            } else {
                "Parsed ${parsed.size} slot(s) from CSV. Review & edit before saving."
            }
        }.onFailure {
            statusMessage = "Could not read CSV file."
        }
        isProcessing = false
    }

    val ocrImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessing = true
        statusMessage = "Running on-device OCR (offline)…"
        runCatching {
            val image = InputImage.fromFilePath(context, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val parsed = TimetableImportParser.parseOcrText(visionText.text)
                    slots.clear()
                    slots.addAll(parsed)
                    statusMessage = if (parsed.isEmpty()) {
                        "No timetable slots detected in image. You can add or edit slots below."
                    } else {
                        "Detected ${parsed.size} slot(s) via offline OCR. Review & edit before saving."
                    }
                    isProcessing = false
                    recognizer.close()
                }
                .addOnFailureListener {
                    statusMessage = "Offline OCR could not read this image."
                    isProcessing = false
                    recognizer.close()
                }
        }.onFailure {
            statusMessage = "Could not open selected image."
            isProcessing = false
        }
    }

    editingTimeForSlot?.let { (slotId, isStart) ->
        val slot = slots.firstOrNull { it.id == slotId }
        if (slot != null) {
            UniDeckTimePickerDialog(
                title = if (isStart) "Start time" else "End time",
                initialMinutes = if (isStart) slot.startTime else slot.endTime,
                is24Hour = use24Hour,
                onDismiss = { editingTimeForSlot = null },
                onConfirm = { mins ->
                    val idx = slots.indexOfFirst { it.id == slotId }
                    if (idx >= 0) {
                        val current = slots[idx]
                        slots[idx] = if (isStart) current.copy(startTime = mins) else current.copy(endTime = mins)
                    }
                    editingTimeForSlot = null
                }
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Import Timetable (Offline)",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { csvLauncher.launch(arrayOf("text/*", "application/csv", "*/*")) },
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV File", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { ocrImageLauncher.launch("image/*") },
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Photo OCR", maxLines = 1)
                    }
                }

                Text(
                    text = "Template: ${TimetableImportParser.CSV_TEMPLATE_HEADER}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )

                if (isProcessing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = statusMessage ?: "Processing offline…",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                } else if (statusMessage != null) {
                    Text(
                        text = statusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.primary
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(slots, key = { it.id }) { slot ->
                        val idx = slots.indexOfFirst { it.id == slot.id }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${TimetableImportParser.dayShortLabel(slot.dayOfWeek)} • ${
                                            AcademicCalculator.formatMinutes(slot.startTime, use24Hour)
                                        }–${AcademicCalculator.formatMinutes(slot.endTime, use24Hour)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = cs.primary
                                    )
                                    IconButton(
                                        onClick = { slots.removeAll { it.id == slot.id } },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove slot",
                                            tint = cs.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    items((1..6).toList()) { d ->
                                        FilterChip(
                                            selected = slot.dayOfWeek == d,
                                            onClick = {
                                                if (idx >= 0) slots[idx] = slot.copy(dayOfWeek = d)
                                            },
                                            label = { Text(TimetableImportParser.dayShortLabel(d), maxLines = 1) }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { editingTimeForSlot = slot.id to true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(AcademicCalculator.formatMinutes(slot.startTime, use24Hour), maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { editingTimeForSlot = slot.id to false },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(AcademicCalculator.formatMinutes(slot.endTime, use24Hour), maxLines = 1)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = slot.courseCode,
                                        onValueChange = { raw ->
                                            if (idx >= 0) slots[idx] = slot.copy(courseCode = raw.uppercase().take(16))
                                        },
                                        label = { Text("Course") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = slot.roomNumber,
                                        onValueChange = { raw ->
                                            if (idx >= 0) slots[idx] = slot.copy(roomNumber = raw.take(24))
                                        },
                                        label = { Text("Room") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ComponentType.all.forEach { comp ->
                                        FilterChip(
                                            selected = slot.componentType == comp,
                                            onClick = {
                                                if (idx >= 0) slots[idx] = slot.copy(componentType = comp)
                                            },
                                            label = { Text(comp.take(3), maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                TextButton(
                    onClick = {
                        slots.add(
                            ImportedTimetableSlot(
                                id = nextId++,
                                dayOfWeek = 1,
                                startTime = 9 * 60,
                                endTime = 10 * 60,
                                courseCode = "",
                                roomNumber = "",
                                componentType = ComponentType.LECTURE
                            )
                        )
                    }
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add slot manually")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val valid = slots.filter { it.courseCode.isNotBlank() && it.endTime > it.startTime }
                    onConfirmImport(valid)
                    onDismiss()
                },
                enabled = !isProcessing && slots.any { it.courseCode.isNotBlank() && it.endTime > it.startTime }
            ) {
                Text("Confirm & Import (${slots.count { it.courseCode.isNotBlank() && it.endTime > it.startTime }})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
