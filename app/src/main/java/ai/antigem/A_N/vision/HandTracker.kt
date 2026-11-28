package ai.antigem.A_N.vision

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import kotlin.math.abs

/** On-device hand tracking for Jarvis-style camera mode. */
class HandTracker(context: Context) {

    private val landmarker = HandLandmarker.createFromOptions(
        context,
        HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath("hand_landmarker.task")
                    .setDelegate(Delegate.CPU)
                    .build()
            )
            .setRunningMode(RunningMode.VIDEO)
            .setNumHands(1)
            .build()
    )

    enum class Gesture { NONE, OPEN_PALM, FIST, PINCH, POINT, THUMBS_UP }

    fun detect(bitmap: Bitmap, timestampMs: Long): Gesture {
        val result = try {
            landmarker.detectForVideo(BitmapImageBuilder(bitmap).build(), timestampMs)
        } catch (_: Exception) {
            return Gesture.NONE
        }
        val hand = result.landmarks().firstOrNull() ?: return Gesture.NONE
        fun d(a: Int, b: Int): Float {
            val p = hand[a]; val q = hand[b]
            return kotlin.math.sqrt((p.x() - q.x()).let { it * it } + (p.y() - q.y()).let { it * it })
        }
        val wrist = 0; val thumb = 4; val index = 8; val middle = 12; val ring = 16; val pinky = 20

        val pinch = d(thumb, index) < 0.045f
        val extended = listOf(d(wrist, index), d(wrist, middle), d(wrist, ring), d(wrist, pinky))
        val open = extended.count { it > 0.22f } >= 3
        val fist = extended.count { it < 0.16f } >= 3
        val thumbsUp = hand[thumb].y() < hand[wrist].y() - 0.12f && fist
        val point = d(wrist, index) > 0.22f && d(wrist, middle) < 0.18f && d(wrist, ring) < 0.18f
        return when {
            pinch -> Gesture.PINCH
            thumbsUp -> Gesture.THUMBS_UP
            point -> Gesture.POINT
            open -> Gesture.OPEN_PALM
            fist -> Gesture.FIST
            else -> Gesture.NONE
        }
    }

    fun close() { try { landmarker.close() } catch (_: Exception) {} }
}
