package com.epeius.app.ui.screen.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TunnelHeroBadge(
    progressProvider: () -> Float,
    rotationProvider: () -> Float,
    scaleProvider: () -> Float,
    containerColorProvider: () -> Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    val morph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided) }

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                val s = scaleProvider()
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val path = Path()
                    val matrix = Matrix()
                    onDrawBehind {
                        path.rewind()
                        morph.toPath(progress = progressProvider(), path = path)
                        matrix.reset()
                        matrix.scale(size.width, size.height)
                        path.transform(matrix)
                        path.translate(size.center - path.getBounds().center)
                        rotate(degrees = rotationProvider(), pivot = size.center) {
                            drawPath(path = path, color = containerColorProvider())
                        }
                    }
                }
        )
        Icon(
            imageVector = Icons.Rounded.PowerSettingsNew,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
    }
}
