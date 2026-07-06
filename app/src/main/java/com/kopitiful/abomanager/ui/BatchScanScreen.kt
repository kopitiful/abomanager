package com.kopitiful.abomanager.ui

import android.Manifest
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kopitiful.abomanager.data.SubscriptionEntity
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

data class BatchItem(
    val localId: Int,
    var name: String,
    var price: String,
    var dateInput: String,
    var billingCycle: String = "MONTHLY"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchScanScreen(
    onSaveAll: (List<SubscriptionEntity>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)

    var items by remember { mutableStateOf(listOf<BatchItem>()) }
    var isScanning by remember { mutableStateOf(false) }
    var scanStatus by remember { mutableStateOf("") }
    var nextLocalId by remember { mutableStateOf(0) }
    val cameraUri = remember { mutableStateOf<Uri?>(null) }

    fun scanUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        isScanning = true
        scanStatus = "Scanne ${uris.size} Bild(er)…"
        scope.launch {
            val newItems = uris.mapNotNull { uri ->
                val bitmap = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: return@mapNotNull null
                val result = extractFromBitmap(bitmap)
                val id = nextLocalId++
                BatchItem(
                    localId = id,
                    name = result.name ?: "",
                    price = result.price?.let { String.format(Locale.US, "%.2f", it) } ?: "",
                    dateInput = result.date ?: sdf.format(Date(nextMonthBatch()))
                )
            }
            items = items + newItems
            scanStatus = "${newItems.size} Abo(s) erkannt. Bitte prüfen und speichern."
            isScanning = false
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        scanUris(uris)
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) cameraUri.value?.let { scanUris(listOf(it)) }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = createBatchCameraUri(context)
            cameraUri.value = uri
            cameraLauncher.launch(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Batch-Scan") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Zurück") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // Scan buttons
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Image, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mehrere Fotos")
                }
                OutlinedButton(
                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kamera")
                }
            }

            if (isScanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (scanStatus.isNotEmpty()) {
                Text(scanStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            if (items.isEmpty() && !isScanning) {
                Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                    Text("Wähle Rechnungen oder Screenshots aus\num mehrere Abos auf einmal zu erfassen.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Editable result list
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(items, key = { _, item -> item.localId }) { index, item ->
                    BatchItemCard(
                        item = item,
                        index = index + 1,
                        onUpdate = { updated ->
                            items = items.toMutableList().also { it[index] = updated }
                        },
                        onDelete = {
                            items = items.toMutableList().also { it.removeAt(index) }
                        }
                    )
                }
            }

            // Save button
            if (items.isNotEmpty()) {
                val validCount = items.count { it.name.isNotBlank() && it.price.replace(",", ".").toDoubleOrNull() != null }
                Button(
                    onClick = {
                        val entities = items.mapNotNull { item ->
                            val p = item.price.replace(",", ".").toDoubleOrNull() ?: return@mapNotNull null
                            val date = try { sdf.parse(item.dateInput)!!.time } catch (_: Exception) { nextMonthBatch() }
                            SubscriptionEntity(
                                name = item.name.ifBlank { "Unbekannt" },
                                price = p,
                                billingCycle = item.billingCycle,
                                nextBillingDate = date
                            )
                        }
                        onSaveAll(entities)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = validCount > 0
                ) {
                    Text("$validCount Abo(s) speichern")
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun BatchItemCard(
    item: BatchItem,
    index: Int,
    onUpdate: (BatchItem) -> Unit,
    onDelete: () -> Unit
) {
    val cycles = listOf("MONTHLY" to "Monatlich", "YEARLY" to "Jährlich", "WEEKLY" to "Wöchentlich")

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Abo #$index", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp))
                }
            }

            OutlinedTextField(
                value = item.name,
                onValueChange = { onUpdate(item.copy(name = it)) },
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = item.price,
                    onValueChange = { onUpdate(item.copy(price = it)) },
                    label = { Text("Preis (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = item.dateInput,
                    onValueChange = { onUpdate(item.copy(dateInput = it)) },
                    label = { Text("Datum") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                cycles.forEach { (value, label) ->
                    FilterChip(
                        selected = item.billingCycle == value,
                        onClick = { onUpdate(item.copy(billingCycle = value)) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }
    }
}

private fun createBatchCameraUri(context: Context): Uri {
    val file = File(context.cacheDir, "images/batch_${System.currentTimeMillis()}.jpg")
        .also { it.parentFile?.mkdirs() }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun nextMonthBatch(): Long {
    val cal = Calendar.getInstance()
    cal.add(Calendar.MONTH, 1)
    return cal.timeInMillis
}
