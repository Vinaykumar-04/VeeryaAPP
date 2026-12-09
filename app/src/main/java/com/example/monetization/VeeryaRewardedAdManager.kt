package com.example.monetization

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface RewardedAdUiState {
    data object Idle : RewardedAdUiState
    data object Loading : RewardedAdUiState
    data object Ready : RewardedAdUiState
    data class Unavailable(val reason: String) : RewardedAdUiState
}

/**
 * Ad-free v1.0.0 stub for rewarded video ads.
 * AdMob SDK initialization and ad requests are intentionally disabled for initial store launch
 * and will be re-enabled in v1.1 with live production AdMob credentials.
 */
@Suppress("UNUSED_PARAMETER")
class VeeryaRewardedAdManager(context: Context) {

    companion object {
        const val ADS_ENABLED = false
        const val REWARDED_AD_UNIT_ID = ""
        const val BONUS_SMART_USES_PER_VIDEO = 2
    }

    private val _adState = MutableStateFlow<RewardedAdUiState>(RewardedAdUiState.Idle)
    val adState: StateFlow<RewardedAdUiState> = _adState.asStateFlow()

    fun initialize() {
        // No-op for ad-free v1.0.0 launch.
    }

    fun initializeAndPreload() {
        // No-op for ad-free v1.0.0 launch.
    }

    fun loadRewardedAd() {
        // No-op for ad-free v1.0.0 launch.
    }

    fun preload() {
        // No-op for ad-free v1.0.0 launch.
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: (bonusUses: Int) -> Unit,
        onMessage: (String) -> Unit
    ) {
        // No-op for ad-free v1.0.0 launch; never requests or displays test ads.
    }
}
