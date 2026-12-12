package com.dramix.app.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.foundation.layout.padding
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.designsystem.theme.DramixTheme
import com.dramix.app.data.model.Category
import com.dramix.app.data.model.CreatorStats
import com.dramix.app.data.model.CreatorSummary
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.EpisodeRef
import com.dramix.app.data.model.Profile
import com.dramix.app.data.model.ReviewStatus
import com.dramix.app.data.model.Series
import com.dramix.app.data.model.UploadStatus
import com.dramix.app.data.model.WatchHistoryItem
import com.dramix.app.ui.auth.AuthUiState
import com.dramix.app.ui.auth.LoginContent
import com.dramix.app.ui.home.HomeContent
import com.dramix.app.ui.home.HomeState
import com.dramix.app.ui.navigation.DramixBottomBar
import com.dramix.app.ui.navigation.Routes
import com.dramix.app.ui.profile.ProfileContent
import com.dramix.app.ui.profile.ProfileState
import com.dramix.app.ui.series.SeriesContent
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

/**
 * Renders real app screens with SAMPLE data so the UI can be reviewed without a backend.
 * Sample data lives only in this test source set; it is never part of the app.
 * Record with: ./gradlew :app:recordPaparazziDebug  (PNGs land in app/src/test/snapshots/images)
 */
class ScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(locale = "tr"),
        theme = "android:Theme.Material.NoActionBar",
        maxPercentDifference = 0.1,
    )

    @Test fun login() = shot {
        LoginContent(AuthUiState(email = "ayse@ornek.com", password = "gizli123"), {}, {}, {}, {}, {})
    }

    @Test fun home() = shot {
        Scaffold(
            containerColor = DramixColors.Black,
            bottomBar = { DramixBottomBar(Routes.HOME, unread = 3, onSelect = {}) },
        ) { pad ->
            Box(Modifier.padding(bottom = pad.calculateBottomPadding())) {
                HomeContent(
                    HomeState(
                        loading = false,
                        hero = Sample.series.take(3),
                        continueWatching = listOf(
                            WatchHistoryItem("e2", Sample.series[1].id, positionMs = 61_000, series = Sample.series[1], episode = EpisodeRef("e2", 2, "Sessiz Tanık", 140)),
                            WatchHistoryItem("e5", Sample.series[3].id, positionMs = 20_000, series = Sample.series[3], episode = EpisodeRef("e5", 5, "Kırık Ayna", 120)),
                        ),
                        recommended = Sample.series.shuffled(Random(1)),
                        popular = Sample.series,
                        newest = Sample.series.reversed(),
                        mostViewed = Sample.series.shuffled(Random(7)),
                    ),
                    {}, {}, {}, { _, _ -> }, {}, {}, {},
                )
            }
        }
    }

    @Test fun seriesDetail() = shot {
        val s = Sample.series[0]
        SeriesContent(
            series = s,
            episodes = Sample.episodes(s.id),
            saved = true,
            isOwner = false,
            resumeEpisodeId = "ep3",
            onPlay = { _, _ -> }, onSave = {}, onCreator = {}, onManage = {}, onReport = {},
        )
    }

    @Test fun creatorProfile() = shot {
        Scaffold(
            containerColor = DramixColors.Black,
            bottomBar = { DramixBottomBar(Routes.HOME, unread = 0, onSelect = {}) },
        ) { pad ->
            Box(Modifier.padding(bottom = pad.calculateBottomPadding())) {
                ProfileContent(
                    ProfileState(
                        loading = false,
                        profile = Profile(
                            id = "u1", username = "gece.yapim", displayName = "Gece Yapım",
                            bio = "Yapay zekâ ile kısa diziler üretiyorum. Her cuma yeni bölüm.",
                            followersCount = 48_200, followingCount = 112,
                        ),
                        stats = CreatorStats(seriesCount = 6, totalViews = 2_400_000, totalLikes = 318_000),
                        series = Sample.series,
                        isMe = false,
                        following = false,
                    ),
                    onBack = {}, onSeries = {}, onEdit = {}, onSettings = {}, onSaved = {}, onHistory = {},
                    onFollows = { _, _ -> }, onReport = {}, onToggleFollow = {}, onRetry = {},
                )
            }
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun shot(content: @Composable () -> Unit) = paparazzi.snapshot {
        val covers = AsyncImagePreviewHandler { request ->
            Covers.forUrl(request.data?.toString() ?: "").asImage()
        }
        CompositionLocalProvider(LocalInspectionMode provides true, LocalAsyncImagePreviewHandler provides covers) {
            DramixTheme {
                Box(Modifier.fillMaxSize().background(DramixColors.Black)) { content() }
            }
        }
    }
}

private object Sample {
    private val creator = CreatorSummary("u1", "gece.yapim", "Gece Yapım")
    private fun s(i: Int, title: String, desc: String, cat: Category, views: Long, eps: Int) = Series(
        id = "s$i", creatorId = "u1", title = title, description = desc, coverUrl = "cover://$i",
        category = cat, status = ReviewStatus.APPROVED, viewsCount = views, likesCount = views / 9,
        episodesCount = eps, aiGenerated = true, creator = creator,
    )

    val series = listOf(
        s(0, "Yalı'daki Sır", "Boğaz'daki eski bir yalıya taşınan genç mimar, duvarların ardında yüz yıllık bir aşk mektubu bulur.", Category.ROMANCE, 1_240_000, 12),
        s(1, "Son Tanık", "Bir cinayetin tek tanığı, ifadesini vermeden önce kendi geçmişiyle yüzleşmek zorunda.", Category.THRILLER, 860_000, 8),
        s(2, "Kızıl Ay", "Kızıl ayın doğduğu gece, unutulmuş bir köyde kapılar yeniden açılır.", Category.HORROR, 540_000, 10),
        s(3, "Gölge Ordusu", "Neon şehirde, kaybolan kardeşini arayan bir kurye yeraltı çetelerine karşı tek başına.", Category.ACTION, 2_100_000, 15),
        s(4, "Yıldız Tozu", "Gökyüzünden düşen bir kız ve onu saklayan bir saatçi.", Category.FANTASY, 330_000, 6),
        s(5, "Miras", "Babasının ölümünden sonra aile şirketine dönen kız, kimseye güvenemez.", Category.DRAMA, 970_000, 20),
    )

    fun episodes(seriesId: String) = listOf("Mektup", "Eski Fotoğraf", "Gizli Oda", "Fırtına Gecesi", "İtiraf", "Veda").mapIndexed { i, t ->
        Episode(
            id = "ep${i + 1}", seriesId = seriesId, number = i + 1, title = t, status = ReviewStatus.APPROVED,
            uploadStatus = UploadStatus.UPLOADED, durationSec = 95 + i * 13, viewsCount = 120_000L - i * 14_000, likesCount = 9_000L - i * 800,
        )
    }
}

/** Procedurally drawn "cinematic" placeholder covers, one palette per sample series. */
private object Covers {
    private val palettes = listOf(
        intArrayOf(0xFF3A0B1E.toInt(), 0xFFB23A55.toInt(), 0xFFFFC56E.toInt()),
        intArrayOf(0xFF05121F.toInt(), 0xFF1F4E6B.toInt(), 0xFF9AD0E8.toInt()),
        intArrayOf(0xFF120404.toInt(), 0xFF7A0E0E.toInt(), 0xFFFF4A3A.toInt()),
        intArrayOf(0xFF0B0620.toInt(), 0xFF5B1F8F.toInt(), 0xFF22E5FF.toInt()),
        intArrayOf(0xFF08142A.toInt(), 0xFF2E3F8F.toInt(), 0xFFF5E6A8.toInt()),
        intArrayOf(0xFF151010.toInt(), 0xFF5A3A28.toInt(), 0xFFE8B07A.toInt()),
    )
    private val cache = HashMap<String, Bitmap>()

    fun forUrl(url: String): Bitmap = cache.getOrPut(url) {
        val idx = url.substringAfterLast('/').toIntOrNull() ?: 0
        draw(palettes[idx % palettes.size], Random(idx * 31 + 7))
    }

    private fun draw(c: IntArray, rnd: Random): Bitmap {
        val w = 600; val h = 900
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(c[0], c[1], c[0]), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        // glowing moon / sun
        val cx = w * (0.3f + rnd.nextFloat() * 0.4f); val cy = h * (0.25f + rnd.nextFloat() * 0.15f); val r = w * 0.22f
        p.shader = RadialGradient(cx, cy, r * 2.4f, intArrayOf(c[2] and 0x66FFFFFF, 0x00000000), null, Shader.TileMode.CLAMP)
        cv.drawCircle(cx, cy, r * 2.4f, p)
        p.shader = RadialGradient(cx, cy - r * 0.3f, r, intArrayOf(c[2], c[1]), null, Shader.TileMode.CLAMP)
        cv.drawCircle(cx, cy, r, p)
        p.shader = null
        // skyline silhouette
        p.color = 0xFF050507.toInt()
        var x = 0f
        val base = h * 0.68f
        while (x < w) {
            val bw = 30f + rnd.nextFloat() * 70f
            val bh = 60f + rnd.nextFloat() * 220f
            cv.drawRect(x, base - bh, x + bw, h.toFloat(), p)
            x += bw + rnd.nextFloat() * 6f
        }
        // lit windows
        p.color = c[2] and 0xAAFFFFFF.toInt()
        repeat(70) {
            val wx = rnd.nextFloat() * w; val wy = base - rnd.nextFloat() * 220f
            cv.drawRect(wx, wy, wx + 5f, wy + 8f, p)
        }
        // two figures
        p.color = 0xFF000000.toInt()
        val fx = w * 0.42f
        cv.drawCircle(fx, base - 6f, 16f, p); cv.drawRect(fx - 18f, base + 10f, fx + 18f, base + 120f, p)
        cv.drawCircle(fx + 70f, base, 15f, p); cv.drawRect(fx + 53f, base + 15f, fx + 87f, base + 120f, p)
        // ground + vignette
        cv.drawRect(0f, base + 110f, w.toFloat(), h.toFloat(), p)
        p.shader = RadialGradient(w / 2f, h / 2f, h * 0.75f, intArrayOf(0x00000000, 0xCC000000.toInt()), null, Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }
}
