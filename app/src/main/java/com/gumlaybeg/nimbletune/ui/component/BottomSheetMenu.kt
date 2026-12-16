package com.gumlaybeg.nimbletune.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet

val LocalMenuState = compositionLocalOf { MenuState() }

@Stable
class MenuState(
    isVisible: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    var isVisible by mutableStateOf(isVisible)
    var content by mutableStateOf(content)
    var dismissAction: (() -> Unit)? = null

    fun show(content: @Composable ColumnScope.() -> Unit) {
        this.content = content
        isVisible = true
    }

    fun dismiss() {
        val action = dismissAction
        if (action != null) {
            action()
        } else {
            isVisible = false
        }
    }
}

@Composable
fun BottomSheetMenu(
    modifier: Modifier = Modifier,
    state: MenuState,
    background: Color = MaterialTheme.colorScheme.surfaceContainerLow,
) {
    val focusManager = LocalFocusManager.current

    if (state.isVisible) {
        FresnelModalBottomSheet(
            onDismissRequest = { state.isVisible = false },
            containerColor = background,
            modifier = modifier,
        ) { dismissSheet ->
            DisposableEffect(state, dismissSheet) {
                state.dismissAction = dismissSheet
                onDispose {
                    state.dismissAction = null
                }
            }

            LaunchedEffect(state.isVisible, state.content) {
                focusManager.clearFocus()
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp)
            ) {
                state.content(this)
            }
        }
    }
}