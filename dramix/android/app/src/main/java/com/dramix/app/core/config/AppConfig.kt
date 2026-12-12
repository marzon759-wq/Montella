package com.dramix.app.core.config

import com.dramix.app.BuildConfig

object AppConfig {
    val supabaseUrl: String = BuildConfig.SUPABASE_URL
    val supabaseAnonKey: String = BuildConfig.SUPABASE_ANON_KEY
    val shareBaseUrl: String = BuildConfig.SHARE_BASE_URL.trimEnd('/')
    val privacyPolicyUrl: String = BuildConfig.PRIVACY_POLICY_URL
    val termsUrl: String = BuildConfig.TERMS_URL

    /** False when local.properties has not been filled in; the app then shows a setup screen. */
    val isConfigured: Boolean
        get() = supabaseUrl.startsWith("https://") && supabaseAnonKey.isNotBlank()

    const val AUTH_REDIRECT_SCHEME = "dramix"
    const val AUTH_REDIRECT_HOST = "auth-callback"

    fun seriesShareUrl(seriesId: String) = "$shareBaseUrl/series/$seriesId"
}
