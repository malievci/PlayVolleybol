package com.example.voleybol

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tan

class GameRenderer(private val game: VolleyGame) : GLSurfaceView.Renderer {

    private val vertexShader = """
        attribute vec3 aPos;
        attribute vec3 aNormal;
        uniform mat4 uMVP;
        uniform mat4 uModel;
        varying vec3 vNormal;
        void main() {
            vNormal = mat3(uModel) * aNormal;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """.trimIndent()

    private val fragmentShader = """
        precision mediump float;
        uniform vec4 uColor;
        uniform vec3 uLight;
        varying vec3 vNormal;
        void main() {
            float d = max(dot(normalize(vNormal), normalize(uLight)), 0.0);
            gl_FragColor = vec4(uColor.rgb * (0.45 + 0.55 * d), uColor.a);
        }
    """.trimIndent()

    private var program = 0
    private var aPos = 0
    private var aNormal = 0
    private var uMVP = 0
    private var uModel = 0
    private var uColor = 0
    private var uLight = 0

    private lateinit var cube: Mesh
    private lateinit var sphere: Mesh

    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)

    private var aspect = 1f
    private var lastNs = 0L
    private var time = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.55f, 0.8f, 1f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = GlUtil.program(vertexShader, fragmentShader)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        uMVP = GLES20.glGetUniformLocation(program, "uMVP")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uLight = GLES20.glGetUniformLocation(program, "uLight")

        cube = Mesh(GlUtil.cubeData())
        sphere = Mesh(GlUtil.sphereData(12, 16))
        lastNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = width.toFloat() / height.toFloat()
        Matrix.perspectiveM(proj, 0, 60f, aspect, 0.1f, 200f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNs) / 1e9f).coerceIn(0f, 0.05f)
        lastNs = now
        time += dt
        game.update(dt)

        // Kamera: sahayı ekrana sığdıracak mesafede, biraz yukarıdan
        val dist = max(16f, 5.5f / (tan(Math.toRadians(30.0)).toFloat() * aspect))
        Matrix.setLookAtM(view, 0, 0f, 0.42f * dist, dist, 0f, 0.8f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLight, 0.3f, 1f, 0.6f)

        // Zemin ve saha
        drawMesh(cube, 0f, -0.1f, 0f, 60f, 0.1f, 60f, 0.25f, 0.55f, 0.25f, 1f)
        drawMesh(cube, 0f, 0f, 0f, 9f, 0.04f, 18f, 0.85f, 0.65f, 0.4f, 1f)

        val lineY = 0.03f
        drawMesh(cube, -COURT_HALF_W, lineY, 0f, 0.08f, 0.01f, 18f, 1f, 1f, 1f, 1f)
        drawMesh(cube, COURT_HALF_W, lineY, 0f, 0.08f, 0.01f, 18f, 1f, 1f, 1f, 1f)
        drawMesh(cube, 0f, lineY, -COURT_HALF_L, 9f, 0.01f, 0.08f, 1f, 1f, 1f, 1f)
        drawMesh(cube, 0f, lineY, COURT_HALF_L, 9f, 0.01f, 0.08f, 1f, 1f, 1f, 1f)
        drawMesh(cube, 0f, lineY, 3f, 9f, 0.01f, 0.08f, 1f, 1f, 1f, 1f)
        drawMesh(cube, 0f, lineY, -3f, 9f, 0.01f, 0.08f, 1f, 1f, 1f, 1f)

        // Gölgeler
        for (p in game.players) {
            drawMesh(sphere, p.x, 0.05f, p.z, 0.3f, 0.002f, 0.3f, 0f, 0f, 0f, 0.3f)
        }
        if (game.by > BALL_R + 0.05f) {
            drawMesh(sphere, game.bx, 0.05f, game.bz, 0.2f, 0.002f, 0.2f, 0f, 0f, 0f, 0.3f)
        }

        // Oyuncular
        for (p in game.players) {
            val team = if (p.side == 0) game.myTeam else game.oppTeam
            drawMesh(cube, p.x, p.y + 0.95f, p.z, 0.36f, 1.2f, 0.26f, team.r, team.g, team.b, 1f)
            drawMesh(sphere, p.x, p.y + 1.8f, p.z, 0.2f, 0.2f, 0.2f, 0.95f, 0.8f, 0.65f, 1f)
            if (p === game.controlled) {
                val bob = sin(time * 4f) * 0.1f
                drawMesh(cube, p.x, p.y + 2.4f + bob, p.z, 0.2f, 0.2f, 0.2f, 1f, 1f, 0f, 1f)
            }
        }

        // Top
        drawMesh(sphere, game.bx, game.by, game.bz, BALL_R, BALL_R, BALL_R, 1f, 1f, 0.85f, 1f)

        // File (en son çizilir, yarı saydam)
        drawMesh(cube, -4.6f, 1.2f, 0f, 0.1f, 2.4f, 0.1f, 0.2f, 0.2f, 0.2f, 1f)
        drawMesh(cube, 4.6f, 1.2f, 0f, 0.1f, 2.4f, 0.1f, 0.2f, 0.2f, 0.2f, 1f)
        drawMesh(cube, 0f, NET_H, 0f, 9.2f, 0.08f, 0.06f, 1f, 1f, 1f, 1f)
        drawMesh(cube, 0f, 1.2f, 0f, 9.0f, 2.3f, 0.02f, 0.95f, 0.95f, 0.95f, 0.35f)
    }

    private fun drawMesh(
        mesh: Mesh,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.scaleM(model, 0, sx, sy, sz)
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0)

        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES20.glUniform4f(uColor, r, g, b, a)
        mesh.bind(aPos, aNormal)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.count)
    }
}
