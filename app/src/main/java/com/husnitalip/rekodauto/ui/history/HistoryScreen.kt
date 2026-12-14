package com.husnitalip.rekodauto.ui.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.husnitalip.rekodauto.data.db.RecordWithItems
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.domain.ServiceCategory
import com.husnitalip.rekodauto.ui.components.EmptyState
import com.husnitalip.rekodauto.ui.components.RecordRow
import com.husnitalip.rekodauto.util.Fmt
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class YearGroup(val year: Int, val total: Double, val records: List<RecordWithItems>)
data class HistoryUi(
    val loaded: Boolean = false,
    val hasVehicle: Boolean = true,
    val query: String = "",
    val filter: ServiceCategory? = null,
    val available: List<ServiceCategory> = emptyList(),
    val groups: List<YearGroup> = emptyList(),
    val isEmpty: Boolean = false,
)

@HiltViewModel
class HistoryViewModel @Inject constructor(repo: GarageRepository) : ViewModel() {
    val query = MutableStateFlow("")
    val filter = MutableStateFlow<ServiceCategory?>(null)
    private val vehicle = repo.currentVehicle

    val ui = combine(vehicle, repo.recordsFor(vehicle), query, filter) { v, all, q, f ->
        val filtered = all.filter { r ->
            (f == null || f in ServiceCategory.parse(r.record.categories)) &&
                (q.isBlank() || listOf(r.record.title, r.record.workshopName, r.record.notes, r.record.workshopAddress)
                    .plus(r.items.map { it.name }).any { it.contains(q, ignoreCase = true) })
        }
        HistoryUi(
            loaded = true, hasVehicle = v != null, query = q, filter = f,
            available = all.flatMap { ServiceCategory.parse(it.record.categories) }.distinct().sortedBy { it.ordinal },
            groups = filtered.groupBy { LocalDate.ofEpochDay(it.record.date).year }
                .map { (y, list) -> YearGroup(y, list.sumOf { it.record.totalCost }, list) }
                .sortedByDescending { it.year },
            isEmpty = all.isEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUi())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(onOpenRecord: (Long) -> Unit, onAddRecord: () -> Unit, vm: HistoryViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { TopAppBar(title = { Text("Service history") }) },
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            if (ui.hasVehicle) FloatingActionButton(onClick = onAddRecord, containerColor = MaterialTheme.colorScheme.primary, shape = CircleShape) {
                Icon(Icons.Rounded.Add, "Add service")
            }
        },
    ) { pad ->
        if (!ui.loaded) return@Scaffold
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
        ) {
            if (ui.isEmpty) {
                item {
                    EmptyState(Icons.AutoMirrored.Rounded.ReceiptLong, "No history yet",
                        "Every service you log appears here, grouped by year with totals.")
                }
                return@LazyColumn
            }
            item {
                OutlinedTextField(
                    value = ui.query, onValueChange = { vm.query.value = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    placeholder = { Text("Search service, workshop, part…") },
                    singleLine = true, shape = CircleShape, modifier = Modifier.fillMaxWidth(),
                )
            }
            if (ui.available.size > 1) item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(selected = ui.filter == null, onClick = { vm.filter.value = null }, label = { Text("All") })
                    ui.available.forEach { c ->
                        FilterChip(
                            selected = ui.filter == c, onClick = { vm.filter.value = if (ui.filter == c) null else c },
                            label = { Text(c.label) },
                            leadingIcon = { Icon(c.icon, null, Modifier.padding(0.dp)) },
                        )
                    }
                }
            }
            ui.groups.forEach { g ->
                item(key = "y${g.year}") {
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(g.year.toString(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        Text(Fmt.rm(g.total), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                items(g.records, key = { it.record.id }) { RecordRow(it) { onOpenRecord(it.record.id) } }
            }
            if (!ui.isEmpty && ui.groups.isEmpty()) item {
                Text("No matching services", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
