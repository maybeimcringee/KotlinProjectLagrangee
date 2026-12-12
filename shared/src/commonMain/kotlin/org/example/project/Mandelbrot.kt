package org.example.project
import kotlin.math.abs
import kotlinproject.shared.generated.resources.Res
import javafx.scene.input.KeyCode.R
import kotlin.math.max
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import kotlin.math.cos
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.painterResource
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.tan

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)
@Composable
@Preview
fun Mandelbrot(){
    val sizeInfo = remember{ SizeInfo(-2.0, 1.0, -1.0, 1.0,)}
    Canvas( modifier = Modifier.fillMaxSize()
        .onPointerEvent(PointerEventType.Scroll) {
            val position = it.changes.first().position
            val scroll = it.changes.first().scrollDelta.y
            println(" $scroll")
            if (scroll > 0.0) sizeInfo.zoomOut(position)
            if (scroll < 0.0) sizeInfo.zoomIn(position)
        }
    ){
        sizeInfo.width = this.size.width
        sizeInfo.height = this.size.height
        DrawMandelbrot(this, sizeInfo)
    }
}
fun DrawMandelbrot(drawScope: DrawScope, sizeInfo: SizeInfo){
    val R = 2.0
    val n = 1000
    for (i in 0.. sizeInfo.width.toInt()) {
        for (j in 0.. sizeInfo.height.toInt()) {
            val sp = ScreenPoint(i.toFloat(),j.toFloat())
            val cp = sp.toCartesianPoint(sizeInfo)
            val c = Complex(cp.x, cp.y)
            var z = Complex(0.0, 0.0)
            var iteration = 0
            while (++iteration < n && z.abs() < R) {
                z = z*z + c
            }
            drawScope.drawCircle(
                color = colorPoint(iteration),
                radius = 1f,
                center = sp.toOffset()
            )
        }
    }

}
fun colorPoint(iteration: Int, n: Int = 1000): Color{
    val r = 127.5 +127.5 * cos((60*iteration + 60).toDouble())
    val g = 127.5+ 127.5 * tan((120*iteration + 120).toDouble())
    val b = 245 + ln(iteration.toDouble() / n.toDouble())
    return Color(r.toInt(),g.toInt(),b.toInt())
}