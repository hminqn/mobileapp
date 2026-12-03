package vn.quan.trothongminh.ocr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeterOcrTest {
    @Test fun bundledModelRecognizesMeterDigitsFromAnImage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "meter-ocr-instrumentation.png")
        val bitmap = Bitmap.createBitmap(800, 240, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 120f
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("001100", 40f, 160f, paint)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val latch = CountDownLatch(1)
        var candidates: List<Long> = emptyList()
        var failure: String? = null
        val ocr = MeterOcr()
        try {
            ocr.read(context, Uri.fromFile(file), { _, values ->
                candidates = values
                latch.countDown()
            }, { message -> failure = message; latch.countDown() })
            assertTrue("OCR timed out", latch.await(30, TimeUnit.SECONDS))
            assertNull(failure)
            assertTrue("Expected meter reading 1100, got $candidates", candidates.contains(1100L))
        } finally {
            ocr.close()
            file.delete()
        }
    }
}
