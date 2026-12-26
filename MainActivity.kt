package com.cliplibre.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.cliplibre.app.domain.UpdateRelease
import com.cliplibre.app.domain.UrlValidator
import com.cliplibre.app.service.DownloadQueueBus
import com.cliplibre.app.service.DownloadService
import com.cliplibre.app.ui.components.UpdateDialog
import com.cliplibre.app.ui.screens.HomeScreen
import com.cliplibre.app.ui.screens.QueueScreen
import com.cliplibre.app.ui.screens.SettingsScreen
import com.cliplibre.app.ui.theme.AccentAmber
import com.cliplibre.app.ui.theme.BorderGlass
import com.cliplibre.app.ui.theme.ClipLibreTheme
import com.cliplibre.app.ui.theme.ObsidianBlack
import com.cliplibre.app.ui.theme.SurfaceGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppTab(val label: String) {
    HOME("Inicio"),
    QUEUE("Cola"),
    SETTINGS("Ajustes")
}

class MainActivity : ComponentActivity() {

    private val sharedUrlState = mutableStateOf("")

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as ClipLibreApp
        DownloadQueueBus.setCompleted(app.history.loadAll())
        handleIncomingIntent(intent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            ClipLibreTheme {
                var activeTab by remember { mutableStateOf(AppTab.HOME) }
                var urlInput by remember { sharedUrlState }
                var selectedQuality by remember { mutableStateOf(app.settings.defaultQuality) }
                var availableUpdate by remember { mutableStateOf<UpdateRelease?>(null) }
                var showUpdateDialog by remember { mutableStateOf(false) }
                var engineMessage by remember { mutableStateOf<String?>(null) }
                var isUpdatingEngine by remember { mutableStateOf(false) }

                val tasks by DownloadQueueBus.tasks.collectAsState()
                val completed by DownloadQueueBus.completed.collectAsState()

                // Solo muestra el aviso si GitHub Releases devuelve una versión REAL más nueva
                LaunchedEffect(Unit) {
                    app.updateChecker.checkForUpdate().onSuccess { release ->
                        if (release != null) {
                            availableUpdate = release
                            if (app.settings.shouldShowUpdate(release.versionName, release.isMandatory)) {
                                showUpdateDialog = true
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack)
                        .safeDrawingPadding()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ClipLibre",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            if (availableUpdate != null) {
                                IconButton(
                                    onClick = { showUpdateDialog = true },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceGlass)
                                        .border(1.dp, AccentAmber.copy(alpha = 0.5f), CircleShape)
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowUpward,
                                        contentDescription = "Actualización disponible",
                                        tint = AccentAmber
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (activeTab) {
                                AppTab.HOME -> HomeScreen(
                                    urlInput = urlInput,
                                    onUrlChange = { urlInput = it },
                                    selectedQuality = selectedQuality,
                                    onQualityChange = { selectedQuality = it },
                                    completedItems = completed,
                                    onStartDownload = { url, quality ->
                                        DownloadService.enqueue(this@MainActivity, url, quality)
                                        activeTab = AppTab.QUEUE
                                    }
                                )
                                AppTab.QUEUE -> QueueScreen(
                                    tasks = tasks,
                                    onCancel = { DownloadService.cancel(this@MainActivity, it) },
                                    onRetry = { url, q -> DownloadService.enqueue(this@MainActivity, url, q) }
                                )
                                AppTab.SETTINGS -> SettingsScreen(
                                    defaultQuality = selectedQuality,
                                    onQualityChange = {
                                        selectedQuality = it
                                        app.settings.defaultQuality = it
                                    },
                                    engineMessage = engineMessage,
                                    isUpdatingEngine = isUpdatingEngine,
                                    onUpdateEngine = {
                                        isUpdatingEngine = true
                                        engineMessage = "Actualizando motor..."
                                        lifecycleScope.launch {
                                            val result = withContext(Dispatchers.IO) { app.engine.updateEngine() }
                                            engineMessage = result.getOrElse { it.message ?: "Error al actualizar el motor." }
                                            isUpdatingEngine = false
                                        }
                                    },
                                    onCheckAppUpdate = {
                                        engineMessage = "Buscando actualizaciones..."
                                        lifecycleScope.launch {
                                            app.updateChecker.checkForUpdate().onSuccess { release ->
                                                if (release != null) {
                                                    availableUpdate = release
                                                    showUpdateDialog = true
                                                    engineMessage = null
                                                } else {
                                                    engineMessage = "Tienes la última versión disponible."
                                                }
                                            }.onFailure {
                                                engineMessage = "No se pudo consultar actualizaciones ahora."
                                            }
                                        }
                                    },
                                    onClearHistory = {
                                        app.history.clear()
                                        DownloadQueueBus.setCompleted(emptyList())
                                        engineMessage = "Historial limpio."
                                    }
                                )
                            }
                        }
                    }

                    // Barra inferior flotante estilo cápsula
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(SurfaceGlass)
                            .border(1.dp, BorderGlass, RoundedCornerShape(50))
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            val icon = when (tab) {
                                AppTab.HOME -> Icons.Rounded.Home
                                AppTab.QUEUE -> Icons.Rounded.CloudDownload
                                AppTab.SETTINGS -> Icons.Rounded.Settings
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                                    .clickable { activeTab = tab }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) Color.White else Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tab.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }

                    val release = availableUpdate
                    if (showUpdateDialog && release != null) {
                        UpdateDialog(
                            release = release,
                            onDownloadNow = {
                                val target = release.downloadUrl.ifBlank { release.releasePageUrl }
                                if (target.startsWith("https://")) {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                                }
                                if (!release.isMandatory) showUpdateDialog = false
                            },
                            onRemindLater = {
                                app.settings.remindLater(release.versionName)
                                showUpdateDialog = false
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
            sharedUrlState.value = UrlValidator.extractFirstUrl(sharedText) ?: sharedText
        }
    }
}
