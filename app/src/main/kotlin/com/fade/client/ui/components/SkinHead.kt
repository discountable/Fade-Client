package com.fade.client.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.fade.client.data.Skin
import com.fade.client.data.SkinRepository
import kotlin.math.roundToInt

private class Face(val rows: List<String>, val palette: Map<Char, Color>)

private val rows8 = listOf(
    "HHHHHHHH",
    "HHHHHHHH",
    "HSSSSSSH",
    "SSSSSSSS",
    "SWPSSPWS",
    "SSSDDSSS",
    "SMMDDMMS",
    "SSMMMMSS"
)

private val SteveFace = Face(
    rows8,
    mapOf(
        'H' to Color(0xFF4A3322), 'S' to Color(0xFFC08A67), 'D' to Color(0xFFA06A4B),
        'W' to Color.White, 'P' to Color(0xFF3A3A8F), 'M' to Color(0xFF7B4F36)
    )
)

private val AlexFace = Face(
    rows8,
    mapOf(
        'H' to Color(0xFFC9722A), 'S' to Color(0xFFE8B896), 'D' to Color(0xFFD09A78),
        'W' to Color.White, 'P' to Color(0xFF3B7D3B), 'M' to Color(0xFFB5654B)
    )
)

/** Only the head of the skin. Steve and Alex are drawn in-app; players are downloaded (Steve while loading or on error). */
@Composable
fun SkinHead(skin: String, size: Dp, modifier: Modifier = Modifier, corner: Dp = size / 6) {
    val ctx = LocalContext.current.applicationContext
    val remote by produceState<ImageBitmap?>(null, skin) {
        value = null
        if (Skin.isPlayer(skin)) value = SkinRepository.head(ctx, skin.removePrefix("@"))
    }
    Canvas(modifier.size(size).clip(RoundedCornerShape(corner))) {
        val img = remote
        if (img != null) {
            drawImage(
                img,
                dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()),
                filterQuality = FilterQuality.None
            )
        } else {
            drawFace(if (skin == "alex") AlexFace else SteveFace)
        }
    }
}

private fun DrawScope.drawFace(face: Face) {
    val cell = size.width / 8f
    face.rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, c ->
            drawRect(face.palette.getValue(c), Offset(x * cell, y * cell), Size(cell + 0.6f, cell + 0.6f))
        }
    }
}
