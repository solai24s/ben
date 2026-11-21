package com.example.ben.ui.common

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable

/**
 * The strip at the top of the screen where the (hidden) status bar would be: the page starts
 * below it, and it's painted in the colour of the page's top edge. As tall as the status bar
 * or the camera cutout, whichever is taller.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun topStripInsets(): WindowInsets =
    WindowInsets.statusBarsIgnoringVisibility
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top)
