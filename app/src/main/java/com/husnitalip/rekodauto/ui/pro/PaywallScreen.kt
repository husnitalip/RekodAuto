package com.husnitalip.rekodauto.ui.pro

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.husnitalip.rekodauto.BuildConfig
import com.husnitalip.rekodauto.billing.BillingManager
import com.husnitalip.rekodauto.ui.LocalMonetization
import com.husnitalip.rekodauto.ui.components.IconBadge
import com.husnitalip.rekodauto.ui.theme.LocalExtras
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

private data class Perk(val icon: ImageVector, val title: String, val body: String)

private val perks = listOf(
    Perk(Icons.Rounded.Block, "No ads", "A clean, distraction-free logbook."),
    Perk(Icons.Rounded.DirectionsCar, "Unlimited vehicles", "Track every car and motorcycle in the family."),
    Perk(Icons.Rounded.PictureAsPdf, "Service history PDF", "A professional report that helps you sell at a better price."),
    Perk(Icons.Rounded.PhotoCamera, "Receipt photos", "Keep proof of every service with the record."),
    Perk(Icons.Rounded.Insights, "Cost insights", "Monthly spend, cost per km and top expenses."),
    Perk(Icons.Rounded.CloudUpload, "Backup, restore & CSV", "Move to a new phone without losing history."),
)

@Composable
fun PaywallScreen(onClose: () -> Unit) {
    val billing = LocalMonetization.current.billing
    val products by billing.products.collectAsStateWithLifecycle()
    val isPro by billing.isPro.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf(BillingManager.SUB_YEARLY) }
    val activity = androidx.activity.compose.LocalActivity.current
    LaunchedEffect(Unit) { billing.refresh() }
    LaunchedEffect(isPro) { if (isPro) onClose() }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close") }
            }
            Box(Modifier.size(84.dp).clip(CircleShape).background(LocalExtras.current.gold), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.WorkspacePremium, null, tint = Color(0xFF1F1400), modifier = Modifier.size(46.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("RekodAuto Pro", style = MaterialTheme.typography.headlineMedium)
            Text("Everything your car's logbook should be.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))

            perks.forEach { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(p.icon, size = 40)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(p.title, style = MaterialTheme.typography.titleMedium)
                        Text(p.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))

            if (products.isEmpty()) {
                Text(
                    "Plans load from Google Play once the app is uploaded to a testing track and the products are active in Play Console.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    products.forEach { p ->
                        val isSel = p.id == selected
                        Surface(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { selected = p.id },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(p.title, style = MaterialTheme.typography.titleMedium)
                                        if (p.id == BillingManager.SUB_YEARLY) {
                                            Spacer(Modifier.width(8.dp))
                                            Text("BEST VALUE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 8.dp, vertical = 2.dp))
                                        }
                                    }
                                    Text(when (p.id) {
                                        BillingManager.SUB_MONTHLY -> "Billed monthly, cancel anytime"
                                        BillingManager.SUB_YEARLY -> "Billed yearly, cancel anytime"
                                        else -> "Pay once, yours forever"
                                    }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(p.price, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { products.firstOrNull { it.id == selected }?.let { p -> activity?.let { billing.launch(it, p) } } },
                enabled = products.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) { Text("Continue") }
            TextButton(onClick = { billing.refresh() }) { Text("Restore purchases") }
            if (BuildConfig.DEBUG) DebugUnlock()
            Text(
                "Subscriptions renew automatically until cancelled in Google Play. Prices are in your local currency.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    }
}

@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
interface PaywallEntryPoint { fun settings(): com.husnitalip.rekodauto.data.repo.SettingsRepository }

@Composable
private fun DebugUnlock() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    TextButton(onClick = {
        val s = EntryPointAccessors.fromApplication(context.applicationContext, PaywallEntryPoint::class.java).settings()
        scope.launch { s.setDebugPro(true) }
    }) { Text("Simulate Pro (debug build only)") }
}
