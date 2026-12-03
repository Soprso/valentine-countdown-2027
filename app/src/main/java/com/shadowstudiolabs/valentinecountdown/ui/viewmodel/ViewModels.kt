package com.shadowstudiolabs.valentinecountdown.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shadowstudiolabs.valentinecountdown.AppContainer
import com.shadowstudiolabs.valentinecountdown.ads.RewardedAdStatus
import com.shadowstudiolabs.valentinecountdown.ads.ShowRequest
import com.shadowstudiolabs.valentinecountdown.data.local.AppSettings
import com.shadowstudiolabs.valentinecountdown.domain.CollectibleCard
import com.shadowstudiolabs.valentinecountdown.domain.CountdownState
import com.shadowstudiolabs.valentinecountdown.domain.DailyClaimResult
import com.shadowstudiolabs.valentinecountdown.domain.Wallpaper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    private val _countdown = MutableStateFlow(container.countdownCalculator.calculate())
    val countdown: StateFlow<CountdownState> = _countdown.asStateFlow()

    val settings: StateFlow<AppSettings> = container.appDataStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val themeId: StateFlow<String> = settings.map { it.themeId }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "crimson_romance")

    private var tickJob: Job? = null

    init {
        container.audioManager.onHomeActive()
        refreshCountdown()
    }

    fun startTicking() {
        if (tickJob?.isActive == true) return
        tickJob = viewModelScope.launch {
            while (isActive) {
                refreshCountdown()
                delay(millisToNextSecond())
            }
        }
    }

    fun stopTicking() {
        tickJob?.cancel()
        tickJob = null
    }

    fun refreshCountdown() {
        _countdown.value = container.countdownCalculator.calculate()
    }

    private fun millisToNextSecond(): Long =
        (1_000L - (System.currentTimeMillis() % 1_000L)).coerceIn(25L, 1_000L)

    override fun onCleared() {
        stopTicking()
        super.onCleared()
    }
}

// ---------------------------------------------------------------------------
// Rewards, wallpaper locks and card collection
// ---------------------------------------------------------------------------
class RewardsViewModel(private val container: AppContainer) : ViewModel() {

    val settings: StateFlow<AppSettings> = container.appDataStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val adStatus: StateFlow<RewardedAdStatus> = container.rewardedAds.status

    private val _busyTarget = MutableStateFlow<String?>(null)
    val busyTarget: StateFlow<String?> = _busyTarget.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private val _claimingDaily = MutableStateFlow(false)
    val claimingDaily: StateFlow<Boolean> = _claimingDaily.asStateFlow()

    private val _revealedCardId = MutableStateFlow<String?>(null)
    val revealedCardId: StateFlow<String?> = _revealedCardId.asStateFlow()

    fun ensureFreeWallpapers(wallpapers: List<Wallpaper>) {
        if (wallpapers.isEmpty()) return
        viewModelScope.launch {
            container.appDataStore.ensureFreeWallpaperIds(wallpapers.map { it.id })
        }
    }

    /**
     * Premium wallpapers unlock permanently after one confirmed rewarded ad.
     * The persistence call runs in [AppContainer.appScope] so a confirmed reward
     * is never lost if the screen is dismissed at the same moment.
     */
    fun unlockWallpaper(activity: Activity, wallpaperId: String) {
        if (_busyTarget.value != null) return
        _busyTarget.value = wallpaperId
        _notice.value = null

        val request = container.rewardedAds.showOrQueue(
            activity = activity,
            targetId = wallpaperId,
            onReward = { grantedId ->
                container.appScope.launch {
                    container.appDataStore.unlockWallpaper(grantedId)
                    _notice.value = "Wallpaper unlocked! It is yours forever."
                }
            },
            onFinished = { earned ->
                _busyTarget.value = null
                if (!earned) {
                    _notice.value = "Reward not earned. The wallpaper is still locked."
                }
            }
        )
        handleShowRequest(request)
    }

    /**
     * Cards unlock after their per-card ad requirement. Progress is persisted
     * immediately after every confirmed reward and is never shared between
     * cards of the same rarity.
     */
    fun unlockCard(activity: Activity, cardId: String, requiredAds: Int) {
        if (_busyTarget.value != null) return
        _busyTarget.value = cardId
        _notice.value = null

        val request = container.rewardedAds.showOrQueue(
            activity = activity,
            targetId = cardId,
            onReward = { grantedId ->
                container.appScope.launch {
                    val nowUnlocked = container.appDataStore.recordCardAdView(
                        grantedId,
                        requiredAds
                    )
                    _notice.value = if (nowUnlocked) {
                        "Card unlocked! It has been added to your collection."
                    } else {
                        "Reward recorded. Watch again to finish unlocking this card."
                    }
                }
            },
            onFinished = { earned ->
                _busyTarget.value = null
                if (!earned) {
                    _notice.value = "Reward not earned. Your progress was not changed."
                }
            }
        )
        handleShowRequest(request)
    }

    fun claimDailyStandard(standardCards: List<CollectibleCard>) {
        if (standardCards.isEmpty() || _claimingDaily.value) return
        _claimingDaily.value = true
        _notice.value = null
        viewModelScope.launch {
            try {
                when (
                    val result = container.appDataStore.claimDailyStandard(
                        standardCards.map { it.id }
                    )
                ) {
                    is DailyClaimResult.Claimed -> {
                        _revealedCardId.value = result.cardId
                    }
                    DailyClaimResult.AlreadyClaimed -> {
                        _notice.value =
                            "Today's Standard card is already claimed. Come back tomorrow."
                    }
                    DailyClaimResult.CollectionComplete -> {
                        _notice.value = "You have collected every Standard card."
                    }
                    DailyClaimResult.NoStandardCards -> {
                        _notice.value = "No Standard cards are available right now."
                    }
                }
            } finally {
                _claimingDaily.value = false
            }
        }
    }

    fun retryAds(activity: Activity) {
        _notice.value = "Preparing your reward ad…"
        container.adsCoordinator.retry(activity)
    }

    fun consumeReveal() {
        _revealedCardId.value = null
    }

    fun clearNotice() {
        _notice.value = null
    }

    private fun handleShowRequest(request: ShowRequest) {
        when (request) {
            ShowRequest.Queued -> _notice.value = "Preparing your reward ad…"
            ShowRequest.Shown -> Unit
            is ShowRequest.Unavailable -> {
                _busyTarget.value = null
                _notice.value = request.message
            }
        }
    }
}

class AppViewModelFactory(
    private val container: AppContainer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(container) as T
        modelClass.isAssignableFrom(RewardsViewModel::class.java) -> RewardsViewModel(container) as T
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
