package com.dramix.app

import com.dramix.app.data.upload.VideoInfo
import com.dramix.app.data.upload.VideoIssue
import com.dramix.app.data.upload.VideoRules
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class VideoRulesTest {
    private val ok = VideoInfo("video/mp4", 80L * 1024 * 1024, 95_000, 1080, 1920)

    @Test fun `valid vertical mp4 passes`() = assertThat(VideoRules.validate(ok)).isNull()
    @Test fun `mov is accepted`() = assertThat(VideoRules.validate(ok.copy(mimeType = "video/quicktime"))).isNull()
    @Test fun `other formats are rejected`() = assertThat(VideoRules.validate(ok.copy(mimeType = "video/webm"))).isEqualTo(VideoIssue.FORMAT)
    @Test fun `under one minute is too short`() = assertThat(VideoRules.validate(ok.copy(durationMs = 59_000))).isEqualTo(VideoIssue.TOO_SHORT)
    @Test fun `exactly one and three minutes pass`() {
        assertThat(VideoRules.validate(ok.copy(durationMs = 60_000))).isNull()
        assertThat(VideoRules.validate(ok.copy(durationMs = 180_000))).isNull()
    }
    @Test fun `encoder rounding slack is tolerated`() = assertThat(VideoRules.validate(ok.copy(durationMs = 59_700))).isNull()
    @Test fun `over three minutes is too long`() = assertThat(VideoRules.validate(ok.copy(durationMs = 181_000))).isEqualTo(VideoIssue.TOO_LONG)
    @Test fun `landscape is rejected`() = assertThat(VideoRules.validate(ok.copy(width = 1920, height = 1080))).isEqualTo(VideoIssue.NOT_VERTICAL)
    @Test fun `square and 3-4 are rejected`() {
        assertThat(VideoRules.validate(ok.copy(width = 1080, height = 1080))).isEqualTo(VideoIssue.NOT_VERTICAL)
        assertThat(VideoRules.validate(ok.copy(width = 1080, height = 1440))).isEqualTo(VideoIssue.NOT_VERTICAL)
    }
    @Test fun `common 9-16 resolutions pass`() {
        listOf(720 to 1280, 1080 to 1920, 1440 to 2560, 2160 to 3840, 576 to 1024).forEach { (w, h) ->
            assertThat(VideoRules.validate(ok.copy(width = w, height = h))).isNull()
        }
    }
    @Test fun `over 1 GB is rejected`() = assertThat(VideoRules.validate(ok.copy(sizeBytes = VideoRules.MAX_SIZE_BYTES + 1))).isEqualTo(VideoIssue.TOO_LARGE)
    @Test fun `missing metadata is unreadable`() = assertThat(VideoRules.validate(ok.copy(width = 0))).isEqualTo(VideoIssue.UNREADABLE)
    @Test fun `server duration is clamped`() {
        assertThat(VideoRules.serverDurationSec(59_700)).isEqualTo(60)
        assertThat(VideoRules.serverDurationSec(95_400)).isEqualTo(95)
        assertThat(VideoRules.serverDurationSec(180_400)).isEqualTo(180)
    }
    @Test fun `mime from file name`() {
        assertThat(VideoRules.mimeFromName("Ep1.MOV")).isEqualTo("video/quicktime")
        assertThat(VideoRules.mimeFromName("ep.mp4")).isEqualTo("video/mp4")
        assertThat(VideoRules.mimeFromName("ep.avi")).isNull()
    }
}
