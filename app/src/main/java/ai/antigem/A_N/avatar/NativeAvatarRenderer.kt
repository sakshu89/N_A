package ai.antigem.A_N.avatar

import android.opengl.GLES20
import javax.microedition.khronos.opengles.GL10
import javax.microedition.khronos.egl.EGLConfig
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Native OpenGL ES 2.0 renderer for the N_A holographic companion.
 *
 * No WebView, no image, no GIF. A real 3D humanoid built from GPU geometry,
 * animated with custom shaders and a GPU particle cloud that dissolves and
 * reconstructs the body. Everything is controllable at runtime so low-end
 * devices can run it with tiny buffers and a low render scale.
 */
class NativeAvatarRenderer : android.opengl.GLSurfaceView.Renderer {

    // ---------- public state ----------
    enum class State { IDLE, LISTENING, THINKING, PROCESSING, SPEAKING, EXTREME }

    data class Quality(
        val scale: Float = 0.75f,
        val particles: Int = 2500,
        val rings: Int = 3,
        val glow: Float = 1f,
        val fps: Int = 60
    )

    @Volatile var state: State = State.IDLE
    @Volatile var voiceLevel: Float = 0f
    @Volatile var renderQuality: Quality = Quality()
    @Volatile var visible: Boolean = true

    private var programBody = 0
    private var programParticle = 0
    private var bodyVbo = 0
    private var bodyIbo = 0
    private var particleVbo = 0
    private var indexCount = 0
    private var particleCount = 0
    private var particleData = FloatArray(0)
    private var seeds = FloatArray(0)

    private val mvp = FloatArray(16)
    private val view = FloatArray(16)
    private val projection = FloatArray(16)
    private var time = 0f
    private var last = 0L
    private var dissolve = 0f
    private var intensity = 0.72f
    private var ringSpin = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        programBody = buildProgram(BODY_VS, BODY_FS)
        programParticle = buildProgram(PARTICLE_VS, PARTICLE_FS)
        buildBody()
        rebuildParticles(renderQuality.particles)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val s = renderQuality.scale.coerceIn(0.25f, 1f)
        GLES20.glViewport(0, 0, (width * s).toInt().coerceAtLeast(1), (height * s).toInt().coerceAtLeast(1))
        val aspect = width / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projection, 0, 38f, aspect, 0.1f, 60f)
        Matrix.setLookAtM(view, 0, 0f, 1.5f, 5.6f, 0f, 1.5f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(mvp, 0, projection, 0, view, 0)
    }

    fun setQuality(q: Quality) {
        renderQuality = q
        if (particleVbo != 0 && q.particles != particleCount) rebuildParticles(q.particles)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
        if (renderQuality.fps in 30..59 && now - last < 1_000_000_000L / renderQuality.fps) return
        last = now
        time += dt

        val target = when (state) {
            State.THINKING -> 1f
            else -> 0f
        }
        dissolve += (target - dissolve) * dt * if (target > dissolve) 0.9f else 1.5f
        val targetIntensity = when (state) {
            State.IDLE -> 0.72f
            State.LISTENING -> 1.0f
            State.THINKING -> 1.2f
            State.PROCESSING -> 1.05f
            State.SPEAKING -> 1.0f
            State.EXTREME -> 1.9f
        }
        intensity += (targetIntensity - intensity) * dt * 2.5f
        ringSpin += dt * (0.35f + when (state) {
            State.THINKING -> 1.3f
            State.EXTREME -> 2.4f
            else -> 0.4f
        })

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (!visible) return

        drawBody()
        drawParticles()
    }

    // ------------------------------------------------------------------
    // Body geometry — baked once, never changes identity between states
    // ------------------------------------------------------------------
    private val verts = ArrayList<Float>()
    private val normals = ArrayList<Float>()
    private val indices = ArrayList<Short>()

    private fun pushVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float) {
        verts.add(x); verts.add(y); verts.add(z)
        normals.add(nx); normals.add(ny); normals.add(nz)
    }

    private fun ellipsoid(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, seg: Int) {
        val start = verts.size / 3
        for (i in 0..seg) {
            val v = Math.PI * i / seg
            for (j in 0..seg * 2) {
                val u = 2 * Math.PI * j / (seg * 2)
                val nx = (sin(v) * cos(u)).toFloat()
                val ny = cos(v).toFloat()
                val nz = (sin(v) * sin(u)).toFloat()
                pushVertex(cx + nx * rx, cy + ny * ry, cz + nz * rz, nx, ny, nz)
            }
        }
        for (i in 0 until seg) for (j in 0 until seg * 2) {
            val a = start + i * (seg * 2 + 1) + j
            val b = a + seg * 2 + 1
            indices.add(a.toShort()); indices.add(b.toShort()); indices.add((a + 1).toShort())
            indices.add((a + 1).toShort()); indices.add(b.toShort()); indices.add((b + 1).toShort())
        }
    }

    private fun box(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float) {
        val faces = arrayOf(
            floatArrayOf(0f, 0f, 1f, -1f, -1f, 1f, 1f, -1f, 1f, 1f, 1f, 1f, -1f, 1f, 1f),
            floatArrayOf(0f, 0f, -1f, 1f, -1f, -1f, -1f, -1f, -1f, -1f, 1f, -1f, 1f, 1f, -1f)
        )
        faces.forEach { f ->
            val start = verts.size / 3
            // Each face is: normal (3 floats) + 4 corners (3 floats each) = 15.
            // Iterating to f.size would read a 5th corner at index 15 and crash
            // the GL thread as soon as the avatar surface is created.
            for (corner in 0 until 4) {
                val k = 2 + corner * 3
                pushVertex(cx + f[k] * sx, cy + f[k + 1] * sy, cz + f[k + 2] * sz, f[0], f[1], f[2])
            }
            indices.add(start.toShort()); indices.add((start + 1).toShort()); indices.add((start + 2).toShort())
            indices.add(start.toShort()); indices.add((start + 2).toShort()); indices.add((start + 3).toShort())
        }
    }

    private fun buildBody() {
        val seg = 12
        ellipsoid(0f, 2.86f, 0f, 0.31f, 0.36f, 0.28f, seg)          // head
        ellipsoid(0f, 2.64f, 0.06f, 0.15f, 0.18f, 0.12f, seg)       // jaw
        ellipsoid(0f, 2.32f, 0f, 0.15f, 0.18f, 0.15f, seg)          // neck
        ellipsoid(0f, 1.95f, 0f, 0.40f, 0.68f, 0.25f, seg)          // torso
        ellipsoid(0f, 1.42f, 0f, 0.31f, 0.22f, 0.22f, seg)          // waist
        // hair tufts
        for (i in 0 until 12) {
            val a = i * Math.PI * 2 / 12
            ellipsoid((cos(a) * 0.22).toFloat(), 3.08f, (sin(a) * 0.20).toFloat(), 0.08f, 0.18f, 0.08f, 6)
        }
        ellipsoid(-0.30f, 2.60f, 0.02f, 0.09f, 0.38f, 0.09f, 6)     // side lock
        // eyes
        ellipsoid(-0.12f, 2.90f, 0.27f, 0.05f, 0.03f, 0.02f, 8)
        ellipsoid(0.12f, 2.90f, 0.27f, 0.05f, 0.03f, 0.02f, 8)
        // arms + hands
        for (s in -1..1 step 2) {
            ellipsoid(s * 0.48f, 2.18f, 0f, 0.11f, 0.34f, 0.11f, seg)
            ellipsoid(s * 0.54f, 1.59f, 0.02f, 0.09f, 0.32f, 0.09f, seg)
            box(s * 0.56f, 1.20f, 0.02f, 0.16f, 0.20f, 0.09f)
        }
        // legs + boots
        for (s in -1..1 step 2) {
            ellipsoid(s * 0.17f, 0.92f, 0f, 0.15f, 0.40f, 0.15f, seg)
            ellipsoid(s * 0.18f, 0.36f, 0.02f, 0.12f, 0.38f, 0.12f, seg)
            box(s * 0.18f, 0.08f, 0.10f, 0.24f, 0.16f, 0.38f)
        }
        // coat panels (front + back) as thin boxes
        box(-0.30f, 1.25f, 0.20f, 0.44f, 1.20f, 0.04f)
        box(0.30f, 1.25f, 0.20f, 0.44f, 1.20f, 0.04f)
        box(0f, 1.22f, -0.25f, 0.90f, 1.22f, 0.04f)

        indexCount = indices.size
        val vb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vb.put(verts.toFloatArray()).position(0)
        val nb = ByteBuffer.allocateDirect(normals.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        nb.put(normals.toFloatArray()).position(0)
        val ib = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        ib.put(indices.toShortArray()).position(0)
        bodyVbo = IntArray(2).also { GLES20.glGenBuffers(2, it, 0) }[0]
        val nbo = IntArray(1).also { GLES20.glGenBuffers(1, it, 0) }[0]
        bodyIbo = IntArray(1).also { GLES20.glGenBuffers(1, it, 0) }[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, bodyVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, verts.size * 4, vb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, nbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, normals.size * 4, nb, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, bodyIbo)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, ib, GLES20.GL_STATIC_DRAW)
        bodyNormalsBuffer = nbo
    }

    private var bodyNormalsBuffer = 0

    private fun rebuildParticles(count: Int) {
        particleCount = count
        val data = FloatArray(count * 5) // x,y,z,seed,size
        val rnd = Random(42)
        // sample vertices of the baked body as particle origins
        for (i in 0 until count) {
            val idx = (rnd.nextDouble() * (verts.size / 3)).toInt() * 3
            data[i * 5] = verts[idx]
            data[i * 5 + 1] = verts[idx + 1]
            data[i * 5 + 2] = verts[idx + 2]
            data[i * 5 + 3] = rnd.nextFloat()
            data[i * 5 + 4] = 1.5f + rnd.nextFloat() * 3f
        }
        particleData = data
        if (particleVbo == 0) particleVbo = IntArray(1).also { GLES20.glGenBuffers(1, it, 0) }[0]
        val b = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        b.put(data).position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, particleVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, b, GLES20.GL_DYNAMIC_DRAW)
    }

    private fun drawBody() {
        val p = programBody
        GLES20.glUseProgram(p)
        val aPos = GLES20.glGetAttribLocation(p, "aPos")
        val aNormal = GLES20.glGetAttribLocation(p, "aNormal")
        val uMvp = GLES20.glGetUniformLocation(p, "uMvp")
        val uTime = GLES20.glGetUniformLocation(p, "uTime")
        val uDissolve = GLES20.glGetUniformLocation(p, "uDissolve")
        val uIntensity = GLES20.glGetUniformLocation(p, "uIntensity")
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0)
        GLES20.glUniform1f(uTime, time)
        GLES20.glUniform1f(uDissolve, dissolve)
        GLES20.glUniform1f(uIntensity, intensity * renderQuality.glow)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, bodyVbo)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, bodyNormalsBuffer)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, bodyIbo)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
    }

    private fun drawParticles() {
        val p = programParticle
        GLES20.glUseProgram(p)
        val aBase = GLES20.glGetAttribLocation(p, "aBase")
        val aSeed = GLES20.glGetAttribLocation(p, "aSeed")
        val aSize = GLES20.glGetAttribLocation(p, "aSize")
        val uMvp = GLES20.glGetUniformLocation(p, "uMvp")
        val uTime = GLES20.glGetUniformLocation(p, "uTime")
        val uDissolve = GLES20.glGetUniformLocation(p, "uDissolve")
        val uIntensity = GLES20.glGetUniformLocation(p, "uIntensity")
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0)
        GLES20.glUniform1f(uTime, time)
        GLES20.glUniform1f(uDissolve, dissolve)
        GLES20.glUniform1f(uIntensity, intensity * renderQuality.glow)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, particleVbo)
        val stride = 5 * 4
        GLES20.glEnableVertexAttribArray(aBase)
        GLES20.glVertexAttribPointer(aBase, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glEnableVertexAttribArray(aSeed)
        GLES20.glVertexAttribPointer(aSeed, 1, GLES20.GL_FLOAT, false, stride, 12)
        GLES20.glEnableVertexAttribArray(aSize)
        GLES20.glVertexAttribPointer(aSize, 1, GLES20.GL_FLOAT, false, stride, 16)
        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, particleCount)
        GLES20.glDisableVertexAttribArray(aBase)
        GLES20.glDisableVertexAttribArray(aSeed)
        GLES20.glDisableVertexAttribArray(aSize)
    }

    companion object {
        private const val BODY_VS = """
            attribute vec3 aPos; attribute vec3 aNormal;
            uniform mat4 uMvp; uniform float uTime;
            varying vec3 vN; varying vec3 vP;
            void main(){
              vec3 p = aPos;
              p.y += sin(uTime*1.3)*0.02;
              float br = sin(uTime*1.6)*0.006;
              p.y *= 1.0 + br;
              vN = aNormal; vP = p;
              gl_Position = uMvp * vec4(p,1.0);
            }"""
        private const val BODY_FS = """
            precision mediump float;
            varying vec3 vN; varying vec3 vP;
            uniform float uTime; uniform float uDissolve; uniform float uIntensity;
            void main(){
              float f = pow(1.0 - abs(vN.z), 2.0);
              float scan = 0.5 + 0.5*sin(vP.y*150.0 - uTime*5.0);
              float a = (0.16 + f*0.7) * (1.0 - uDissolve*0.8);
              vec3 c = vec3(0.1,0.65,1.0)*(0.4 + f*1.6 + scan*0.12)*uIntensity;
              gl_FragColor = vec4(c, a);
            }"""
        private const val PARTICLE_VS = """
            attribute vec3 aBase; attribute float aSeed; attribute float aSize;
            uniform mat4 uMvp; uniform float uTime; uniform float uDissolve; uniform float uIntensity;
            varying float vSeed; varying float vA;
            void main(){
              float d = uDissolve;
              float ang = uTime*(0.3+aSeed*0.5) + aSeed*6.2831;
              float r = 0.5 + aSeed*1.6;
              vec3 orbit = vec3(cos(ang)*r, aBase.y + sin(uTime+aSeed*12.0)*0.25, sin(ang)*r);
              vec3 p = mix(aBase, orbit, d);
              vec4 clip = uMvp * vec4(p,1.0);
              gl_Position = clip;
              gl_PointSize = aSize * (60.0/max(0.5,clip.w)) * (0.6+d*0.8) * uIntensity;
              vSeed = aSeed; vA = (0.25+d*0.75);
            }"""
        private const val PARTICLE_FS = """
            precision mediump float;
            varying float vSeed; varying float vA;
            void main(){
              vec2 d = gl_PointCoord - vec2(0.5);
              float r = length(d);
              if(r>0.5) discard;
              float g = pow(1.0-r*2.0,1.6);
              vec3 c = mix(vec3(0.0,0.55,1.0), vec3(0.7,0.95,1.0), vSeed);
              gl_FragColor = vec4(c*(0.8+g*1.8), g*vA);
            }"""

        fun buildProgram(vs: String, fs: String): Int {
            fun compile(type: Int, src: String): Int {
                val id = GLES20.glCreateShader(type)
                GLES20.glShaderSource(id, src)
                GLES20.glCompileShader(id)
                return id
            }
            val v = compile(GLES20.GL_VERTEX_SHADER, vs)
            val f = compile(GLES20.GL_FRAGMENT_SHADER, fs)
            val p = GLES20.glCreateProgram()
            GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f)
            GLES20.glLinkProgram(p)
            return p
        }
    }
}
