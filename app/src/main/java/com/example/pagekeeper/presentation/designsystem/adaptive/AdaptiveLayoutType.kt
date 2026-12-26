package com.example.pagekeeper.presentation.designsystem.adaptive

import androidx.window.core.layout.WindowSizeClass

enum class AdaptiveLayoutType {
    COMPACT,
    WIDE,
    ;

    val isWide: Boolean
        get() = this == WIDE

    companion object {
        fun from(windowSizeClass: WindowSizeClass): AdaptiveLayoutType =
            if (windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)) {
                WIDE
            } else {
                COMPACT
            }
    }
}
