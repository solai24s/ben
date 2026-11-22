package com.example.ben.ui.switcher

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/**
 * Every spring in the tab switcher, in one place. These are Arc's (owner's choice, 2026-11-22):
 * the plain default spring (no bounce, stiffness 1500) everywhere, and the carousel's snap with
 * no bounce at stiffness 400.
 *
 * To bring Ben's earlier bounce back, swap in the values in the comments.
 */
object SwitcherMotion {
    /** Zooming between the carousel and the page (both ways). Ben's bounce: spring(0.85f, 400f). */
    val Zoom: SpringSpec<Float> = spring()

    /** The carousel settling a card in the centre after a fling. Ben's bounce: spring(0.85f, 400f). */
    val Snap: SpringSpec<Float> = spring(stiffness = 400f)

    /** A swiped card going back into place. Ben's bounce: spring(0.7f, 400f). */
    val SpringBack: SpringSpec<Float> = spring()

    /** A thrown card leaving upwards, and its slot closing. */
    val Throw: SpringSpec<Float> = spring()
}
