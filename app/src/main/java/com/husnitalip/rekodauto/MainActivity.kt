package com.husnitalip.rekodauto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.husnitalip.rekodauto.ads.AdsManager
import com.husnitalip.rekodauto.billing.BillingManager
import com.husnitalip.rekodauto.ui.AppRoot
import com.husnitalip.rekodauto.ui.LocalMonetization
import com.husnitalip.rekodauto.ui.Monetization
import com.husnitalip.rekodauto.ui.theme.RekodAutoTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var ads: AdsManager
    @Inject lateinit var billing: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        billing.connect()
        ads.gatherConsent(this)
        setContent {
            RekodAutoTheme {
                CompositionLocalProvider(LocalMonetization provides Monetization(ads, billing)) {
                    AppRoot()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        billing.connect()
    }
}
