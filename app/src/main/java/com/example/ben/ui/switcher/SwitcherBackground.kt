package com.example.ben.ui.switcher

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ben.ui.common.BenGradient

/**
 * What sits behind the tab switcher's cards. The one place to change it: today it's Ben's soft
 * drawn gradient (static). The owner wants to swap in their own picture later (e.g. an
 * `Image(painterResource(R.drawable.…), contentScale = ContentScale.Crop, modifier.blur(…))`);
 * only this function needs to change. (Arc uses its own animated image here; don't copy it.)
 */
@Composable
fun SwitcherBackground(modifier: Modifier = Modifier) {
    BenGradient(modifier)
}
