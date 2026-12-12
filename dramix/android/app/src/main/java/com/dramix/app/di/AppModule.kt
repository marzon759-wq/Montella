package com.dramix.app.di

import com.dramix.app.core.config.AppConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Scope that outlives screens, for work that must finish (e.g. saving the last playback position). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideSupabase(json: Json): SupabaseClient = createSupabaseClient(
        // Placeholder values keep the app launchable before local.properties is filled in;
        // AppConfig.isConfigured then routes to the setup screen instead of making requests.
        supabaseUrl = AppConfig.supabaseUrl.ifBlank { "https://not-configured.supabase.co" },
        supabaseKey = AppConfig.supabaseAnonKey.ifBlank { "not-configured" },
    ) {
        defaultSerializer = KotlinXSerializer(json)
        install(Auth) {
            flowType = FlowType.PKCE
            scheme = AppConfig.AUTH_REDIRECT_SCHEME
            host = AppConfig.AUTH_REDIRECT_HOST
            alwaysAutoRefresh = true
            autoLoadFromStorage = true
        }
        install(Postgrest)
        install(Functions)
        install(Storage)
    }

    /** Shared HTTP client for images, video streaming and direct-to-R2 uploads. */
    @Provides
    @Singleton
    fun provideOkHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
}
