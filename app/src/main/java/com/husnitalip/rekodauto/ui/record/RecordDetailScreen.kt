package com.husnitalip.rekodauto.ui.record

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.domain.ServiceCategory
import com.husnitalip.rekodauto.location.LocationHelper
import com.husnitalip.rekodauto.ui.components.AppCard
import com.husnitalip.rekodauto.ui.components.IconBadge
import com.husnitalip.rekodauto.ui.components.SectionHeader
import com.husnitalip.rekodauto.ui.theme.LocalExtras
import com.husnitalip.rekodauto.util.Fmt
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class RecordDetailViewModel @Inject constructor(private val repo: GarageRepository, handle: SavedStateHandle) : ViewModel() {
    val id: Long = handle.get<Long>("id") ?: 0L
    val record = repo.observeRecord(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    fun delete(done: () -> Unit) = viewModelScope.launch { repo.deleteRecord(id); done() }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordDetailScreen(onBack: () -> Unit, onEdit: (Long) -> Unit, vm: RecordDetailViewModel = hiltViewModel()) {
    val data by vm.record.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    var showPhoto by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Service details") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = { onEdit(vm.id) }) { Icon(Icons.Rounded.Edit, "Edit") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, "Delete") }
                },
            )
        },
    ) { pad ->
        val d = data ?: return@Scaffold
        val r = d.record
        val cats = ServiceCategory.parse(r.categories)
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(LocalExtras.current.hero).padding(22.dp)) {
                Column {
                    Text(Fmt.date(r.date).uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                    Text(r.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Spacer(Modifier.height(14.dp))
                    Text(Fmt.rm(r.totalCost), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(Fmt.km(r.odometer), color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }

            if (cats.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                cats.forEach { c -> AssistChip(onClick = {}, label = { Text(c.label) }, leadingIcon = { Icon(c.icon, null, Modifier.size(18.dp)) }) }
            }

            if (r.workshopName.isNotBlank() || r.workshopAddress.isNotBlank()) {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Place, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.workshopName.ifBlank { "Workshop" }, style = MaterialTheme.typography.titleMedium)
                            if (r.workshopAddress.isNotBlank()) Text(r.workshopAddress, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { LocationHelper.openInMaps(context, r.workshopName, r.workshopAddress, r.latitude, r.longitude) }) {
                        Icon(Icons.Rounded.Directions, null); Spacer(Modifier.width(8.dp)); Text("Open in Maps")
                    }
                }
            }

            if (d.items.isNotEmpty()) {
                SectionHeader("Items")
                AppCard {
                    d.items.forEachIndexed { i, item ->
                        if (i > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        Row {
                            Text(item.name, modifier = Modifier.weight(1f))
                            Text(Fmt.rm(item.price), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 10.dp))
                    Row {
                        Text("Total", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(Fmt.rm(r.totalCost), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            r.receiptPath?.let { path ->
                SectionHeader("Receipt")
                AsyncImage(
                    model = File(path), contentDescription = "Receipt", contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(MaterialTheme.shapes.large).clickable { showPhoto = true },
                )
            }

            if (r.notes.isNotBlank()) {
                SectionHeader("Notes")
                AppCard { Text(r.notes) }
            }
            Spacer(Modifier.height(24.dp))
        }

        if (showPhoto && r.receiptPath != null) Dialog(onDismissRequest = { showPhoto = false }) {
            AsyncImage(model = File(r.receiptPath), contentDescription = "Receipt", modifier = Modifier.fillMaxWidth().clickable { showPhoto = false })
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this service?") },
        text = { Text("This removes the record, its items and receipt photo. It can't be undone.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete(onBack) }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}
