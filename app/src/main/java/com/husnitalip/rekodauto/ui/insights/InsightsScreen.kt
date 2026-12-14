package com.husnitalip.rekodauto.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.husnitalip.rekodauto.billing.BillingManager
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.domain.ServiceCategory
import com.husnitalip.rekodauto.ui.components.AppCard
import com.husnitalip.rekodauto.ui.components.EmptyState
import com.husnitalip.rekodauto.ui.components.IconBadge
import com.husnitalip.rekodauto.ui.components.ProBadge
import com.husnitalip.rekodauto.ui.components.SectionHeader
import com.husnitalip.rekodauto.ui.components.StatTile
import com.husnitalip.rekodauto.ui.theme.Amber
import com.husnitalip.rekodauto.ui.theme.AmberDeep
import com.husnitalip.rekodauto.util.Fmt
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class MonthBar(val label: String, val value: Double)
data class Share(val category: ServiceCategory, val value: Double)
data class InsightsUi(
    val loaded: Boolean = false,
    val isPro: Boolean = false,
    val hasData: Boolean = false,
    val total: Double = 0.0,
    val costPerKm: Double? = null,
    val avgPerService: Double = 0.0,
    val avgDaysBetween: Long? = null,
    val months: List<MonthBar> = emptyList(),
    val byCategory: List<Share> = emptyList(),
    val topWorkshops: List<Pair<String, Double>> = emptyList(),
)

@HiltViewModel
class InsightsViewModel @Inject constructor(repo: GarageRepository, billing: BillingManager) : ViewModel() {
    private val vehicle = repo.currentVehicle
    val ui = combine(repo.recordsFor(vehicle), billing.isPro) { list, pro ->
        val recs = list.map { it.record }
        if (recs.isEmpty()) return@combine InsightsUi(loaded = true, isPro = pro)
        val total = recs.sumOf { it.totalCost }
        val odoSpan = (recs.maxOf { it.odometer } - recs.minOf { it.odometer }).takeIf { it > 500 }
        val dates = recs.map { it.date }.sorted()
        val now = YearMonth.now()
        val months = (11 downTo 0).map { back ->
            val ym = now.minusMonths(back.toLong())
            MonthBar(ym.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                recs.filter { YearMonth.from(LocalDate.ofEpochDay(it.date)) == ym }.sumOf { it.totalCost })
        }
        val byCat = recs.flatMap { r ->
            val cats = ServiceCategory.parse(r.categories).ifEmpty { listOf(ServiceCategory.OTHER) }
            cats.map { it to r.totalCost / cats.size }
        }.groupBy({ it.first }, { it.second }).map { Share(it.key, it.value.sum()) }.sortedByDescending { it.value }
        InsightsUi(
            loaded = true, isPro = pro, hasData = true, total = total,
            costPerKm = odoSpan?.let { total / it },
            avgPerService = total / recs.size,
            avgDaysBetween = if (dates.size > 1) (dates.last() - dates.first()) / (dates.size - 1) else null,
            months = months, byCategory = byCat.take(6),
            topWorkshops = recs.filter { it.workshopName.isNotBlank() }.groupBy { it.workshopName }
                .map { it.key to it.value.sumOf { r -> r.totalCost } }.sortedByDescending { it.second }.take(3),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUi())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(onPaywall: () -> Unit, vm: InsightsViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { TopAppBar(title = { Row(verticalAlignment = Alignment.CenterVertically) { Text("Insights"); Spacer(Modifier.width(8.dp)); ProBadge() } }) },
        contentWindowInsets = WindowInsets(0),
    ) { pad ->
        if (!ui.loaded) return@Scaffold
        if (!ui.hasData) {
            Box(Modifier.padding(pad)) {
                EmptyState(Icons.Rounded.Insights, "No data yet", "Log a few services to see where your money goes.")
            }
            return@Scaffold
        }
        Box(Modifier.fillMaxSize().padding(pad)) {
            LazyColumn(
                Modifier.fillMaxSize().then(if (ui.isPro) Modifier else Modifier.blur(14.dp)),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = ui.isPro,
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("Total spent", Fmt.rmShort(ui.total), Modifier.weight(1f), accent = MaterialTheme.colorScheme.primary)
                        StatTile("Per service", Fmt.rmShort(ui.avgPerService), Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile("Cost per km", ui.costPerKm?.let { "RM %.2f".format(it) } ?: "—", Modifier.weight(1f))
                        StatTile("Avg interval", ui.avgDaysBetween?.let { "$it days" } ?: "—", Modifier.weight(1f))
                    }
                }
                item { SectionHeader("Last 12 months") }
                item { AppCard { MonthChart(ui.months) } }
                item { SectionHeader("Where the money goes") }
                item {
                    AppCard {
                        val max = ui.byCategory.maxOfOrNull { it.value } ?: 1.0
                        ui.byCategory.forEach { s ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                                IconBadge(s.category.icon, size = 34)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Row {
                                        Text(s.category.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        Text(Fmt.rmShort(s.value), style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                        Box(Modifier.fillMaxWidth((s.value / max).toFloat()).height(6.dp).clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(Amber, AmberDeep))))
                                    }
                                }
                            }
                        }
                    }
                }
                if (ui.topWorkshops.isNotEmpty()) {
                    item { SectionHeader("Top workshops") }
                    item {
                        AppCard {
                            ui.topWorkshops.forEach { (name, v) ->
                                Row(Modifier.padding(vertical = 6.dp)) {
                                    Text(name, modifier = Modifier.weight(1f)); Text(Fmt.rm(v), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            if (!ui.isPro) {
                Column(
                    Modifier.align(Alignment.Center).padding(32.dp).clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text("Unlock cost insights", style = MaterialTheme.typography.titleLarge)
                    Text("See monthly spending, cost per km and which services cost you most.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onPaywall) { Text("Upgrade to Pro") }
                }
            }
        }
    }
}

@Composable
private fun MonthChart(data: List<MonthBar>) {
    val max = (data.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    val track = MaterialTheme.colorScheme.surfaceVariant
    Text("Peak month: ${Fmt.rmShort(max)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(12.dp))
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val slot = size.width / data.size
        val barW = slot * 0.56f
        data.forEachIndexed { i, m ->
            val x = i * slot + (slot - barW) / 2
            drawRoundRect(track, Offset(x, 0f), Size(barW, size.height), CornerRadius(barW / 2))
            val h = (m.value / max).toFloat() * size.height
            if (h > 0) drawRoundRect(
                Brush.verticalGradient(listOf(Amber, AmberDeep), startY = size.height - h, endY = size.height),
                Offset(x, size.height - h), Size(barW, h), CornerRadius(barW / 2),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth()) {
        data.forEach { Text(it.label.take(1), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
    }
}
