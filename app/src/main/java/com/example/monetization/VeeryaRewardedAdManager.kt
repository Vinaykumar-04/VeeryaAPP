package com.example.monetization

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "VeeryaRewardedAdManager"

sealed interface RewardedAdUiState {
    data object Idle : RewardedAdUiState
    data object Loading : RewardedAdUiState
    data object Ready : RewardedAdUiState
    data class Unavailable(val reason: String) : RewardedAdUiState
}

class VeeryaRewardedAdManager(context: Context) {

    companion object {
        // Official Google AdMob test Rewarded Video unit ID.
        // Replace with your live AdMob Rewarded Ad Unit ID before Play Store release.
        const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
        const val BONUS_SMART_USES_PER_VIDEO = 2
    }

    private val appContext = context.applicationContext
    private val _adState = MutableStateFlow<RewardedAdUiState>(RewardedAdUiState.Idle)
    val adState: StateFlow<RewardedAdUiState> = _adState.asStateFlow()

    private var loadedRewardedAd: RewardedAd? = null
    private var initialized = false

    fun initializeAndPreload() {
        if (!initialized) {
            initialized = true
            try {
                MobileAds.initialize(appContext) {
                    preload()
                }
            } catch (e: Exception) {
                Log.w(TAG, "MobileAds init skipped: ${e.message}")
                _adState.value = RewardedAdUiState.Unavailable("Video ads unavailable on this device.")
            }
        } else if (loadedRewardedAd == null && _adState.value !is RewardedAdUiState.Loading) {
            preload()
        }
    }

    fun preload() {
        if (loadedRewardedAd != null) {
            _adState.value = RewardedAdUiState.Ready
            return
        }
        if (_adState.value is RewardedAdUiState.Loading) return
        _adState.value = RewardedAdUiState.Loading
        try {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                REWARDED_AD_UNIT_ID,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(rewardedAd: RewardedAd) {
                        loadedRewardedAd = rewardedAd
                        _adState.value = RewardedAdUiState.Ready
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        Log.w(TAG, "Rewarded ad failed to load: ${loadAdError.message}")
                        loadedRewardedAd = null
                        _adState.value = RewardedAdUiState.Unavailable(
                            "No video available right now. Check connection and try again."
                        )
                    }
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Rewarded ad load exception: ${e.message}")
            loadedRewardedAd = null
            _adState.value = RewardedAdUiState.Unavailable("Video ad service unavailable.")
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: (bonusUses: Int) -> Unit,
        onMessage: (String) -> Unit
    ) {
        val ad = loadedRewardedAd
        if (ad == null) {
            preload()
            onMessage("Loading short video... Tap again in a moment.")
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loadedRewardedAd = null
                _adState.value = RewardedAdUiState.Idle
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loadedRewardedAd = null
                _adState.value = RewardedAdUiState.Unavailable("Couldn't play video right now.")
                onMessage("Couldn't play video right now. Please try again.")
                preload()
            }
        }

        loadedRewardedAd = null
        ad.show(activity) {
            onRewardEarned(BONUS_SMART_USES_PER_VIDEO)
        }
    }
}
