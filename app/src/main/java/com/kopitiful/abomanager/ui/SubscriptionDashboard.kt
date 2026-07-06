package com.kopitiful.abomanager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kopitiful.abomanager.data.SubscriptionEntity
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionDashboard(
    subscriptions: List<SubscriptionEntity>,
    onAddClick: () -> Unit,
    onBatchClick: () -> Unit,
    onEditClick: (SubscriptionEntity) -> Unit,
    onDeleteClick: (SubscriptionEntity) -> Unit,
    onPauseToggle: (SubscriptionEntity) -> Unit = {}
) {
    val active = subscriptions.filter { !it.isPaused }
    val paused = subscriptions.filter { it.isPaused }
    val totalMonthly = active.sumOf { it.monthlyEquivalent }
    val savedMonthly = paused.sumOf { it.monthlyEquivalent }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AboWächter", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallFloatingActionButton(onClick = onBatchClick, containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Batch-Scan")
                }
                FloatingActionButton(onClick = onAddClick, containerColor = MaterialTheme.colorScheme.primary) {
                    Icon(Icons.Default.Add, contentDescription = "Abo hinzufügen", tint = Color.White)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Kosten-Übersicht
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Monatliche Kosten", fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        String.format(Locale.GERMANY, "%.2f €", totalMonthly),
                        fontSize = 32.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        String.format(Locale.GERMANY, "%.2f € pro Jahr", totalMonthly * 12),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )

                    // Was-wäre-wenn-Anzeige
                    if (savedMonthly > 0) {
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Gespart durch ${paused.size} pausierte Abo(s): ", fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                            Text(
                                String.format(Locale.GERMANY, "%.2f €/Monat", savedMonthly),
                                fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            if (subscriptions.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Noch keine Abos. Tippe auf +", color = Color.Gray)
                }
            } else {
                Text("Aktive Abos (${active.size})", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 120.dp)
                ) {
                    items(subscriptions, key = { it.id }) { sub ->
                        SubscriptionCard(
                            subscription = sub,
                            onClick = { onEditClick(sub) },
                            onDelete = { onDeleteClick(sub) },
                            onPauseToggle = { onPauseToggle(sub) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubscriptionCard(
    subscription: SubscriptionEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onPauseToggle: () -> Unit
) {
    val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
    val dateString = sdf.format(Date(subscription.nextBillingDate))
    val days = subscription.daysUntilNextBilling
    val isUrgent = days <= 3 && !subscription.isPaused
    val isSoonish = days in 4..7 && !subscription.isPaused

    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Abo löschen?") },
            text = { Text("\"${subscription.name}\" wirklich entfernen?") },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDelete() }) {
                    Text("Löschen", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Abbrechen") }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                subscription.isPaused -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                subscription.isTrial -> Color(0xFFFFF8E1)
                isUrgent -> Color(0xFFFFEBEE)
                else -> MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Logo
            ServiceLogo(
                name = subscription.name,
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        subscription.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (subscription.isPaused) Color.Gray else MaterialTheme.colorScheme.onSurface
                    )
                    if (subscription.isTrial) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFE65100), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) { Text("TESTPHASE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                    }
                    if (subscription.isPaused) {
                        Box(
                            modifier = Modifier
                                .background(Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) { Text("PAUSIERT", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                Spacer(Modifier.height(4.dp))
                if (!subscription.isPaused) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isUrgent) {
                            Icon(Icons.Default.Warning, null, tint = Color.Red, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                        }
                        Text(
                            text = when {
                                days < 0  -> "Überfällig!"
                                days == 0L -> "Heute!"
                                days == 1L -> "Morgen"
                                else      -> "am $dateString (in $days Tagen)"
                            },
                            fontSize = 12.sp,
                            color = when {
                                isUrgent  -> Color.Red
                                isSoonish -> Color(0xFFE65100)
                                else      -> Color.Gray
                            },
                            fontWeight = if (isUrgent) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                if (subscription.sharedWithCount > 1) {
                    Text("Geteilt ÷${subscription.sharedWithCount}", fontSize = 11.sp, color = Color(0xFF2E7D32))
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    String.format(Locale.GERMANY, "%.2f %s", subscription.effectivePrice, subscription.currency),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (subscription.isPaused) Color.Gray else MaterialTheme.colorScheme.primary,
                    textDecoration = if (subscription.isPaused) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    when (subscription.billingCycle) {
                        "MONTHLY"   -> "/ Monat"
                        "YEARLY"    -> "/ Jahr"
                        "WEEKLY"    -> "/ Woche"
                        "QUARTERLY" -> "/ Quartal"
                        "BIANNUAL"  -> "/ Halbjahr"
                        "BIENNIAL"  -> "/ 2 Jahre"
                        else -> ""
                    },
                    fontSize = 11.sp, color = Color.Gray
                )
                Spacer(Modifier.height(4.dp))
                Row {
                    IconButton(onClick = onPauseToggle, modifier = Modifier.size(28.dp)) {
                        Icon(
                            if (subscription.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            null,
                            tint = if (subscription.isPaused) Color(0xFF2E7D32) else Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, null, tint = Color.Gray, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
