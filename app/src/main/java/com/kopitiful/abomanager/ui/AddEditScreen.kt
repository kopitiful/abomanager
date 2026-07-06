package com.kopitiful.abomanager.ui

import android.Manifest
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kopitiful.abomanager.data.SubscriptionEntity
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    existing: SubscriptionEntity? = null,
    onSave: (SubscriptionEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var price by remember { mutableStateOf(existing?.price?.toString() ?: "") }
    var billingCycle by remember { mutableStateOf(existing?.billingCycle ?: "MONTHLY") }
    var nextBillingDate by remember { mutableStateOf(existing?.nextBillingDate ?: nextMonthMs()) }
    var isTrial by remember { mutableStateOf(existing?.isTrial ?: false) }
    val trialSdf = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
    var trialEndInput by remember { mutableStateOf(existing?.trialEndDate?.let { trialSdf.format(Date(it)) } ?: "") }
    var trialEndDate by remember { mutableStateOf(existing?.trialEndDate) }
    var trialDateError by remember { mutableStateOf(false) }
    var sharedWith by remember { mutableStateOf(existing?.sharedWithCount?.toString() ?: "1") }
    var category by remember { mutableStateOf(existing?.category ?: "Allgemein") }
    var isScanning by remember { mutableStateOf(false) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }

    var dateInput by remember { mutableStateOf(sdf.format(Date(nextBillingDate))) }
    var dateError by remember { mutableStateOf(false) }

    val cycles = listOf(
        "MONTHLY"   to "Monatlich",
        "QUARTERLY" to "Quartalsweise",
        "BIANNUAL"  to "Halbjährlich",
        "YEARLY"    to "Jährlich",
        "BIENNIAL"  to "Alle 2 Jahre",
        "WEEKLY"    to "Wöchentlich"
    )
    val categories = listOf("Allgemein", "Streaming", "Musik", "Software", "Fitness", "Nachrichten", "Cloud", "Sonstiges")

    val cameraImageUri = remember { mutableStateOf<Uri?>(null) }

    fun applyOcr(uri: Uri) {
        isScanning = true; scanMessage = null
        scope.launch {
            val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            if (bitmap == null) { scanMessage = "Bild konnte nicht geladen werden."; isScanning = false; return@launch }
            val result = extractFromBitmap(bitmap)
            val found = mutableListOf<String>()
            result.name?.let { if (name.isBlank()) { name = it; found.add("Name: $it") } }
            result.price?.let { price = String.format(Locale.US, "%.2f", it); found.add("Preis: %.2f €".format(it)) }
            result.date?.let {
                dateInput = it
                try { nextBillingDate = sdf.parse(it)!!.time; dateError = false } catch (_: Exception) { dateError = true }
                found.add("Datum: $it")
            }
            scanMessage = if (found.isEmpty()) "Nichts erkannt – bitte manuell eingeben." else "Erkannt: ${found.joinToString(", ")}"
            isScanning = false
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { it?.let { applyOcr(it) } }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) cameraImageUri.value?.let { applyOcr(it) } }
    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { val uri = createCameraUri(context); cameraImageUri.value = uri; cameraLauncher.launch(uri) }
    }

    // Preis-Historie aus JSON
    val historyEntries = remember(existing?.priceHistoryJson) {
        try {
            val arr = JSONArray(existing?.priceHistoryJson ?: "[]")
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                Pair(obj.getLong("ts"), obj.getDouble("price"))
            }.sortedByDescending { it.first }
        } catch (_: Exception) { emptyList() }
    }

    if (showHistory && historyEntries.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("Preisverlauf") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    historyEntries.forEach { (ts, p) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(sdf.format(Date(ts)), fontSize = 13.sp, color = Color.Gray)
                            Text(String.format(Locale.GERMANY, "%.2f €", p), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Aktuell", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(String.format(Locale.GERMANY, "%.2f €", existing?.price ?: 0.0), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Schließen") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing != null) "Abo bearbeiten" else "Neues Abo") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Zurück") } },
                actions = {
                    if (historyEntries.isNotEmpty()) {
                        IconButton(onClick = { showHistory = true }) {
                            Icon(Icons.Default.History, "Preisverlauf", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Scan-Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { cameraPermLauncher.launch(Manifest.permission.CAMERA) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Foto scannen")
                }
                OutlinedButton(onClick = { galleryLauncher.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Image, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Galerie")
                }
            }
            if (isScanning) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            scanMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
            HorizontalDivider()

            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (z.B. Netflix)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            // Preis + Historie-Hinweis
            Column {
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Preis (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    trailingIcon = {
                        if (historyEntries.isNotEmpty()) {
                            IconButton(onClick = { showHistory = true }) {
                                Icon(Icons.Default.History, "Preisverlauf", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                )
                if (historyEntries.isNotEmpty()) {
                    Text(
                        "Letzter Preis: %.2f € — Verlauf ansehen".format(historyEntries.first().second),
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }

            Text("Abrechnungszyklus", style = MaterialTheme.typography.labelMedium)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cycles.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { (value, label) ->
                            FilterChip(selected = billingCycle == value, onClick = { billingCycle = value }, label = { Text(label, fontSize = 12.sp) })
                        }
                    }
                }
            }

            OutlinedTextField(
                value = dateInput,
                onValueChange = {
                    dateInput = it
                    try { nextBillingDate = sdf.parse(it)!!.time; dateError = false } catch (_: Exception) { dateError = true }
                },
                label = { Text("Nächste Abbuchung (TT.MM.JJJJ)") },
                isError = dateError,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text("Kategorie", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                categories.chunked(4).forEach { col ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        col.forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat, style = MaterialTheme.typography.bodySmall) })
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Testphase / Trial")
                Switch(checked = isTrial, onCheckedChange = {
                    isTrial = it
                    if (!it) { trialEndInput = ""; trialEndDate = null; trialDateError = false }
                })
            }
            if (isTrial) {
                OutlinedTextField(
                    value = trialEndInput,
                    onValueChange = {
                        trialEndInput = it
                        try { trialEndDate = trialSdf.parse(it)!!.time; trialDateError = false }
                        catch (_: Exception) { trialDateError = it.length >= 10 }
                    },
                    label = { Text("Ende der Testphase (TT.MM.JJJJ)") },
                    isError = trialDateError,
                    supportingText = { Text("Erinnerung: 3 Tage + 24h vorher") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = sharedWith,
                onValueChange = { sharedWith = it },
                label = { Text("Geteilt mit (Personen gesamt, inkl. dir)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(8.dp))

            val parsedPrice = price.replace(",", ".").toDoubleOrNull() ?: 0.0
            val parsedShared = sharedWith.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val canSave = name.isNotBlank() && parsedPrice > 0 && !dateError

            Button(
                onClick = {
                    onSave(SubscriptionEntity(
                        id = existing?.id ?: 0,
                        name = name.trim(),
                        price = parsedPrice,
                        billingCycle = billingCycle,
                        nextBillingDate = nextBillingDate,
                        isTrial = isTrial,
                        trialEndDate = if (isTrial) trialEndDate else null,
                        category = category,
                        sharedWithCount = parsedShared,
                        priceHistoryJson = existing?.priceHistoryJson ?: "[]",
                        isPaused = existing?.isPaused ?: false
                    ))
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (existing != null) "Speichern" else "Abo hinzufügen")
            }
        }
    }
}

private fun createCameraUri(context: Context): Uri {
    val file = File(context.cacheDir, "images/ocr_${System.currentTimeMillis()}.jpg").also { it.parentFile?.mkdirs() }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun nextMonthMs(): Long {
    val cal = Calendar.getInstance(); cal.add(Calendar.MONTH, 1); return cal.timeInMillis
}
