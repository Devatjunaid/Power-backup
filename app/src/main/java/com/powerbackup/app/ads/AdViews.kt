package com.powerbackup.app.ads

import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.powerbackup.app.R

/** Anchored adaptive banner. Renders nothing until the SDK is ready. */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    if (!AdManager.adsReady) return
    val widthDp = LocalConfiguration.current.screenWidthDp
    val context = LocalContext.current
    val unitId = stringResource(R.string.ad_unit_banner)
    val adView = remember(widthDp) {
        AdView(context).apply {
            adUnitId = unitId
            setAdSize(AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, widthDp))
            loadAd(AdManager.request())
        }
    }
    DisposableEffect(adView) { onDispose { adView.destroy() } }
    AndroidView(factory = { adView }, modifier = modifier.fillMaxWidth().wrapContentHeight())
}

/**
 * Native ad card that fills free space on a screen. [large] adds the media view.
 * Collapses to nothing when no ad is available so the layout never shows an empty box.
 */
@Composable
fun NativeAdCard(modifier: Modifier = Modifier, large: Boolean = false) {
    if (!AdManager.adsReady) return
    val context = LocalContext.current
    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }
    val unitId = stringResource(R.string.ad_unit_native)

    LaunchedEffect(Unit) {
        AdLoader.Builder(context, unitId)
            .forNativeAd { ad -> nativeAd?.destroy(); nativeAd = ad }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {}
            })
            .withNativeAdOptions(NativeAdOptions.Builder().build())
            .build()
            .loadAd(AdManager.request())
    }
    DisposableEffect(Unit) { onDispose { nativeAd?.destroy() } }

    val ad = nativeAd ?: return
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            val layout = if (large) R.layout.native_ad_medium else R.layout.native_ad_small
            (LayoutInflater.from(ctx).inflate(layout, null, false) as NativeAdView).apply {
                headlineView = findViewById(R.id.ad_headline)
                bodyView = findViewById(R.id.ad_body)
                callToActionView = findViewById(R.id.ad_call_to_action)
                iconView = findViewById(R.id.ad_icon)
                advertiserView = findViewById(R.id.ad_advertiser)
                val media: MediaView? = findViewById(R.id.ad_media)
                if (media != null) mediaView = media
            }
        },
        update = { view -> bind(view, ad) },
    )
}

private fun bind(view: NativeAdView, ad: NativeAd) {
    (view.headlineView as TextView).text = ad.headline
    (view.bodyView as TextView).apply {
        text = ad.body
        visibility = if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
    }
    (view.callToActionView as Button).apply {
        text = ad.callToAction ?: view.context.getString(R.string.ad_open)
        visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
    }
    (view.iconView as ImageView).apply {
        setImageDrawable(ad.icon?.drawable)
        visibility = if (ad.icon == null) View.GONE else View.VISIBLE
    }
    (view.advertiserView as TextView).text = ad.advertiser ?: view.context.getString(R.string.ad_sponsored)
    view.mediaView?.mediaContent = ad.mediaContent
    view.setNativeAd(ad)
}
