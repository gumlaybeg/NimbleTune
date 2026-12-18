package com.gumlaybeg.nimbletune.ui.fresnel

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gumlaybeg.nimbletune.R

/**
 * Maps Apple SF Symbol names to high-fidelity Compose Material Rounded icons.
 */
fun sfSymbolToImageVector(systemName: String): ImageVector {
    return when (systemName.lowercase().trim()) {
        "chevron.right", "chevron.forward" -> Icons.AutoMirrored.Rounded.KeyboardArrowRight
        "chevron.left", "chevron.backward" -> Icons.AutoMirrored.Rounded.KeyboardArrowLeft
        "checkmark" -> Icons.Rounded.Check
        "magnifyingglass", "search" -> Icons.Rounded.Search
        "xmark", "xmark.circle.fill", "close" -> Icons.Rounded.Close
        "trash", "trash.fill" -> Icons.Rounded.Delete
        "plus" -> Icons.Rounded.Add
        "ellipsis" -> Icons.Rounded.MoreHoriz
        "ellipsis.vertical" -> Icons.Rounded.MoreVert
        "gear", "gearshape", "gearshape.fill" -> Icons.Rounded.Settings
        "slider.horizontal.3", "tune" -> Icons.Rounded.Tune
        "music.note", "music.note.list" -> Icons.Rounded.MusicNote
        "speaker.wave.3.fill", "speaker.wave.3" -> Icons.AutoMirrored.Rounded.VolumeUp
        "speaker.wave.2.fill", "speaker.wave.2" -> Icons.AutoMirrored.Rounded.VolumeDown
        "speaker.slash.fill", "speaker.slash" -> Icons.AutoMirrored.Rounded.VolumeOff
        "speaker.fill" -> Icons.AutoMirrored.Rounded.VolumeMute
        "square.and.arrow.up", "share" -> Icons.Rounded.Share
        "sidebar.left", "sidebar.leading" -> Icons.Rounded.ViewSidebar
        "arrow.up" -> Icons.Rounded.ArrowUpward
        "arrow.down" -> Icons.Rounded.ArrowDownward
        "arrow.left" -> Icons.AutoMirrored.Rounded.ArrowBack
        "arrow.right" -> Icons.AutoMirrored.Rounded.ArrowForward
        "play.fill", "play" -> Icons.Rounded.PlayArrow
        "pause.fill", "pause" -> Icons.Rounded.Pause
        "forward.fill" -> Icons.Rounded.FastForward
        "backward.fill" -> Icons.Rounded.FastRewind
        "heart.fill" -> Icons.Rounded.Favorite
        "heart" -> Icons.Rounded.FavoriteBorder
        "list.bullet" -> Icons.AutoMirrored.Rounded.List
        "scissors", "cut" -> Icons.Rounded.ContentCut
        "document.on.document", "doc.on.doc", "copy" -> Icons.Rounded.ContentCopy
        "document.on.clipboard", "doc.on.clipboard", "paste" -> Icons.Rounded.ContentPaste
        "square.dashed", "selectall" -> Icons.Rounded.SelectAll
        "character", "autofill" -> Icons.Rounded.AutoFixHigh
        else -> Icons.Rounded.MoreHoriz
    }
}

fun sfSymbolToDrawableRes(systemName: String): Int? {
    return when (systemName.lowercase().trim()) {
        "house" -> R.drawable.home_2_linear
        "house.fill" -> R.drawable.home_2_bold_duotone
        "checklist" -> R.drawable.checklist_minimalistic_linear
        "checklist.checked", "checklist.fill" -> R.drawable.checklist_minimalistic_bold_duotone
        "checkmark.circle" -> R.drawable.check_circle_linear
        "checkmark.circle.fill" -> R.drawable.check_circle_bold_duotone
        "gear", "gearshape" -> R.drawable.settings_linear
        "gearshape.fill" -> R.drawable.settings_bold_duotone
        "magnifyingglass", "search" -> R.drawable.magnifier_linear
        "music.note" -> R.drawable.music_note_2_linear
        "music.note.list" -> R.drawable.playlist_2_linear
        "folder" -> R.drawable.folder_linear
        "folder.fill" -> R.drawable.folder_bold_duotone
        "person", "person.crop.circle" -> R.drawable.user_rounded_linear
        "person.fill", "person.crop.circle.fill" -> R.drawable.user_rounded_bold_duotone
        "waveform" -> R.drawable.soundwave_linear
        else -> null
    }
}

@Composable
fun SfIcon(
    systemName: String,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = LocalContentColor.current,
) {
    val drawableRes = sfSymbolToDrawableRes(systemName)
    if (drawableRes != null) {
        Icon(
            painter = painterResource(drawableRes),
            contentDescription = contentDescription,
            modifier = modifier.size(size),
            tint = tint,
        )
    } else {
        Icon(
            imageVector = sfSymbolToImageVector(systemName),
            contentDescription = contentDescription,
            modifier = modifier.size(size),
            tint = tint,
        )
    }
}
