package com.gumlaybeg.nimbletune.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioSwitch

@Composable
fun ModernSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    GlasmioSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}