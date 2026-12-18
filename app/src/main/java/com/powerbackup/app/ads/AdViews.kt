package com.powerbackup.app.ads

import android.view.LayoutInflater
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.toArgb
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
import com.powerbackup.app.ui.theme.PB

/**
 * Standard 320 x 50 banner: the smallest AdMob banner size, fixed height, centred. It reserves its
 * 50 dp only once an ad has loaded, so a missing ad never leaves an empty bar.
 */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    if (!AdManager.adsReady) return
    val context = LocalContext.current
    val unitId = stringResource(R.string.ad_unit_banner)
    var loaded by remember { mutableStateOf(false) }
    val adView = remember {
        AdView(context).apply {
            adUnitId = unitId
            setAdSize(AdSize.BANNER)
            adListener = object : AdListener() {
                override fun onAdLoaded() { loaded = true }
                override fun onAdFailedToLoad(error: LoadAdError) { loaded = false }
            }
            loadAd(AdManager.request())
        }
    }
    DisposableEffect(adView) { onDispose { adView.destroy() } }
    Box(
        modifier.fillMaxWidth().then(if (loaded) Modifier.height(50.dp) else Modifier.height(0.dp)),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(factory = { adView }, modifier = Modifier.width(320.dp).height(50.dp))
    }
}

/**
 * Native ad card that fills free space on a screen. [large] adds the media view.
 * Collapses to nothing when no ad is available so the layout never shows an empty box.
 */
@Composable
fun NativeAdCard(modifier: Modifier = Modifier, large: Boolean = false) {
    if (!AdManager.adsReady) return
    val context = LocalContext.current
    val nativeUnitId = stringResource(R.string.ad_unit_native)
    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(Unit) {
        // The ad can arrive after the user has left the screen; destroy it instead of leaking it.
        var disposed = false
        AdLoader.Builder(context, nativeUnitId)
            .forNativeAd { ad ->
                if (disposed) ad.destroy() else { nativeAd?.destroy(); nativeAd = ad }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {}
            })
            .withNativeAdOptions(NativeAdOptions.Builder().build())
            .build()
            .loadAd(AdManager.request())
        onDispose {
            disposed = true
            nativeAd?.destroy()
            nativeAd = null
        }
    }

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

/** Restyles the XML ad layout with the current theme tokens so it matches light and dark mode. */
private fun style(view: NativeAdView) {
    val density = view.resources.displayMetrics.density
    (view.getChildAt(0) as? ViewGroup)?.background = GradientDrawable().apply {
        cornerRadius = 22 * density
        setColor(PB.Card.toArgb())
        setStroke((1 * density).toInt(), PB.CardBorder.toArgb())
    }
    (view.headlineView as? TextView)?.setTextColor(PB.Ink.toArgb())
    (view.bodyView as? TextView)?.setTextColor(PB.Muted.toArgb())
    (view.advertiserView as? TextView)?.setTextColor(PB.Muted.toArgb())
    (view.callToActionView as? Button)?.background = GradientDrawable().apply {
        cornerRadius = 14 * density
        setColor(PB.Navy.toArgb())
    }
}

private fun bind(view: NativeAdView, ad: NativeAd) {
    style(view)
    (view.headlineView as TextView).text = ad.headline
    (view.bodyView as TextView).apply {
        text = ad.body
        visibility = if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
    }
    (view.callToActionView as Button).apply {
        text = ad.callToAction ?: "Open"
        visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
    }
    (view.iconView as ImageView).apply {
        setImageDrawable(ad.icon?.drawable)
        visibility = if (ad.icon == null) View.GONE else View.VISIBLE
    }
    (view.advertiserView as TextView).text = ad.advertiser ?: "Sponsored"
    view.mediaView?.mediaContent = ad.mediaContent
    view.setNativeAd(ad)
}
