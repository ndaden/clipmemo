package com.danstudios.reelnotes.ads

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

@Composable
fun AdaptiveBannerAd(
    modifier: Modifier = Modifier,
    isPro: Boolean = false
) {
    if (isPro || !AdConfig.ADS_ENABLED) {
        return
    }

    val colors = ClipMemoTheme.colors
    val isInPreview = LocalInspectionMode.current
    if (isInPreview) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(colors.background)
                .border(0.5.dp, colors.border),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "AdMob Adaptive Banner",
                color = colors.textPlaceholder,
                style = MaterialTheme.typography.labelMedium
            )
        }
        return
    }

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp

    val adView = remember(screenWidthDp) {
        AdView(context).apply {
            adUnitId = AdConfig.bannerAdUnitId
            setAdSize(getAdaptiveAdSize(context, screenWidthDp))
            loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(adView) {
        onDispose {
            adView.destroy()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .border(0.5.dp, colors.border)
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { adView },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun getAdaptiveAdSize(context: Context, widthDp: Int): AdSize {
    return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
}
