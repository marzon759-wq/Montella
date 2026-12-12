package com.dramix.app.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@OptIn(UnstableApi::class)
@Module
@InstallIn(SingletonComponent::class)
object PlayerModule {

    /** 400 MB LRU disk cache: replays and the pre-buffered next episode don't hit the CDN again. */
    @Provides
    @Singleton
    fun provideCache(@ApplicationContext context: Context): SimpleCache = SimpleCache(
        context.cacheDir.resolve("video_cache"),
        LeastRecentlyUsedCacheEvictor(400L * 1024 * 1024),
        StandaloneDatabaseProvider(context),
    )

    @Provides
    @Singleton
    fun provideDataSourceFactory(
        @ApplicationContext context: Context,
        cache: SimpleCache,
        okHttp: OkHttpClient,
    ): DataSource.Factory = CacheDataSource.Factory()
        .setCache(cache)
        .setUpstreamDataSourceFactory(DefaultDataSource.Factory(context, OkHttpDataSource.Factory(okHttp)))
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
}
