package com.gumlaybeg.nimbletune.ui.fresnel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gumlaybeg.nimbletune.R

@DrawableRes
fun sfSymbolToDrawableRes(systemName: String): Int {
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
        "chevron.right", "chevron.forward" -> R.drawable.solar_chevron_right
        "chevron.left", "chevron.backward" -> R.drawable.solar_chevron_left
        "checkmark" -> R.drawable.solar_check
        "xmark", "xmark.circle.fill", "close" -> R.drawable.solar_close
        "trash", "trash.fill" -> R.drawable.solar_trash
        "plus" -> R.drawable.solar_add
        "ellipsis" -> R.drawable.solar_more_horiz
        "ellipsis.vertical" -> R.drawable.solar_more_vert
        "slider.horizontal.3", "tune" -> R.drawable.solar_tuning
        "speaker.wave.3.fill", "speaker.wave.3" -> R.drawable.solar_volume_up
        "speaker.wave.2.fill", "speaker.wave.2", "speaker.wave.1.fill", "speaker.wave.1" -> R.drawable.solar_volume_down
        "speaker.slash.fill", "speaker.slash" -> R.drawable.solar_volume_off
        "speaker.fill" -> R.drawable.solar_volume_mute
        "square.and.arrow.up", "share" -> R.drawable.solar_share
        "sidebar.left", "sidebar.leading" -> R.drawable.solar_sidebar
        "arrow.up" -> R.drawable.solar_arrow_up
        "arrow.down" -> R.drawable.solar_arrow_down
        "arrow.left" -> R.drawable.solar_arrow_left
        "arrow.right" -> R.drawable.solar_arrow_right
        "play.fill", "play" -> R.drawable.solar_play
        "pause.fill", "pause" -> R.drawable.solar_pause
        "forward.fill" -> R.drawable.solar_fast_forward
        "backward.fill" -> R.drawable.solar_fast_rewind
        "heart.fill" -> R.drawable.solar_heart_bold
        "heart" -> R.drawable.solar_heart_linear
        "list.bullet" -> R.drawable.solar_list
        "scissors", "cut" -> R.drawable.solar_cut
        "document.on.document", "doc.on.doc", "copy" -> R.drawable.solar_copy
        "document.on.clipboard", "doc.on.clipboard", "paste" -> R.drawable.solar_paste
        "square.dashed", "selectall" -> R.drawable.solar_select_all
        "character", "autofill" -> R.drawable.solar_magic_wand
        else -> R.drawable.solar_more_horiz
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
    Icon(
        painter = painterResource(sfSymbolToDrawableRes(systemName)),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint,
    )
}
