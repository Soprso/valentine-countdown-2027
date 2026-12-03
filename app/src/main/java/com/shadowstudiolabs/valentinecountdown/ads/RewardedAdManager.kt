package com.shadowstudiolabs.valentinecountdown.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.shadowstudiolabs.valentinecountdown.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

sealed interface RewardedAdStatus {
    data object Idle : RewardedAdStatus
    data object Loading : RewardedAdStatus
    data object Ready : RewardedAdStatus
    data object Showing : RewardedAdStatus
    data class Error(val message: String) : RewardedAdStatus
}

sealed interface ShowRequest {
    data object Shown : ShowRequest
    data object Queued : ShowRequest
    data class Unavailable(val message: String) : ShowRequest
}

/**
 * Loads, preloads and shows a single rewarded ad.
 *
 * A reward is delivered only from Google's OnUserEarnedRewardListener. Opening,
 * closing or dismissing the ad never grants anything. Every session has a
 * delivery flag, so the callback can only fire once. A request made while the
 * ad is still loading is queued and shown as soon as it becomes ready.
 */
class RewardedAdManager {

    private val _status = MutableStateFlow<RewardedAdStatus>(RewardedAdStatus.Idle)
    val status: StateFlow<RewardedAdStatus> = _status.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var appContext: Context? = null

    private var rewardedAd: RewardedAd? = null
    private var pendingShow: PendingShow? = null
    private var initialized = false
    private var initializing = false
    private var loading = false
    private var showing = false
    private var automaticRetryUsed = false

    private val automaticRetry = Runnable {
        val context = appContext ?: return@Runnable
        if (!showing && rewardedAd == null) preload(context)
    }

    fun initialize(context: Context) {
        appContext = context.applicationContext
        if (initialized) {
            preload(context.applicationContext)
            return
        }
        if (initializing) return
        initializing = true
        _status.value = RewardedAdStatus.Loading
        MobileAds.initialize(context.applicationContext) {
            initializing = false
            initialized = true
            preload(context.applicationContext)
        }
    }

    fun preload(context: Context) {
        appContext = context.applicationContext
        if (!initialized) return
        if (loading || rewardedAd != null || showing) return

        loading = true
        _status.value = RewardedAdStatus.Loading
        RewardedAd.load(
            context.applicationContext,
            BuildConfig.REWARDED_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loading = false
                    rewardedAd = ad
                    automaticRetryUsed = false
                    _status.value = RewardedAdStatus.Ready

                    val pending = pendingShow
                    if (pending != null) {
                        pendingShow = null
                        present(ad, pending)
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loading = false
                    rewardedAd = null
                    val message = error.message
                        .takeIf { it.isNotBlank() }
                        ?: "The reward ad could not be loaded."
                    Log.w(TAG, "Rewarded ad failed to load: $message")
                    val pending = pendingShow
                    pendingShow = null
                    pending?.onFinished(false)
                    _status.value = RewardedAdStatus.Error(message)
                    scheduleAutomaticRetry(context.applicationContext)
                }
            }
        )
    }

    /**
     * Shows a ready ad immediately, or queues the request while the ad loads.
     * [onFinished] is called exactly once when the session ends, with `true`
     * only when Google's reward callback fired.
     */
    fun showOrQueue(
        activity: Activity,
        targetId: String,
        onReward: (targetId: String) -> Unit,
        onFinished: (earned: Boolean) -> Unit
    ): ShowRequest {
        if (showing || _status.value is RewardedAdStatus.Showing) {
            return ShowRequest.Unavailable("A rewarded ad is already open.")
        }
        if (pendingShow != null) {
            return ShowRequest.Unavailable("Your reward ad is already preparing.")
        }

        val readyAd = rewardedAd
        if (readyAd != null) {
            present(
                readyAd,
                PendingShow(
                    activity = WeakReference(activity),
                    targetId = targetId,
                    onReward = onReward,
                    onFinished = onFinished
                )
            )
            return ShowRequest.Shown
        }

        pendingShow = PendingShow(
            activity = WeakReference(activity),
            targetId = targetId,
            onReward = onReward,
            onFinished = onFinished
        )
        when {
            !initialized && !initializing -> initialize(activity.applicationContext)
            loading -> _status.value = RewardedAdStatus.Loading
            else -> preload(activity.applicationContext)
        }
        return ShowRequest.Queued
    }

    fun markUnavailable(message: String) {
        mainHandler.removeCallbacks(automaticRetry)
        automaticRetryUsed = true
        loading = false
        rewardedAd = null
        val pending = pendingShow
        pendingShow = null
        pending?.onFinished(false)
        _status.value = RewardedAdStatus.Error(message)
    }

    fun retry(context: Context) {
        mainHandler.removeCallbacks(automaticRetry)
        automaticRetryUsed = false
        loading = false
        if (!initialized) {
            initialize(context)
        } else {
            preload(context)
        }
    }

    private fun present(ad: RewardedAd, pending: PendingShow) {
        pendingShow = null
        rewardedAd = null

        val activity = pending.activity.get()
        if (activity == null || activity.isFinishing) {
            _status.value = RewardedAdStatus.Error("The reward ad could not be shown. Please try again.")
            pending.onFinished(false)
            scheduleAutomaticRetry(appContext)
            return
        }

        showing = true
        _status.value = RewardedAdStatus.Showing
        val session = ShowSession(
            targetId = pending.targetId,
            onReward = pending.onReward,
            onFinished = pending.onFinished
        )
        val applicationContext = activity.applicationContext

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                _status.value = RewardedAdStatus.Showing
            }

            override fun onAdDismissedFullScreenContent() {
                showing = false
                _status.value = RewardedAdStatus.Loading
                session.finish(earned = session.rewardDelivered)
                preload(applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                showing = false
                val message = error.message
                    .takeIf { it.isNotBlank() }
                    ?: "The reward ad could not be shown."
                Log.w(TAG, "Rewarded ad failed to show: $message")
                _status.value = RewardedAdStatus.Error(message)
                session.finish(earned = false)
                scheduleAutomaticRetry(applicationContext)
            }
        }

        try {
            ad.show(activity) { _ ->
                if (!session.rewardDelivered) {
                    session.rewardDelivered = true
                    session.onReward(session.targetId)
                }
            }
        } catch (error: Throwable) {
            Log.w(TAG, "Rewarded ad show threw", error)
            showing = false
            _status.value = RewardedAdStatus.Error("The reward ad could not be shown. Please try again.")
            session.finish(earned = false)
            scheduleAutomaticRetry(applicationContext)
        }
    }

    private fun scheduleAutomaticRetry(context: Context?) {
        if (context == null || automaticRetryUsed) return
        automaticRetryUsed = true
        appContext = context.applicationContext
        mainHandler.removeCallbacks(automaticRetry)
        mainHandler.postDelayed(automaticRetry, AUTOMATIC_RETRY_DELAY_MS)
    }

    private data class PendingShow(
        val activity: WeakReference<Activity>,
        val targetId: String,
        val onReward: (String) -> Unit,
        val onFinished: (Boolean) -> Unit
    )

    private class ShowSession(
        val targetId: String,
        val onReward: (String) -> Unit,
        val onFinished: (Boolean) -> Unit
    ) {
        var rewardDelivered = false
        private var finished = false

        fun finish(earned: Boolean) {
            if (finished) return
            finished = true
            onFinished(earned)
        }
    }

    private companion object {
        const val TAG = "RewardedAdManager"
        const val AUTOMATIC_RETRY_DELAY_MS = 5_000L
    }
}

/**
 * Google UMP consent gate. A rewarded ad is only initialised when the UMP SDK
 * says the app may request ads. Required consent forms are shown before any ad
 * request; required consent is never bypassed.
 */
class ConsentManager {

    fun requestConsent(activity: Activity, onResult: (Boolean) -> Unit) {
        var delivered = false
        fun deliver(canRequestAds: Boolean) {
            if (delivered) return
            delivered = true
            onResult(canRequestAds)
        }

        try {
            val information = UserMessagingPlatform.getConsentInformation(activity)
            val parameters = ConsentRequestParameters.Builder().build()
            information.requestConsentInfoUpdate(
                activity,
                parameters,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        if (formError != null) {
                            Log.w(TAG, "Consent form error: ${formError.message}")
                        }
                        deliver(information.canRequestAds())
                    }
                },
                { requestError ->
                    Log.w(TAG, "Consent update error: ${requestError.message}")
                    // Do not bypass consent: only request ads when UMP allows it.
                    deliver(information.canRequestAds())
                }
            )
        } catch (error: Throwable) {
            Log.w(TAG, "Consent request threw", error)
            deliver(false)
        }
    }

    private companion object {
        const val TAG = "ConsentManager"
    }
}

/**
 * Runs the consent check once per process, then initialises AdMob and preloads
 * the rewarded ad. [retry] re-runs the whole gate, which is useful after a
 * consent decline or a transient network failure.
 */
class AdsCoordinator(
    private val consentManager: ConsentManager,
    private val rewardedAds: RewardedAdManager
) {
    private var started = false
    private var starting = false

    fun start(activity: Activity) {
        if (started || starting) return
        starting = true
        try {
            consentManager.requestConsent(activity) { canRequestAds ->
                if (canRequestAds) {
                    rewardedAds.initialize(activity.applicationContext)
                } else {
                    rewardedAds.markUnavailable(
                        "Advertising consent is required before a rewarded ad can be shown."
                    )
                }
                started = true
                starting = false
            }
        } catch (error: Throwable) {
            Log.w(TAG, "Ads coordinator failed", error)
            rewardedAds.markUnavailable("Ads could not be prepared. Please try again.")
            started = true
            starting = false
        }
    }

    fun retry(activity: Activity) {
        started = false
        start(activity)
    }

    private companion object {
        const val TAG = "AdsCoordinator"
    }
}
