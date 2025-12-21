package com.example.map_kelompok_b_uts.ui.utils

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*================================== Responsive Utils ==================================*/

/** Configuration and composables for tablet-responsive layouts */
object ResponsiveUtils {
    val TABLET_BREAKPOINT = 600.dp
    val MAX_CONTENT_WIDTH = 600.dp
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun ResponsiveContent(
    modifier: Modifier = Modifier,
    maxWidth: Dp = ResponsiveUtils.MAX_CONTENT_WIDTH,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTablet = maxWidth > ResponsiveUtils.TABLET_BREAKPOINT
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isTablet) {
                        Modifier.widthIn(max = maxWidth)
                    } else {
                        Modifier
                    }
                )
                .align(Alignment.TopCenter)
        ) {
            content()
        }
    }
}
