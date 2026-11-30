package com.aituner.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

@Composable
internal fun GuitarHeadstock(
    selectedString: Note,
    stringTuning: Map<Note, Tuning>,
    onString: (Note) -> Unit,
) {
    val left = Note.guitar.take(3).asReversed()
    val right = Note.guitar.drop(3)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.choose_string),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        Box(Modifier.fillMaxWidth().height(178.dp)) {
            HeadstockDrawing(left.indexOf(selectedString), right.indexOf(selectedString))
            Column(Modifier.fillMaxSize()) {
                for ((leftNote, rightNote) in left.zip(right)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StringButton(leftNote, selectedString == leftNote, stringTuning[leftNote], onString)
                        StringButton(rightNote, selectedString == rightNote, stringTuning[rightNote], onString)
                    }
                }
            }
        }
    }
}

@Composable
private fun StringButton(note: Note, isSelected: Boolean, tuning: Tuning?, onString: (Note) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val (background, foreground) = when (tuning) {
        Tuning.InTune -> if (dark) Color(0xFF245C3A) to Color(0xFFC1F5CD) else Color(0xFFC3ECC6) to Color(0xFF103B20)
        Tuning.Flat -> if (dark) Color(0xFF244360) to Color(0xFFD6EAFF) else Color(0xFFD7E8FC) to Color(0xFF153D62)
        Tuning.Sharp -> if (dark) Color(0xFF62471D) to Color(0xFFFFE4B0) else Color(0xFFFFE4B4) to Color(0xFF533809)
        null -> colors.surfaceContainer to colors.onSurface
    }
    val description = stringResource(tuning?.label ?: R.string.string_unchecked)
    Button(
        onClick = { onString(note) },
        modifier = Modifier.size(width = 62.dp, height = 48.dp).semantics {
            selected = isSelected
            stateDescription = description
        },
        border = if (isSelected) BorderStroke(2.dp, colors.primary) else null,
        colors = ButtonDefaults.buttonColors(containerColor = background, contentColor = foreground),
        contentPadding = PaddingValues(horizontal = 6.dp),
    ) {
        Text(note.label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun HeadstockDrawing(selectedLeft: Int, selectedRight: Int) {
    val colors = MaterialTheme.colorScheme
    Canvas(Modifier.fillMaxSize()) {
        fun point(x: Float, y: Float) = Offset(size.width * x, size.height * y)

        // Flat, symmetrical 3+3 headstock with separate pegs and strings.
        val profile = listOf(
            point(.45f, .03f), point(.55f, .03f), point(.69f, .13f),
            point(.65f, .76f), point(.59f, .90f), point(.59f, .99f),
            point(.41f, .99f), point(.41f, .90f), point(.35f, .76f), point(.31f, .13f),
        )
        val outline = Path().apply {
            moveTo(profile.first().x, profile.first().y)
            for (vertex in profile.drop(1)) lineTo(vertex.x, vertex.y)
            close()
        }
        val metal = colors.onSurfaceVariant.copy(alpha = .55f)
        drawPath(outline, colors.surfaceContainer)
        drawPath(outline, metal, style = Stroke(width = 1.5.dp.toPx()))

        for (row in 0..2) {
            val y = (row + .5f) / 3f
            val inset = row * .021f
            for (left in listOf(true, false)) {
                val pinX = if (left) .37f + inset else .63f - inset
                val knobX = if (left) pinX - .111f else pinX + .111f
                val stringX = if (left) .485f - row * .024f else .515f + row * .024f
                val selected = row == if (left) selectedLeft else selectedRight
                val line = if (selected) colors.primary else metal
                val pin = point(pinX, y)
                val knob = point(knobX, y)
                drawLine(line, knob, pin, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(line, radius = 4.dp.toPx(), center = knob)
                drawLine(line, pin, point(stringX, .99f), strokeWidth = (if (selected) 2f else 1f).dp.toPx())
                drawCircle(colors.surface, radius = 5.dp.toPx(), center = pin)
                drawCircle(line, radius = 5.dp.toPx(), center = pin, style = Stroke(1.5.dp.toPx()))
            }
        }
        drawLine(metal, point(.415f, .91f), point(.585f, .91f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}
