package vn.quan.trothongminh.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import vn.quan.trothongminh.domain.MeterCandidates

class MeterOcr {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    fun read(context: Context, uri: Uri, onResult: (String, List<Long>) -> Unit, onError: (String) -> Unit) {
        try {
            val image = InputImage.fromFilePath(context, uri)
            recognizer.process(image)
                .addOnSuccessListener { result -> onResult(result.text, MeterCandidates.parse(result.text)) }
                .addOnFailureListener { onError("Không đọc được ảnh. Hãy chụp rõ vùng chỉ số hoặc nhập tay.") }
        } catch (_: Exception) { onError("Không mở được ảnh. Hãy chọn lại ảnh.") }
    }
    fun close() { recognizer.close() }
}
