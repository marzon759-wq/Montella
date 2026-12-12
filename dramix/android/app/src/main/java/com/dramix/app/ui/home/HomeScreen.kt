package com.dramix.app.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.dramix.app.R
import com.dramix.app.core.designsystem.components.EmptyState
import com.dramix.app.core.designsystem.components.ErrorState
import com.dramix.app.core.designsystem.components.PillButton
import com.dramix.app.core.designsystem.components.PosterCard
import com.dramix.app.core.designsystem.components.PosterPlaceholder
import com.dramix.app.core.designsystem.components.ScrimBottom
import com.dramix.app.core.designsystem.components.SectionHeader
import com.dramix.app.core.designsystem.components.shimmer
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.data.model.Category
import com.dramix.app.data.model.Series
import com.dramix.app.data.model.WatchHistoryItem
import com.dramix.app.data.repository.Feed
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

@Composable
fun HomeScreen(
    onSeries: (String) -> Unit,
    onPlay: (seriesId: String, episodeId: String?) -> Unit,
    onSearch: () -> Unit,
    onCategory: (Category) -> Unit,
    onFeed: (Feed) -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    HomeContent(s, onRetry = { vm.load() }, onRefresh = vm::refresh, onSeries, onPlay, onSearch, onCategory, onFeed)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeContent(
    s: HomeState,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onSeries: (String) -> Unit,
    onPlay: (seriesId: String, episodeId: String?) -> Unit,
    onSearch: () -> Unit,
    onCategory: (Category) -> Unit,
    onFeed: (Feed) -> Unit,
) {
    when {
        s.loading -> HomeSkeleton()
        s.error != null && s.isEmpty -> ErrorState(s.error, onRetry = onRetry, modifier = Modifier.statusBarsPadding())
        else -> PullToRefreshBox(isRefreshing = s.refreshing, onRefresh = onRefresh) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item(key = "hero") {
                    Box {
                        if (s.hero.isNotEmpty()) HeroPager(s.hero, onSeries, onPlay) else Spacer(Modifier.statusBarsPadding().height(64.dp))
                        HomeTopBar(onSearch)
                    }
                }
                item(key = "categories") { CategoryChips(onCategory) }
                if (s.isEmpty) {
                    item(key = "empty") {
                        EmptyState(
                            Icons.Outlined.Theaters,
                            stringResource(R.string.home_empty_title),
                            stringResource(R.string.home_empty_message),
                            Modifier.height(320.dp),
                        )
                    }
                }
                if (s.continueWatching.isNotEmpty()) {
                    item(key = "continue") {
                        SectionHeader(stringResource(R.string.home_continue_watching))
                        ContinueRow(s.continueWatching, onPlay)
                    }
                }
                if (s.recommended.isNotEmpty()) {
                    item(key = "rec") { SeriesRow(stringResource(R.string.home_for_you), s.recommended, onSeries) }
                }
                if (s.popular.isNotEmpty()) {
                    item(key = "pop") { SeriesRow(stringResource(R.string.home_trending), s.popular, onSeries, ranked = true) { onFeed(Feed.POPULAR) } }
                }
                if (s.newest.isNotEmpty()) {
                    item(key = "new") { SeriesRow(stringResource(R.string.home_new_releases), s.newest, onSeries) { onFeed(Feed.NEW) } }
                }
                if (s.mostViewed.isNotEmpty()) {
                    item(key = "most") { SeriesRow(stringResource(R.string.home_most_watched), s.mostViewed, onSeries) { onFeed(Feed.MOST_VIEWED) } }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(onSearch: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 12.dp, end = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(40.dp), tint = Color.Unspecified)
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, stringResource(R.string.cd_search)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeroPager(items: List<Series>, onSeries: (String) -> Unit, onPlay: (String, String?) -> Unit) {
    val pager = rememberPagerState { items.size }
    LaunchedEffect(pager, items.size) {
        while (items.size > 1) {
            delay(6_000)
            pager.animateScrollToPage((pager.currentPage + 1) % items.size)
        }
    }
    HorizontalPager(pager, Modifier.fillMaxWidth().aspectRatio(0.78f)) { page ->
        val series = items[page]
        val offset = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { alpha = 1f - offset.coerceIn(0f, 1f) * 0.4f }
                .clickable { onSeries(series.id) },
        ) {
            AsyncImage(series.coverUrl, series.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(ScrimBottom))
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                Text(
                    stringResource(series.category.labelRes).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = DramixColors.Gold,
                )
                Spacer(Modifier.height(4.dp))
                Text(series.title, style = MaterialTheme.typography.displaySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (series.description.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        series.description, style = MaterialTheme.typography.bodyMedium, color = DramixColors.TextSecondary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton(stringResource(R.string.action_play), onClick = { onPlay(series.id, null) })
                    PillButton(stringResource(R.string.action_details), onClick = { onSeries(series.id) }, filled = false)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(items.size) { i ->
                        Box(
                            Modifier.height(4.dp).width(if (i == pager.currentPage) 18.dp else 6.dp).clip(CircleShape)
                                .background(if (i == pager.currentPage) DramixColors.TextPrimary else DramixColors.TextTertiary),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChips(onCategory: (Category) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(Category.entries) { c ->
            Text(
                stringResource(c.labelRes),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(DramixColors.SurfaceHigh)
                    .clickable { onCategory(c) }.padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }
    }
}

@Composable
fun SeriesRow(
    title: String,
    items: List<Series>,
    onSeries: (String) -> Unit,
    ranked: Boolean = false,
    onSeeAll: (() -> Unit)? = null,
) {
    Column(Modifier.padding(bottom = 20.dp)) {
        SectionHeader(title, onSeeAll = onSeeAll)
        Spacer(Modifier.height(4.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(items, key = { _, s -> s.id }) { i, series ->
                PosterCard(series, { onSeries(series.id) }, Modifier.width(128.dp), rank = if (ranked && i < 10) i + 1 else null)
            }
        }
    }
}

@Composable
private fun ContinueRow(items: List<WatchHistoryItem>, onPlay: (String, String?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items, key = { it.episodeId }) { h ->
            val series = h.series ?: return@items
            Column(Modifier.width(200.dp).clickable { onPlay(h.seriesId, h.episodeId) }) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(MaterialTheme.shapes.medium).background(DramixColors.SurfaceHigh)) {
                    AsyncImage(series.coverUrl, series.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(Modifier.fillMaxSize().background(ScrimBottom))
                    Icon(
                        Icons.Filled.PlayArrow, null,
                        Modifier.align(Alignment.Center).size(42.dp).background(DramixColors.Scrim, CircleShape).padding(8.dp),
                    )
                    val total = (h.episode?.durationSec ?: 0) * 1000L
                    if (total > 0) {
                        LinearProgressIndicator(
                            progress = { (h.positionMs.toFloat() / total).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).height(3.dp),
                            color = DramixColors.Accent,
                            trackColor = Color(0x55FFFFFF),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(series.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                h.episode?.let {
                    Text(
                        stringResource(R.string.episode_number_title, it.number, it.title),
                        style = MaterialTheme.typography.labelMedium, color = DramixColors.TextSecondary, maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSkeleton() {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.78f).shimmer())
        Spacer(Modifier.height(24.dp))
        repeat(2) {
            Box(Modifier.padding(horizontal = 20.dp).width(140.dp).height(18.dp).clip(RoundedCornerShape(4.dp)).shimmer())
            Spacer(Modifier.height(12.dp))
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(3) { PosterPlaceholder(Modifier.width(128.dp)) }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
