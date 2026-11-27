package com.powerbackup.app.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.powerbackup.app.R
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Central place for every AdMob format the app uses.
 *
 * Interstitials are shown when the user opens a feature (a tool tile or link), never on tab switches,
 * calculator tabs or while logging an outage. Two limits keep them inside AdMob's guidance:
 * [INTERSTITIAL_COOLDOWN_SECONDS] between two interstitials and [FIRST_INTERSTITIAL_DELAY_SECONDS]
 * after the app starts, so nobody gets an ad before they have used the app.
 */
object AdManager {
    const val INTERSTITIAL_COOLDOWN_SECONDS = 90L
    const val FIRST_INTERSTITIAL_DELAY_SECONDS = 60L

    /** Becomes true once consent allows ad requests and the SDK is initialised. Compose observes it. */
    var adsReady by mutableStateOf(false)
        private set

    private val started = AtomicBoolean(false)
    private var consentInfo: ConsentInformation? = null

    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var lastInterstitialAt = 0L
    private var sdkStartedAt = 0L
    private var showingFullScreen = false

    private var rewarded: RewardedAd? = null
    private var rewardedLoading = false

    fun request(): AdRequest = AdRequest.Builder().build()

    /** Runs the Google consent flow (GDPR/US states), then starts the Mobile Ads SDK. */
    fun gatherConsentAndStart(activity: Activity) {
        val info = UserMessagingPlatform.getConsentInformation(activity)
        consentInfo = info
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    if (info.canRequestAds()) start(activity)
                }
            },
            { if (info.canRequestAds()) start(activity) },
        )
        // Consent from a previous session is already known: start right away.
        if (info.canRequestAds()) start(activity)
    }

    val privacyOptionsRequired: Boolean
        get() = consentInfo?.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
    }

    private fun start(activity: Activity) {
        if (!started.compareAndSet(false, true)) return
        val app = activity.applicationContext
        sdkStartedAt = SystemClock.elapsedRealtime()
        MobileAds.initialize(app) {
            adsReady = true
            loadInterstitial(app)
            loadRewarded(app)
        }
    }

    // ---------- Interstitial ----------

    fun loadInterstitial(context: Context) {
        if (!adsReady || interstitial != null || interstitialLoading) return
        interstitialLoading = true
        InterstitialAd.load(context, context.getString(R.string.ad_unit_interstitial), request(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    interstitialLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null
                    interstitialLoading = false
                }
            })
    }

    /** Shows an interstitial if one is ready, then always runs [onDone] so the user is never blocked. */
    fun showInterstitial(activity: Activity?, onDone: () -> Unit) {
        val ad = interstitial
        val now = SystemClock.elapsedRealtime()
        val cooled = now - lastInterstitialAt >= INTERSTITIAL_COOLDOWN_SECONDS * 1000 &&
            now - sdkStartedAt >= FIRST_INTERSTITIAL_DELAY_SECONDS * 1000
        if (activity == null || ad == null || !cooled || showingFullScreen) {
            activity?.let { loadInterstitial(it.applicationContext) }
            onDone()
            return
        }
        val app = activity.applicationContext
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                showingFullScreen = false
                lastInterstitialAt = SystemClock.elapsedRealtime()
                loadInterstitial(app)
                onDone()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                showingFullScreen = false
                loadInterstitial(app)
                onDone()
            }
        }
        interstitial = null
        showingFullScreen = true
        ad.show(activity)
    }

    // ---------- Rewarded ----------

    fun loadRewarded(context: Context) {
        if (!adsReady || rewarded != null || rewardedLoading) return
        rewardedLoading = true
        RewardedAd.load(context, context.getString(R.string.ad_unit_rewarded), request(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewarded = ad
                    rewardedLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewarded = null
                    rewardedLoading = false
                }
            })
    }

    val rewardedReady: Boolean get() = rewarded != null

    /**
     * Shows a rewarded ad and runs [onReward] once the user earns it. When no ad can be served
     * (offline, no fill) the feature is unlocked anyway so it never becomes unusable.
     */
    fun showRewarded(activity: Activity?, onReward: () -> Unit, onCancelled: () -> Unit = {}) {
        val ad = rewarded
        if (activity == null || ad == null || showingFullScreen) {
            activity?.let { loadRewarded(it.applicationContext) }
            onReward()
            return
        }
        val app = activity.applicationContext
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                showingFullScreen = false
                loadRewarded(app)
                if (earned) onReward() else onCancelled()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                showingFullScreen = false
                loadRewarded(app)
                onReward()
            }
        }
        rewarded = null
        showingFullScreen = true
        ad.show(activity) { earned = true }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
