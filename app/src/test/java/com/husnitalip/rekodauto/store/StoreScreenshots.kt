package com.husnitalip.rekodauto.store

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.hasScrollAction
import com.github.takahirom.roborazzi.captureRoboImage
import com.husnitalip.rekodauto.HiltTestActivity
import com.husnitalip.rekodauto.ads.AdsManager
import com.husnitalip.rekodauto.billing.BillingManager
import com.husnitalip.rekodauto.data.db.Reminder
import com.husnitalip.rekodauto.data.db.ServiceItem
import com.husnitalip.rekodauto.data.db.ServiceRecord
import com.husnitalip.rekodauto.data.db.Vehicle
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.data.repo.NextService
import com.husnitalip.rekodauto.data.repo.SettingsRepository
import com.husnitalip.rekodauto.ui.AppRoot
import com.husnitalip.rekodauto.ui.LocalMonetization
import com.husnitalip.rekodauto.ui.Monetization
import com.husnitalip.rekodauto.ui.theme.RekodAutoTheme
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import javax.inject.Inject

/** Renders the real app screens with sample data for the Play Store listing. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = HiltTestApplication::class, sdk = [35], qualifiers = "w360dp-h740dp-night-xxhdpi")
class StoreScreenshots {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<HiltTestActivity>()

    @Inject lateinit var repo: GarageRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var ads: AdsManager
    @Inject lateinit var billing: BillingManager

    private val out = "build/store"
    private fun d(daysAgo: Long) = LocalDate.now().minusDays(daysAgo).toEpochDay()

    private suspend fun seed() {
        settings.setDebugPro(true)
        val myvi = repo.saveVehicle(Vehicle(nickname = "Family Myvi", make = "Perodua", model = "Myvi 1.5 AV", year = 2020,
            plateNumber = "PKN 7731", currentOdometer = 71_250, colorArgb = 0xFFEF4444))
        val city = repo.saveVehicle(Vehicle(nickname = "Honda City", make = "Honda", model = "City 1.5 V", year = 2021,
            plateNumber = "WVX 2846", currentOdometer = 58_420, colorArgb = 0xFFF5B13D))
        repo.saveRecord(ServiceRecord(vehicleId = myvi, date = d(40), odometer = 70_100, title = "70,000 km service",
            categories = "GENERAL,ENGINE_OIL", workshopName = "Bengkel Auto Jaya", totalCost = 238.0), emptyList(), null, null)

        data class R(val days: Long, val odo: Int, val title: String, val cats: String, val shop: String, val addr: String,
                     val items: List<Pair<String, Double>>, val notes: String = "")
        val shopA = "Bengkel Auto Jaya"; val addrA = "Jalan Kulim Hi-Tech 3, Kulim, Kedah"
        val shopB = "Pusat Tayar Mutiara"; val addrB = "Jalan Permatang Rawa, Bukit Mertajam, Penang"
        val shopC = "Honda 3S Centre Prai"; val addrC = "Jalan Perindustrian, Prai, Penang"
        val list = listOf(
            R(330, 40_150, "40,000 km major service", "GENERAL,ENGINE_OIL,OIL_FILTER,AIR_FILTER,SPARK_PLUGS", shopC, addrC,
                listOf("Engine oil 0W-20 (4L)" to 168.0, "Oil filter" to 28.0, "Air filter" to 65.0, "Spark plugs x4" to 220.0, "Labour" to 120.0)),
            R(250, 45_020, "Tyres + alignment", "TYRES,ALIGNMENT", shopB, addrB,
                listOf("Tyres 185/55R16 x4" to 1_120.0, "Alignment & balancing" to 60.0)),
            R(200, 48_600, "Aircond service", "AIRCOND,CABIN_FILTER", shopA, addrA,
                listOf("Aircond gas top-up" to 90.0, "Cabin filter" to 45.0)),
            R(150, 50_310, "50,000 km service", "GENERAL,ENGINE_OIL,OIL_FILTER", shopC, addrC,
                listOf("Engine oil 0W-20 (4L)" to 168.0, "Oil filter" to 28.0, "Labour" to 80.0)),
            R(95, 53_400, "Battery replacement", "BATTERY", shopA, addrA, listOf("Battery NS40ZL" to 289.0)),
            R(64, 55_050, "Brake pads (front)", "BRAKES", shopA, addrA, listOf("Front brake pads" to 180.0, "Labour" to 50.0)),
            R(12, 58_160, "60,000 km service", "GENERAL,ENGINE_OIL,OIL_FILTER,TRANSMISSION", shopC, addrC,
                listOf("Engine oil 0W-20 (4L)" to 168.0, "Oil filter" to 28.0, "CVT fluid" to 210.0, "Labour" to 120.0),
                "Advisor said rear tyres have about 30% left."),
        )
        list.forEachIndexed { i, r ->
            repo.saveRecord(
                ServiceRecord(vehicleId = city, date = d(r.days), odometer = r.odo, title = r.title, categories = r.cats,
                    workshopName = r.shop, workshopAddress = r.addr, latitude = 5.4, longitude = 100.5,
                    totalCost = r.items.sumOf { it.second }, notes = r.notes),
                r.items.map { ServiceItem(recordId = 0, name = it.first, price = it.second) },
                if (i == list.lastIndex) NextService(10_000, 6) else null,
                if (i == list.lastIndex) "GENERAL" else null,
            )
        }
        repo.updateOdometer(city, 66_920)
        repo.saveReminder(Reminder(vehicleId = city, title = "Road tax renewal", category = "ROAD_TAX",
            dueDate = d(-9), baseDate = d(347)))
        repo.saveReminder(Reminder(vehicleId = city, title = "Insurance renewal", category = "INSURANCE",
            dueDate = d(-26), baseDate = d(347)))
        repo.saveReminder(Reminder(vehicleId = city, title = "Replace rear tyres", category = "TYRES",
            dueOdometer = 70_000, baseOdometer = 45_020))
        repo.selectVehicle(city)
    }

    private fun waitFor(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun shot(name: String) {
        Thread.sleep(400)
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("$out/$name.png")
    }

    @Test
    fun capture() {
        hilt.inject()
        runBlocking { seed() }
        compose.setContent {
            RekodAutoTheme {
                CompositionLocalProvider(LocalMonetization provides Monetization(ads, billing)) { AppRoot() }
            }
        }
        waitFor("Recent services".uppercase()); waitFor("60,000 km service"); shot("1_home")
        compose.onNodeWithText("History").performClick(); waitFor("Tyres + alignment"); shot("2_history")
        compose.onNodeWithText("60,000 km service").performClick(); shot("3_detail")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Reminders").performClick(); waitFor("Road tax renewal"); shot("4_reminders")
        compose.onNodeWithText("Insights").performClick(); waitFor("Peak month"); shot("5_insights")
        compose.onNodeWithText("History").performClick(); waitFor("Tyres + alignment")
        compose.onNodeWithContentDescription("Add service").performClick(); waitFor("What was done".uppercase())
        compose.onNodeWithText("Engine oil").performClick()
        compose.onNodeWithText("Oil filter").performClick()
        shot("6_add")
    }
}
