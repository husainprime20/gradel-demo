package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.digitalink.Ink

data class DrawingStroke(
    val points: List<Offset>,
    val inkPoints: List<Ink.Point>
)

@Composable
fun DrawingCanvas(
    modifier: Modifier = Modifier,
    onInkChanged: (Ink) -> Unit,
    onStrokeStarted: () -> Unit,
    onStrokeEnded: () -> Unit,
    clearTrigger: Int = 0
) {
    val haptic = LocalHapticFeedback.current
    val strokes = remember { mutableStateListOf<DrawingStroke>() }
    val currentPoints = remember { mutableStateListOf<Offset>() }
    val currentInkPoints = remember { mutableStateListOf<Ink.Point>() }

    androidx.compose.runtime.LaunchedEffect(clearTrigger) {
        if (clearTrigger > 0) {
            strokes.clear()
            currentPoints.clear()
            currentInkPoints.clear()
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        onStrokeStarted()
                        // Clear previous strokes if new one starts after a delay? 
                        // Or just let them accumulate until end.
                        currentPoints.add(offset)
                        currentInkPoints.add(
                            Ink.Point.create(offset.x, offset.y, System.currentTimeMillis())
                        )
                    },
                    onDragEnd = {
                        val newStroke = DrawingStroke(
                            points = currentPoints.toList(),
                            inkPoints = currentInkPoints.toList()
                        )
                        strokes.add(newStroke)
                        
                        // Notify haptic
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        
                        // Build Ink object
                        val inkBuilder = Ink.builder()
                        strokes.forEach { stroke ->
                            val strokeBuilder = Ink.Stroke.builder()
                            stroke.inkPoints.forEach { pt -> strokeBuilder.addPoint(pt) }
                            inkBuilder.addStroke(strokeBuilder.build())
                        }
                        onInkChanged(inkBuilder.build())
                        
                        currentPoints.clear()
                        currentInkPoints.clear()
                        onStrokeEnded()
                    },
                    onDragCancel = {
                        currentPoints.clear()
                        currentInkPoints.clear()
                        onStrokeEnded()
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val newPoint = change.position
                        currentPoints.add(newPoint)
                        currentInkPoints.add(
                            Ink.Point.create(newPoint.x, newPoint.y, System.currentTimeMillis())
                        )
                    }
                )
            }
    ) {
        // We no longer draw the finished strokes as per user request ("show that number only below and not in the canvas")
        
        // Draw current stroke (visual feedback while writing)
        if (currentPoints.size > 1) {
            val path = Path().apply {
                moveTo(currentPoints[0].x, currentPoints[0].y)
                for (i in 1 until currentPoints.size) {
                    lineTo(currentPoints[i].x, currentPoints[i].y)
                }
            }
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.8f),
                style = Stroke(
                    width = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
