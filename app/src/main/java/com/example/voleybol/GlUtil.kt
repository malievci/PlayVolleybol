package com.example.voleybol

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object GlUtil {

    fun program(vs: String, fs: String): Int {
        val v = compile(GLES20.GL_VERTEX_SHADER, vs)
        val f = compile(GLES20.GL_FRAGMENT_SHADER, fs)
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, v)
        GLES20.glAttachShader(p, f)
        GLES20.glLinkProgram(p)
        return p
    }

    private fun compile(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    // Birim küp (kenar 1, merkez orijin). Her vertex: pos(3) + normal(3)
    fun cubeData(): FloatArray {
        val out = ArrayList<Float>()
        fun emit(p: FloatArray, n: FloatArray) {
            for (c in p) out.add(c)
            for (c in n) out.add(c)
        }
        val corners = arrayOf(
            floatArrayOf(-1f, -1f), floatArrayOf(1f, -1f),
            floatArrayOf(1f, 1f), floatArrayOf(-1f, 1f)
        )
        for (a in 0..2) {
            for (s in intArrayOf(-1, 1)) {
                val n = FloatArray(3)
                n[a] = s.toFloat()
                val u = (a + 1) % 3
                val w = (a + 2) % 3
                val pts = corners.map { c ->
                    val p = FloatArray(3)
                    p[a] = 0.5f * s
                    p[u] = 0.5f * c[0]
                    p[w] = 0.5f * c[1]
                    p
                }
                for (tri in arrayOf(intArrayOf(0, 1, 2), intArrayOf(0, 2, 3))) {
                    for (i in tri) emit(pts[i], n)
                }
            }
        }
        return out.toFloatArray()
    }

    // Birim küre (yarıçap 1). Normal = pozisyon.
    fun sphereData(stacks: Int, slices: Int): FloatArray {
        val out = ArrayList<Float>()
        fun pt(i: Int, j: Int): FloatArray {
            val t = PI * i / stacks
            val p = 2 * PI * j / slices
            return floatArrayOf(
                (sin(t) * cos(p)).toFloat(),
                cos(t).toFloat(),
                (sin(t) * sin(p)).toFloat()
            )
        }
        fun emit(v: FloatArray) {
            for (c in v) out.add(c)
            for (c in v) out.add(c)
        }
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = pt(i, j)
                val b = pt(i + 1, j)
                val c = pt(i + 1, j + 1)
                val d = pt(i, j + 1)
                emit(a); emit(b); emit(c)
                emit(a); emit(c); emit(d)
            }
        }
        return out.toFloatArray()
    }
}

class Mesh(data: FloatArray) {
    val count: Int = data.size / 6
    private val vbo = IntArray(1)

    init {
        GLES20.glGenBuffers(1, vbo, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo[0])
        val buf = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(data)
        buf.position(0)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, buf, GLES20.GL_STATIC_DRAW)
    }

    fun bind(aPos: Int, aNormal: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo[0])
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, 0)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 24, 12)
    }
}
