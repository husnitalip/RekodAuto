package com.husnitalip.rekodauto.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.husnitalip.rekodauto.BuildConfig
import com.husnitalip.rekodauto.ui.LocalMonetization

/** Adaptive anchored banner. Renders nothing for Pro users or before consent. */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    val m = LocalMonetization.current
    val isPro by m.billing.isPro.collectAsStateWithLifecycle()
    val ready by m.ads.ready.collectAsStateWithLifecycle()
    if (isPro || !ready) return

    val context = LocalContext.current
    val width = LocalConfiguration.current.screenWidthDp
    val adView = remember(width) {
        AdView(context).apply {
            adUnitId = BuildConfig.ADMOB_BANNER_ID
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, width))
            loadAd(AdRequest.Builder().build())
        }
    }
    DisposableEffect(adView) { onDispose { adView.destroy() } }
    AndroidView(factory = { adView }, modifier = modifier.fillMaxWidth())
}
