// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The app's logo, the masked coin, as drawn in art/icon-master.svg and the launcher icons: an orange coin with
 * the coin symbol, wearing a domino mask. 100 × 100 viewport.
 */
internal val MaskedCoin: ImageVector by lazy {
    val white = SolidColor(Color.White)
    ImageVector.Builder(
        name = "MaskedCoin",
        defaultWidth = 72.dp,
        defaultHeight = 72.dp,
        viewportWidth = 100f,
        viewportHeight = 100f,
    ).apply {
        addPath(
            pathData = addPathNodes("M6,50a44,44 0,1 0,88 0a44,44 0,1 0,-88 0Z"),
            fill = SolidColor(Color(0xFFF7931A)),
        )
        addGroup(rotate = 14f, pivotX = 50f, pivotY = 50f)
        for ((d, width) in listOf(
            "M42,29V71" to 7f,
            "M40,29H55C62,29 66,33 66,39C66,45 62,49 55,49H40" to 7f,
            "M40,49H58C66,49 70,53 70,60C70,67 66,71 58,71H40" to 7f,
            "M46,22V29M55,22V29M46,71V78M55,71V78" to 5f,
        )) {
            addPath(
                pathData = addPathNodes(d),
                stroke = white,
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        clearGroup()
        addPath(
            pathData = addPathNodes(
                "M8,40C8,31 27,28 50,32C73,28 92,31 92,40C92,51 82,57 71,55C64,54 57,48 50,48C43,48 36,54 29,55" +
                    "C18,57 8,51 8,40ZM26,41a8,5 0,1 0,16 0a8,5 0,1 0,-16 0ZM58,41a8,5 0,1 0,16 0a8,5 0,1 0,-16 0Z",
            ),
            pathFillType = PathFillType.EvenOdd,
            fill = SolidColor(Color(0xFF1B2A5C)),
        )
    }.build()
}
