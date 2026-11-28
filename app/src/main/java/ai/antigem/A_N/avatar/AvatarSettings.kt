package ai.antigem.A_N.avatar

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Persisted, user-controllable avatar rendering settings. */
object AvatarSettings {

    private val _quality = MutableStateFlow(NativeAvatarRenderer.Quality())
    val quality: StateFlow<NativeAvatarRenderer.Quality> = _quality.asStateFlow()

    private var ctx: Context? = null

    fun init(context: Context) {
        ctx = context.applicationContext
        val p = ctx!!.getSharedPreferences("a_n_avatar", Context.MODE_PRIVATE)
        _quality.value = NativeAvatarRenderer.Quality(
            scale = p.getFloat("scale", 0.75f),
            particles = p.getInt("particles", 2500),
            rings = p.getInt("rings", 3),
            glow = p.getFloat("glow", 1f),
            fps = p.getInt("fps", 60)
        )
    }

    fun setQuality(q: NativeAvatarRenderer.Quality) {
        val c = q.copy(
            scale = q.scale.coerceIn(0.25f, 1f),
            particles = q.particles.coerceIn(200, 12000),
            rings = q.rings.coerceIn(0, 6),
            glow = q.glow.coerceIn(0.4f, 2f),
            fps = if (q.fps >= 60) 60 else 30
        )
        _quality.value = c
        ctx?.getSharedPreferences("a_n_avatar", Context.MODE_PRIVATE)?.edit()
            ?.putFloat("scale", c.scale)
            ?.putInt("particles", c.particles)
            ?.putInt("rings", c.rings)
            ?.putFloat("glow", c.glow)
            ?.putInt("fps", c.fps)
            ?.apply()
    }

    fun applyProfile(name: String) {
        val q = when (name.lowercase()) {
            "low" -> NativeAvatarRenderer.Quality(0.4f, 400, 0, 0.6f, 30)
            "medium" -> NativeAvatarRenderer.Quality(0.65f, 1800, 2, 1f, 60)
            "high" -> NativeAvatarRenderer.Quality(0.85f, 4500, 4, 1.3f, 60)
            "ultra" -> NativeAvatarRenderer.Quality(1f, 9000, 6, 1.8f, 60)
            else -> return
        }
        setQuality(q)
    }
}
