package com.shadowstudiolabs.valentinecountdown.rewards

import android.app.Application
import com.shadowstudiolabs.valentinecountdown.data.local.AppDataStore
import com.shadowstudiolabs.valentinecountdown.data.local.AppSettings
import com.shadowstudiolabs.valentinecountdown.domain.CardRarity
import com.shadowstudiolabs.valentinecountdown.domain.CollectibleCard
import com.shadowstudiolabs.valentinecountdown.domain.CollectibleCardRepository
import com.shadowstudiolabs.valentinecountdown.domain.DailyClaimResult
import com.shadowstudiolabs.valentinecountdown.domain.DailyGiftOpportunityPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Presentation state for the automatic daily Standard-card gift.
 *
 * Visibility is deliberately separate from eligibility: dismissing the popup
 * only hides it, while [DailyGiftController] re-evaluates the real reward rules
 * on the next launch. Nothing here ever consumes a reward.
 */
data class DailyGiftUiState(
    val visible: Boolean = false,
    val card: CollectibleCard? = null,
    val testMode: Boolean = false,
    val claiming: Boolean = false,
    val revealed: Boolean = false
)

/**
 * Application-scoped owner of the daily gift popup.
 *
 * Responsibilities:
 *  - discover the Standard cards once,
 *  - watch persisted settings (unlocked ids + last claim date),
 *  - decide when the automatic popup may appear,
 *  - persist a real claim exactly once through [AppDataStore],
 *  - provide a fully isolated preview for the debug-only test button.
 *
 * The automatic popup is shown at most once per eligible opportunity in a
 * process lifetime. It is intentionally keyed by `date + nextCardId`, so
 * recompositions, settings changes and configuration changes cannot duplicate
 * it, while a genuinely new day (or next unclaimed card) can still appear.
 */
class DailyGiftController(
    private val application: Application,
    private val dataStore: AppDataStore,
    private val scope: CoroutineScope,
    private val today: () -> String = { LocalDate.now().toString() }
) {

    private val _state = MutableStateFlow(DailyGiftUiState())
    val state: StateFlow<DailyGiftUiState> = _state.asStateFlow()

    private val lock = Any()
    private var cards: List<CollectibleCard> = emptyList()
    private var cardsLoaded = false
    private var settings = AppSettings()
    private var settingsLoaded = false
    private var foregrounded = false
    private var autoShownKey: String? = null
    private var claimJob: Job? = null

    init {
        scope.launch {
            dataStore.settings.collect { latest ->
                synchronized(lock) {
                    settings = latest
                    settingsLoaded = true
                }
                maybeAutoShow()
            }
        }
        scope.launch {
            val discovered = runCatching {
                CollectibleCardRepository.discover(application.assets)
            }.getOrDefault(emptyList())
            synchronized(lock) {
                cards = discovered
                cardsLoaded = true
            }
            maybeAutoShow()
        }
    }

    /**
     * Called from Activity.onStart so returning from the background (or a
     * configuration change) re-evaluates eligibility without duplicating a
     * popup that was already shown for this opportunity.
     */
    fun onAppForeground() {
        synchronized(lock) { foregrounded = true }
        maybeAutoShow()
    }

    /**
     * Debug-only preview. Uses a real locked Standard card for the artwork but
     * never reads or writes reward eligibility, claim dates or unlocked ids.
     */
    fun openTest() {
        if (_state.value.visible) return
        val preview: CollectibleCard = synchronized(lock) {
            val standard = cards.filter { it.rarity == CardRarity.STANDARD }
            if (standard.isEmpty()) return
            standard.firstOrNull { it.id !in settings.unlockedCardIds }
                ?: standard.first()
        }
        _state.value = DailyGiftUiState(
            visible = true,
            card = preview,
            testMode = true
        )
    }

    /**
     * Claims the currently offered Standard card. In production the claim is
     * persisted before the opening animation begins, so a rotation or process
     * death during the animation can never lose the reward. In test mode only
     * the local reveal plays; persistence is never touched.
     */
    fun claim() {
        val current = _state.value
        val offered = current.card ?: return
        if (!current.visible || current.claiming || current.revealed) return

        _state.value = current.copy(claiming = true)
        claimJob?.cancel()

        if (current.testMode) {
            claimJob = scope.launch {
                delay(REVEAL_DELAY_MS)
                _state.update { latest ->
                    if (latest.testMode && latest.claiming && !latest.revealed) {
                        latest.copy(claiming = false, revealed = true)
                    } else {
                        latest
                    }
                }
            }
            return
        }

        claimJob = scope.launch {
            val standard = synchronized(lock) {
                cards.filter { it.rarity == CardRarity.STANDARD }
            }
            when (val result = dataStore.claimDailyStandard(standard.map { it.id })) {
                is DailyClaimResult.Claimed -> {
                    val unlockedCard = synchronized(lock) {
                        cards.firstOrNull { it.id == result.cardId }
                    } ?: offered
                    delay(REVEAL_DELAY_MS)
                    _state.update { latest ->
                        if (latest.visible && latest.claiming && !latest.testMode) {
                            latest.copy(
                                claiming = false,
                                revealed = true,
                                card = unlockedCard
                            )
                        } else {
                            latest
                        }
                    }
                }

                else -> {
                    // The reward was already claimed elsewhere (for example the
                    // Collection screen). Close silently; progress is untouched.
                    _state.value = DailyGiftUiState()
                }
            }
        }
    }

    /** Hides the popup without consuming the pending reward. */
    fun dismiss() {
        if (_state.value.claiming) return
        claimJob?.cancel()
        claimJob = null
        // Deliberately keep autoShownKey: the popup may return on the next app
        // launch, but not repeatedly during this session.
        _state.value = DailyGiftUiState()
    }

    private fun maybeAutoShow() {
        val offered: Pair<String, CollectibleCard>? = synchronized(lock) {
            if (!foregrounded || !cardsLoaded || !settingsLoaded) {
                null
            } else if (_state.value.visible) {
                null
            } else {
                val standard = cards.filter { it.rarity == CardRarity.STANDARD }
                if (standard.isEmpty()) {
                    null
                } else {
                    val date = today()
                    val opportunity = DailyGiftOpportunityPolicy.evaluate(
                        standardCardIds = standard.map { it.id },
                        unlockedCardIds = settings.unlockedCardIds,
                        lastClaimDate = settings.lastStandardClaimDate,
                        today = date,
                        lastShownKey = autoShownKey
                    )
                    val next = opportunity
                        ?.let { candidate ->
                            standard.firstOrNull { it.id == candidate.cardId }
                        }
                    if (opportunity == null || next == null) {
                        null
                    } else {
                        autoShownKey = opportunity.key
                        opportunity.key to next
                    }
                }
            }
        }

        val (_, card) = offered ?: return
        _state.value = DailyGiftUiState(visible = true, card = card)
    }

    private companion object {
        const val REVEAL_DELAY_MS = 900L
    }
}
