package com.dramix.app.monetization

import com.dramix.app.data.model.Episode
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Monetization seams. Version 1 ships with everything free and no ads, and shows no purchase
 * or ad UI. Later releases swap these bindings for real implementations:
 *  - EntitlementService -> Google Play Billing + server-verified rows in `public.entitlements`
 *    (premium membership, paid episodes, creator subscriptions).
 *  - AdPlacementService -> Google AdMob (e.g. an interstitial between episodes for free users).
 *  - Revenue share is computed server-side from `views_count` / entitlements per creator.
 */

enum class AccessDecision { ALLOWED, REQUIRES_PREMIUM, REQUIRES_PURCHASE, REQUIRES_CREATOR_SUBSCRIPTION }

interface EntitlementService {
    suspend fun canWatch(episode: Episode): AccessDecision
}

interface AdPlacementService {
    /** Whether an ad should be shown before the given episode number of a session. */
    fun shouldShowAdBefore(episodeIndexInSession: Int): Boolean
}

@Singleton
class FreeEntitlementService @Inject constructor() : EntitlementService {
    override suspend fun canWatch(episode: Episode) = AccessDecision.ALLOWED
}

@Singleton
class NoAdsPlacementService @Inject constructor() : AdPlacementService {
    override fun shouldShowAdBefore(episodeIndexInSession: Int) = false
}

@Module
@InstallIn(SingletonComponent::class)
abstract class MonetizationModule {
    @Binds abstract fun entitlements(impl: FreeEntitlementService): EntitlementService
    @Binds abstract fun ads(impl: NoAdsPlacementService): AdPlacementService
}
