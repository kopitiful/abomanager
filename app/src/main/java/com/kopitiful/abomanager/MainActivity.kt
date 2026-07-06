package com.kopitiful.abomanager

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kopitiful.abomanager.data.SubscriptionEntity
import com.kopitiful.abomanager.notifications.createNotificationChannel
import com.kopitiful.abomanager.ui.AddEditScreen
import com.kopitiful.abomanager.ui.BatchScanScreen
import com.kopitiful.abomanager.ui.SubscriptionDashboard
import com.kopitiful.abomanager.ui.theme.AboManagerTheme
import com.kopitiful.abomanager.viewmodel.SubscriptionViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createNotificationChannel(this)
        requestBatteryOptimizationExemption()

        setContent { AboManagerTheme { AboManagerApp() } }
    }

    // Bittet Android, diese App vom Akkusparer auszunehmen → Alarme überleben Doze-Mode zuverlässig
    private fun requestBatteryOptimizationExemption() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val pm = getSystemService(PowerManager::class.java)
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            })
        }
    }
}

@Composable
fun AboManagerApp(vm: SubscriptionViewModel = viewModel()) {
    val subscriptions by vm.subscriptions.collectAsState()
    var screen by remember { mutableStateOf<Screen>(Screen.Dashboard) }

    when (val s = screen) {
        is Screen.Dashboard -> SubscriptionDashboard(
            subscriptions = subscriptions,
            onAddClick = { screen = Screen.Add },
            onBatchClick = { screen = Screen.Batch },
            onEditClick = { screen = Screen.Edit(it) },
            onDeleteClick = { vm.delete(it) },
            onPauseToggle = { vm.togglePause(it) }
        )
        is Screen.Add -> AddEditScreen(
            onSave = { vm.add(it); screen = Screen.Dashboard },
            onBack = { screen = Screen.Dashboard }
        )
        is Screen.Edit -> AddEditScreen(
            existing = s.sub,
            onSave = { vm.update(it); screen = Screen.Dashboard },
            onBack = { screen = Screen.Dashboard }
        )
        is Screen.Batch -> BatchScanScreen(
            onSaveAll = { vm.addAll(it); screen = Screen.Dashboard },
            onBack = { screen = Screen.Dashboard }
        )
    }
}

sealed class Screen {
    object Dashboard : Screen()
    object Add : Screen()
    object Batch : Screen()
    data class Edit(val sub: SubscriptionEntity) : Screen()
}
