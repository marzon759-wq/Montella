package com.dramix.app.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dramix.app.R
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.util.Format
import com.dramix.app.data.model.ReviewStatus
import com.dramix.app.data.model.Series

/** Cinematic 2:3 poster card used in rows and grids. */
@Composable
fun PosterCard(
    series: Series,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null,
    showStatus: Boolean = false,
) {
    Column(modifier.clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(MaterialTheme.shapes.medium).background(DramixColors.SurfaceHigh),
        ) {
            AsyncImage(
                model = series.coverUrl,
                contentDescription = series.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxWidth().height(70.dp).align(Alignment.BottomCenter).background(ScrimBottom))
            Row(
                Modifier.align(Alignment.BottomStart).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(14.dp), tint = DramixColors.TextPrimary)
                Text(Format.compactCount(series.viewsCount), style = MaterialTheme.typography.labelSmall)
            }
            if (series.episodesCount > 0) {
                Text(
                    stringResource(R.string.episodes_count_short, series.episodesCount),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                )
            }
            if (rank != null) {
                Text(
                    rank.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    color = DramixColors.Gold,
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 2.dp),
                )
            }
            if (showStatus) {
                StatusChip(series.status, Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            series.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            stringResource(series.category.labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = DramixColors.TextSecondary,
        )
    }
}

@Composable
fun PosterPlaceholder(modifier: Modifier = Modifier) {
    Column(modifier) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(MaterialTheme.shapes.medium).shimmer())
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(0.8f).height(12.dp).clip(RoundedCornerShape(4.dp)).shimmer())
    }
}

@Composable
fun StatusChip(status: ReviewStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        ReviewStatus.APPROVED -> DramixColors.Success
        ReviewStatus.PENDING -> DramixColors.Warning
        ReviewStatus.REJECTED, ReviewStatus.REMOVED -> DramixColors.Error
        ReviewStatus.DRAFT -> DramixColors.TextSecondary
    }
    Text(
        stringResource(status.labelRes),
        style = MaterialTheme.typography.labelSmall,
        color = Color.Black,
        modifier = modifier.background(color, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, onSeeAll: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (onSeeAll != null) {
            TextButton(onClick = onSeeAll) {
                Text(stringResource(R.string.action_see_all), color = DramixColors.TextSecondary)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = DramixColors.TextSecondary)
            }
        }
    }
}

@Composable
fun Avatar(url: String?, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape).background(DramixColors.SurfaceHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNullOrBlank()) {
            Icon(Icons.Outlined.Person, null, tint = DramixColors.TextSecondary, modifier = Modifier.size(size * 0.55f))
        } else {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun StatItem(value: String, label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Column(
        modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.labelMedium, color = DramixColors.TextSecondary)
    }
}

@Composable
fun HorizontalSpacer(width: Dp) = Spacer(Modifier.width(width))
