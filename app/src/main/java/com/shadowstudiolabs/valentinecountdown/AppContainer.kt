package com.shadowstudiolabs.valentinecountdown

import android.app.Application
import com.shadowstudiolabs.valentinecountdown.ads.AdsCoordinator
import com.shadowstudiolabs.valentinecountdown.ads.ConsentManager
import com.shadowstudiolabs.valentinecountdown.ads.RewardedAdManager
import com.shadowstudiolabs.valentinecountdown.audio.AudioManager
import com.shadowstudiolabs.valentinecountdown.data.local.AppDataStore
import com.shadowstudiolabs.valentinecountdown.domain.CountdownCalculator
import com.shadowstudiolabs.valentinecountdown.rewards.DailyGiftController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(val application: Application) {

    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Outlives individual screens so confirmed rewards are never lost. */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val appDataStore = AppDataStore(application)
    val countdownCalculator = CountdownCalculator()

    val audioManager = AudioManager(application, appDataStore, scope)

    /** Owns daily Standard-card eligibility and the automatic gift popup. */
    val dailyGift = DailyGiftController(application, appDataStore, appScope)

    val rewardedAds = RewardedAdManager()
    val consentManager = ConsentManager()
    val adsCoordinator = AdsCoordinator(consentManager, rewardedAds)
}
