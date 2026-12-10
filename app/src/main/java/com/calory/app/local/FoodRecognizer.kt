package com.calory.app.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

data class FoodPrediction(val label: String, val score: Float)

/**
 * Recognizes dishes in a photo fully on the phone, with Google's AIY food classifier
 * (about 2,000 dishes). No network and no API key are needed.
 */
class FoodRecognizer private constructor(
    private val interpreter: Interpreter,
    private val labels: Map<Int, String>,
) {
    private val inputShape = interpreter.getInputTensor(0).shape() // [1, h, w, 3]
    private val inputType = interpreter.getInputTensor(0).dataType()
    private val outputTensor = interpreter.getOutputTensor(0)
    private val outputSize = outputTensor.shape().last()

    /** Top matches, highest first. A label starting with "__" (like "__background__") means "no food". */
    @Synchronized
    fun classify(jpeg: ByteArray, topK: Int = 5): List<FoodPrediction> {
        val h = inputShape[1]
        val w = inputShape[2]
        val src = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) ?: return emptyList()
        // Center-crop to a square so the food isn't squashed, then scale to the model's size.
        val side = minOf(src.width, src.height)
        val cropped = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, w, h, true)

        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        val isFloat = inputType == DataType.FLOAT32
        val input = ByteBuffer.allocateDirect(w * h * 3 * (if (isFloat) 4 else 1)).order(ByteOrder.nativeOrder())
        for (p in pixels) {
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            if (isFloat) {
                input.putFloat(r / 255f); input.putFloat(g / 255f); input.putFloat(b / 255f)
            } else {
                input.put(r.toByte()); input.put(g.toByte()); input.put(b.toByte())
            }
        }
        input.rewind()

        val scores = FloatArray(outputSize)
        when (outputTensor.dataType()) {
            DataType.FLOAT32 -> {
                val out = Array(1) { FloatArray(outputSize) }
                interpreter.run(input, out)
                out[0].copyInto(scores)
            }
            else -> {
                val out = Array(1) { ByteArray(outputSize) }
                interpreter.run(input, out)
                val q = outputTensor.quantizationParams()
                val scale = if (q.scale > 0f) q.scale else 1f / 255f
                for (i in 0 until outputSize) scores[i] = ((out[0][i].toInt() and 0xFF) - q.zeroPoint) * scale
            }
        }

        if (scaled !== cropped) scaled.recycle()
        if (cropped !== src) cropped.recycle()
        src.recycle()

        return scores.indices
            // Skip unnamed entries (raw "/g/..." ids) so the user only sees real dish names.
            .filter { labels[it] != null && !labels[it]!!.startsWith("/") }
            .sortedByDescending { scores[it] }
            .take(topK)
            .map { FoodPrediction(labels.getValue(it), scores[it]) }
    }

    companion object {
        @Volatile private var instance: FoodRecognizer? = null

        fun get(context: Context): FoodRecognizer = instance ?: synchronized(this) {
            instance ?: create(context.applicationContext).also { instance = it }
        }

        private fun create(context: Context): FoodRecognizer {
            val model: MappedByteBuffer = context.assets.openFd("food_model.tflite").use { fd ->
                FileInputStream(fd.fileDescriptor).channel.use { ch ->
                    ch.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
                }
            }
            val labels = context.assets.open("food_labels.csv").bufferedReader().useLines { lines ->
                lines.mapNotNull { line ->
                    val comma = line.indexOf(',')
                    if (comma <= 0) return@mapNotNull null
                    val id = line.substring(0, comma).trim().toIntOrNull() ?: return@mapNotNull null
                    id to line.substring(comma + 1).trim().trim('"')
                }.toMap()
            }
            val interpreter = Interpreter(model, Interpreter.Options().setNumThreads(4))
            return FoodRecognizer(interpreter, labels)
        }
    }
}
