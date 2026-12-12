package org.example.project

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.awt.image.BufferedImage
import kotlin.math.abs

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun JuliaApp() {
    val sizeInfo = remember { SizeInfo(-2.0, 2.0, -1.5, 1.5) }
    var cx by remember { mutableStateOf(-0.7) }
    var cy by remember { mutableStateOf(0.27015) }
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    var start by remember { mutableStateOf<Offset?>(null) }
    var end by remember { mutableStateOf<Offset?>(null) }

    // при изменении размеров окна подгоняем X, чтобы картинка не растягивалась
    LaunchedEffect(sizeInfo.width, sizeInfo.height) {
        if (sizeInfo.width > 0 && sizeInfo.height > 0) {
            sizeInfo.changeX()
        }
    }

    // пересчитываем картинку, когда меняется область, размер окна или c
    LaunchedEffect(
        sizeInfo.xMin, sizeInfo.xMax, sizeInfo.yMin, sizeInfo.yMax,
        sizeInfo.width, sizeInfo.height, cx, cy
    ) {
        if (sizeInfo.width > 0 && sizeInfo.height > 0) {
            image = createJuliaImage(sizeInfo, cx, cy)
        }
    }

    Row {
        Column(modifier = Modifier.weight(10f)) {
            Canvas(modifier = Modifier.fillMaxSize()
                .clipToBounds()
                .background(Color.Black)
                .onPointerEvent(PointerEventType.Scroll) {
                    val change = it.changes.first()
                    if (change.scrollDelta.y < 0) {
                        sizeInfo.zoomIn(change.position)
                    }
                    if (change.scrollDelta.y > 0) {
                        sizeInfo.zoomOut(change.position)
                    }
                }
                .onPointerEvent(PointerEventType.Press) {
                    start = it.changes.first().position
                    end = start
                }
                .onPointerEvent(PointerEventType.Move) {
                    if (start != null) {
                        end = it.changes.first().position
                    }
                }
                .onPointerEvent(PointerEventType.Release) {
                    val first = start
                    val second = end
                    if (first != null && second != null) {
                        zoomToSelection(sizeInfo, first, second)
                    }
                    start = null
                    end = null
                }
            ) {
                sizeInfo.width = this.size.width
                sizeInfo.height = this.size.height

                val picture = image
                if (picture != null) {
                    drawImage(picture)
                }

                val first = start
                val second = end
                if (first != null && second != null) {
                    drawSelection(this, first, second)
                }
            }
        }
        Column(modifier = Modifier.weight(3f)) {
            juliaControls(
                onBuild = { newCx, newCy ->
                    cx = newCx
                    cy = newCy
                },
                onReset = {
                    sizeInfo.xMin = -2.0
                    sizeInfo.xMax = 2.0
                    sizeInfo.yMin = -1.5
                    sizeInfo.yMax = 1.5
                    sizeInfo.changeX()
                }
            )
        }
    }
}

// картинка делится на горизонтальные полосы, каждую считает своя корутина
suspend fun createJuliaImage(sizeInfo: SizeInfo, cx: Double, cy: Double): ImageBitmap {
    // копия, чтобы область не менялась, пока идет расчет
    val area = SizeInfo(
        sizeInfo.xMin, sizeInfo.xMax,
        sizeInfo.yMin, sizeInfo.yMax,
        sizeInfo.width, sizeInfo.height
    )
    val width = area.width.toInt()
    val height = area.height.toInt()
    val picture = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    val n = 8

    withContext(Dispatchers.Default) {
        coroutineScope {
            for (i in 0 until n) {
                launch {
                    drawJuliaStrip(
                        picture,
                        area,
                        cx,
                        cy,
                        i * height / n,
                        (i + 1) * height / n
                    )
                }
            }
        }
    }
    return picture.toComposeImageBitmap()
}

suspend fun drawJuliaStrip(
    picture: BufferedImage,
    area: SizeInfo,
    cx: Double,
    cy: Double,
    top: Int,
    bottom: Int
) {
    for (spY in top until bottom) {
        // если область уже изменилась, здесь старый расчет остановится
        yield()
        for (spX in 0 until picture.width) {
            val point = ScreenPoint(spX.toFloat(), spY.toFloat()).toCartesianPoint(area)
            val iteration = countIterations(point, Complex(cx, cy))
            picture.setRGB(spX, spY, colorPoint(iteration).toArgb())
        }
    }
}

// в отличие от Мандельброта: z начинается с точки экрана, а c одно для всех точек
fun countIterations(point: CartesianPoint, c: Complex): Int {
    val R = 2.0
    val n = 1000
    var z = Complex(point.x, point.y)
    var iteration = 0
    while (++iteration < n && z.abs() < R) {
        z = z * z + c
    }
    return iteration
}

fun drawSelection(drawScope: DrawScope, start: Offset, end: Offset) {
    drawScope.drawRect(
        color = Color.White,
        topLeft = Offset(minOf(start.x, end.x), minOf(start.y, end.y)),
        size = Size(abs(end.x - start.x), abs(end.y - start.y)),
        style = Stroke(width = 2f)
    )
}

fun zoomToSelection(sizeInfo: SizeInfo, start: Offset, end: Offset) {
    val selectionWidth = abs(end.x - start.x)
    val selectionHeight = abs(end.y - start.y)
    // обычный щелчок без выделения ничего не делает
    if (selectionWidth < 5 || selectionHeight < 5) {
        return
    }
    val first = ScreenPoint(start).toCartesianPoint(sizeInfo)
    val second = ScreenPoint(end).toCartesianPoint(sizeInfo)

    sizeInfo.xMin = minOf(first.x, second.x)
    sizeInfo.xMax = maxOf(first.x, second.x)
    sizeInfo.yMin = minOf(first.y, second.y)
    sizeInfo.yMax = maxOf(first.y, second.y)

    // расширяем одну из сторон, чтобы выделенная часть не исказилась
    if (selectionWidth / selectionHeight > sizeInfo.width / sizeInfo.height) {
        sizeInfo.changeY()
    } else {
        sizeInfo.changeX()
    }
}

@Composable
fun juliaControls(onBuild: (Double, Double) -> Unit, onReset: () -> Unit) {
    var textX by remember { mutableStateOf("-0.7") }
    var textY by remember { mutableStateOf("0.27015") }

    Text("c = a + bi")
    OutlinedTextField(
        value = textX,
        onValueChange = { textX = it },
        label = { Text("a") }
    )
    OutlinedTextField(
        value = textY,
        onValueChange = { textY = it },
        label = { Text("b") }
    )
    Button(onClick = {
        val newCx = textX.toDoubleOrNull()
        val newCy = textY.toDoubleOrNull()
        if (newCx != null && newCy != null) {
            onBuild(newCx, newCy)
        }
    }) {
        Text("Построить")
    }
    Button(onClick = onReset) {
        Text("Сбросить масштаб")
    }
}