package com.husnitalip.rekodauto.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.husnitalip.rekodauto.ads.AdsManager
import com.husnitalip.rekodauto.billing.BillingManager

class Monetization(val ads: AdsManager, val billing: BillingManager)

val LocalMonetization = staticCompositionLocalOf<Monetization> { error("Monetization not provided") }
