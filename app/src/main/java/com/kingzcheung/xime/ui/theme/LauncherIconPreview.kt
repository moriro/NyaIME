package com.kingzcheung.xime.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

@Composable
internal fun LauncherIconPreview(
    preset: NyaIconPreset,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(preset.previewRes),
        contentDescription = preset.title,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(12.dp)),
    )
}
