package com.husnitalip.rekodauto.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.husnitalip.rekodauto.BuildConfig
import com.husnitalip.rekodauto.billing.BillingManager
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.data.repo.SettingsRepository
import com.husnitalip.rekodauto.export.Exporters
import com.husnitalip.rekodauto.ui.LocalMonetization
import com.husnitalip.rekodauto.ui.components.IconBadge
import com.husnitalip.rekodauto.ui.components.ProBadge
import com.husnitalip.rekodauto.ui.components.SectionHeader
import com.husnitalip.rekodauto.ui.theme.LocalExtras
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

const val PRIVACY_URL = "https://husnitalip.github.io/rekodauto/privacy-policy.html"

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: GarageRepository,
    private val settings: SettingsRepository,
    private val billing: BillingManager,
) : ViewModel() {
    val isPro = billing.isPro
    val notifications = settings.notificationsEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val debugPro = settings.debugPro.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 2)

    fun setNotifications(v: Boolean) = viewModelScope.launch { settings.setNotifications(v) }
    fun setDebugPro(v: Boolean) = viewModelScope.launch { settings.setDebugPro(v) }
    fun restorePurchases() { billing.refresh(); messages.tryEmit("Checking Google Play for purchases…") }

    fun export(pdf: Boolean) = viewModelScope.launch {
        val v = repo.currentVehicle.first() ?: run { messages.emit("Add a vehicle first"); return@launch }
        val records = repo.recordsForVehicle(v.id)
        if (records.isEmpty()) { messages.emit("No services to export yet"); return@launch }
        val file = withContext(Dispatchers.IO) {
            if (pdf) Exporters.pdf(context, v, records) else Exporters.csv(context, v, records)
        }
        Exporters.share(context, file, if (pdf) "application/pdf" else "text/csv")
    }

    fun backup(uri: Uri) = viewModelScope.launch {
        runCatching {
            val json = Exporters.backupJson(repo.snapshot())
            withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)!!.use { it.write(json.toByteArray()) } }
        }.onSuccess { messages.emit("Backup saved") }.onFailure { messages.emit("Backup failed: ${it.message}") }
    }

    fun restore(uri: Uri) = viewModelScope.launch {
        runCatching {
            val json = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)!!.bufferedReader().readText() }
            repo.restore(Exporters.parseBackup(json))
        }.onSuccess { messages.emit("Backup restored") }.onFailure { messages.emit("Restore failed: ${it.message}") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onPaywall: () -> Unit, onManageVehicles: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val isPro by vm.isPro.collectAsStateWithLifecycle()
    val notif by vm.notifications.collectAsStateWithLifecycle()
    val debugPro by vm.debugPro.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ads = LocalMonetization.current.ads
    val activity = androidx.activity.compose.LocalActivity.current
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(vm::backup) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::restore) }
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> vm.setNotifications(granted) }

    fun pro(action: () -> Unit) = if (isPro) action() else onPaywall()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Settings") }) },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = WindowInsets(0),
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
            item {
                Box(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(LocalExtras.current.hero)
                        .clickable(enabled = !isPro, onClick = onPaywall).padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WorkspacePremium, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (isPro) "You're on RekodAuto Pro" else "Upgrade to RekodAuto Pro",
                                style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(if (isPro) "Thanks for supporting the app!" else "No ads · unlimited cars · PDF reports · insights",
                                style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                        }
                        if (!isPro) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color.White)
                    }
                }
            }
            item { SectionHeader("Garage") }
            item { SettingRow(Icons.Rounded.Garage, "Manage vehicles", "Add, edit or switch cars", onClick = onManageVehicles) }
            item {
                SettingRow(Icons.Rounded.Notifications, "Service reminders", "Notify me when a service is due", trailing = {
                    Switch(checked = notif, onCheckedChange = { on ->
                        if (on && Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.setNotifications(on)
                    })
                })
            }
            item { SectionHeader("Reports & data") }
            item { SettingRow(Icons.Rounded.PictureAsPdf, "Service history PDF", "Great for resale — share with buyers", pro = !isPro) { pro { vm.export(true) } } }
            item { SettingRow(Icons.Rounded.TableChart, "Export to CSV", "Open in Excel or Google Sheets", pro = !isPro) { pro { vm.export(false) } } }
            item { SettingRow(Icons.Rounded.Backup, "Back up data", "Save a backup file to Drive or your phone", pro = !isPro) { pro { backupLauncher.launch("RekodAuto-backup.json") } } }
            item { SettingRow(Icons.Rounded.Restore, "Restore backup", "Replaces current data with a backup", pro = !isPro) { pro { restoreLauncher.launch(arrayOf("application/json", "*/*")) } } }
            item { SectionHeader("About") }
            if (!isPro) item { SettingRow(Icons.Rounded.WorkspacePremium, "Restore purchases", "Already bought Pro on this Google account?") { vm.restorePurchases() } }
            item {
                SettingRow(Icons.Rounded.Star, "Rate RekodAuto", "Help other drivers find the app") {
                    open(context, "https://play.google.com/store/apps/details?id=${context.packageName}")
                }
            }
            item { SettingRow(Icons.Rounded.Policy, "Privacy policy", null) { open(context, PRIVACY_URL) } }
            if (ads.privacyOptionsRequired) item {
                SettingRow(Icons.Rounded.PrivacyTip, "Ad privacy choices", "Manage ad consent") { activity?.let(ads::showPrivacyOptions) }
            }
            if (BuildConfig.DEBUG) item {
                SettingRow(Icons.Rounded.BugReport, "Simulate Pro (debug only)", "Test Pro features without buying", trailing = {
                    Switch(checked = debugPro, onCheckedChange = vm::setDebugPro)
                })
            }
            item {
                Text("RekodAuto ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 24.dp))
            }
        }
    }
}

private fun open(context: Context, url: String) =
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }

@Composable
private fun SettingRow(
    icon: ImageVector, title: String, subtitle: String?, pro: Boolean = false,
    trailing: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconBadge(icon, size = 40)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (pro) { Spacer(Modifier.width(8.dp)); ProBadge() }
            }
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        trailing?.invoke()
    }
}
