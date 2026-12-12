package com.dramix.app

import com.dramix.app.core.util.Format
import com.dramix.app.core.util.Validators
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Locale

class ValidatorsTest {
    @Test fun usernames() {
        assertThat(Validators.isUsername("drama.queen_1")).isTrue()
        assertThat(Validators.isUsername("ab")).isFalse()
        assertThat(Validators.isUsername("Upper")).isFalse()
        assertThat(Validators.isUsername("a".repeat(25))).isFalse()
        assertThat(Validators.normalizeUsername("  Ayşe Yılmaz! ")).isEqualTo("ayseyilmaz")
        assertThat(Validators.normalizeUsername("ÇAĞRI_Öztürk.tv")).isEqualTo("cagri_ozturk.tv")
        assertThat(Validators.normalizeUsername("José")).isEqualTo("jose")
    }

    @Test fun emails() {
        assertThat(Validators.isEmail("user@example.com")).isTrue()
        assertThat(Validators.isEmail(" user@example.com ")).isTrue()
        assertThat(Validators.isEmail("user@")).isFalse()
    }

    @Test fun passwords() {
        assertThat(Validators.isStrongPassword("abcdefg1")).isTrue()
        assertThat(Validators.isStrongPassword("abcdefgh")).isFalse()
        assertThat(Validators.isStrongPassword("1234567")).isFalse()
    }

    @Test fun titles() {
        assertThat(Validators.isSeriesTitle("A")).isFalse()
        assertThat(Validators.isSeriesTitle("Gece Yarısı")).isTrue()
        assertThat(Validators.isEpisodeTitle("   ")).isFalse()
    }

    @Test fun compactCounts() {
        assertThat(Format.compactCount(950, Locale.US)).isEqualTo("950")
        assertThat(Format.compactCount(1_000, Locale.US)).isEqualTo("1K")
        assertThat(Format.compactCount(1_250, Locale.US)).isEqualTo("1.3K")
        assertThat(Format.compactCount(3_400_000, Locale.US)).isEqualTo("3.4M")
        assertThat(Format.compactCount(2_000_000, Locale("tr"))).isEqualTo("2M")
    }

    @Test fun durations() {
        assertThat(Format.duration(65)).isEqualTo("1:05")
        assertThat(Format.duration(180)).isEqualTo("3:00")
    }
}
