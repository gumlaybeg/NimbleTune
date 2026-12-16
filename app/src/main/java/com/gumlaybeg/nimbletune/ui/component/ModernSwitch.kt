package com.gumlaybeg.nimbletune.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelSwitch

@Composable
fun ModernSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FresnelSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}