package com.husnitalip.rekodauto.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.husnitalip.rekodauto.billing.BillingManager
import com.husnitalip.rekodauto.data.db.RecordWithItems
import com.husnitalip.rekodauto.data.db.Vehicle
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.domain.ReminderStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HomeUi(
    val loaded: Boolean = false,
    val vehicles: List<Vehicle> = emptyList(),
    val vehicle: Vehicle? = null,
    val recent: List<RecordWithItems> = emptyList(),
    val next: ReminderStatus? = null,
    val yearSpend: Double = 0.0,
    val totalSpend: Double = 0.0,
    val recordCount: Int = 0,
    val isPro: Boolean = false,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repo: GarageRepository,
    billing: BillingManager,
) : ViewModel() {
    private val vehicle = repo.currentVehicle

    val ui = combine(
        repo.allVehicles, vehicle, repo.recordsFor(vehicle), repo.remindersFor(vehicle), billing.isPro,
    ) { all, v, records, reminders, pro ->
        val year = LocalDate.now().year
        val statuses = reminders.filter { !it.isDone }.map { ReminderStatus.of(it, v?.currentOdometer ?: 0) }
        val next = statuses.minWithOrNull(
            compareBy<ReminderStatus> { it.state.ordinal }
                .thenBy { s -> listOfNotNull(s.daysLeft?.toDouble(), s.kmLeft?.let { it / 50.0 }).minOrNull() ?: Double.MAX_VALUE },
        )
        HomeUi(
            loaded = true, vehicles = all, vehicle = v,
            recent = records.take(5), next = next,
            yearSpend = records.filter { LocalDate.ofEpochDay(it.record.date).year == year }.sumOf { it.record.totalCost },
            totalSpend = records.sumOf { it.record.totalCost },
            recordCount = records.size, isPro = pro,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUi())

    fun select(id: Long) = viewModelScope.launch { repo.selectVehicle(id) }
    fun updateOdometer(odo: Int) = viewModelScope.launch { ui.value.vehicle?.let { repo.updateOdometer(it.id, odo) } }

}
