package com.gumlaybeg.nimbletune.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioIconButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.ui.glasmio.glasmioInteractiveSurface
import com.gumlaybeg.nimbletune.ui.menu.SelectionMediaMetadataMenu

@Composable
fun RowScope.SelectHeader(
    selectedItems: List<MediaMetadata>,
    totalItemCount: Int,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    menuState: MenuState,
    onDismiss: () -> Unit = {},
    onRemoveFromHistory: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = GlasmioTheme.colors

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .padding(top = 2.dp, bottom = 3.dp)
            .glasmioInteractiveSurface(
                shape = CircleShape,
                enabled = false,
                fallbackColor = colors.container,
            )
            .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
    ) {
        Text(
            text = "${selectedItems.size}/${context.resources.getQuantityString(R.plurals.n_selected, totalItemCount, totalItemCount)}",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = colors.content,
            modifier = Modifier
                .weight(1f, false)
                .padding(end = 4.dp)
        )

        GlasmioIconButton(
            onClick = {
                menuState.show {
                    SelectionMediaMetadataMenu(
                        selection = selectedItems,
                        onDismiss = menuState::dismiss,
                        clearAction = onDeselectAll,
                        onRemoveFromHistory = onRemoveFromHistory
                    )
                }
            },
            size = 34.dp,
        ) {
            Icon(
                Icons.Rounded.MoreVert,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }

        val allSelected = selectedItems.size < totalItemCount

        GlasmioIconButton(
            onClick = if (allSelected) onSelectAll else onDeselectAll,
            size = 34.dp,
        ) {
            Icon(
                imageVector = if (allSelected) Icons.Rounded.SelectAll else Icons.Rounded.Deselect,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }

        GlasmioIconButton(
            onClick = onDismiss,
            size = 34.dp,
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}