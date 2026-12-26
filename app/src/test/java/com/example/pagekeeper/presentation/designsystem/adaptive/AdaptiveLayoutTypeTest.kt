package com.example.pagekeeper.presentation.designsystem.adaptive

import androidx.window.core.layout.WindowSizeClass
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AdaptiveLayoutTypeTest {

    @Test
    fun from_belowExpandedBreakpoint_returnsCompact() {
        val compactWidths = listOf(360, 412, 600, 839)

        compactWidths.forEach { widthDp ->
            val layout = AdaptiveLayoutType.from(WindowSizeClass(minWidthDp = widthDp, minHeightDp = 800))
            assertThat(layout).isEqualTo(AdaptiveLayoutType.COMPACT)
            assertThat(layout.isWide).isFalse()
        }
    }

    @Test
    fun from_atOrAboveExpandedBreakpoint_returnsWide() {
        val wideWidths = listOf(840, 1024, 1280)

        wideWidths.forEach { widthDp ->
            val layout = AdaptiveLayoutType.from(WindowSizeClass(minWidthDp = widthDp, minHeightDp = 600))
            assertThat(layout).isEqualTo(AdaptiveLayoutType.WIDE)
            assertThat(layout.isWide).isTrue()
        }
    }
}
