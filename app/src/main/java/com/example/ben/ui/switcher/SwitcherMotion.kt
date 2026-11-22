package com.example.ben.ui.switcher

import androidx.compose.animation.core.SpringSpec
import com.example.ben.ui.theme.BenMotion

/**
 * Every spring in the tab switcher, in one place. No bounce (Arc's style, owner's choice).
 * Their pace follows Ben's global speed ([BenMotion.speed]); the values here are the Smooth
 * level. The zoom then runs at stiffness ~540 (Relaxed), 900 (Smooth) or ~1530 (Snappy, about
 * Arc's own 1500).
 *
 * To bring Ben's earlier bounce back, add a dampingRatio below 1 (it used 0.85 for the zoom
 * and snap, 0.7 for the spring-back).
 */
object SwitcherMotion {
    /** Zooming between the carousel and the page (both ways). */
    val Zoom: SpringSpec<Float> = BenMotion.spring(stiffness = 900f)

    /** The carousel settling a card in the centre after a fling (Arc: 400). */
    val Snap: SpringSpec<Float> = BenMotion.spring(stiffness = 400f)

    /** A swiped card going back into place. */
    val SpringBack: SpringSpec<Float> = BenMotion.spring(stiffness = 900f)

    /** A thrown card leaving upwards, and its slot closing. */
    val Throw: SpringSpec<Float> = BenMotion.spring(stiffness = 900f)
}
