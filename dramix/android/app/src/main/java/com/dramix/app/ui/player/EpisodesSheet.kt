package com.dramix.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dramix.app.R
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.Series

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodesSheet(
    series: Series?,
    episodes: List<Episode>,
    currentIndex: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = DramixColors.Surface) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Text(series?.title.orEmpty(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                pluralStringResource(R.plurals.episodes_count, episodes.size, episodes.size), style = MaterialTheme.typography.labelMedium,
                color = DramixColors.TextSecondary, modifier = Modifier.padding(horizontal = 20.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(56.dp),
                contentPadding = PaddingValues(20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(episodes, key = { _, e -> e.id }) { index, ep ->
                    val current = index == currentIndex
                    Box(
                        Modifier.aspectRatio(1f).clip(MaterialTheme.shapes.small)
                            .background(if (current) DramixColors.Accent else DramixColors.SurfaceHigh)
                            .border(1.dp, if (current) DramixColors.Accent else DramixColors.Outline, MaterialTheme.shapes.small)
                            .clickable { onPick(index) },
                        contentAlignment = Alignment.Center,
                    ) { Text(ep.number.toString(), style = MaterialTheme.typography.titleMedium) }
                }
            }
        }
    }
}
