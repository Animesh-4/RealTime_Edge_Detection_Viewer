package com.brokentrail.edgedetectionviewer

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class ProcessedFrameRenderer(private val context: Context) : GLSurfaceView.Renderer {

    private val vertices = floatArrayOf(
        -1.0f, -1.0f, 0.0f, 0.0f, 1.0f,
        1.0f, -1.0f, 0.0f, 1.0f, 1.0f,
        -1.0f,  1.0f, 0.0f, 0.0f, 0.0f,
        1.0f,  1.0f, 0.0f, 1.0f, 0.0f
    )

    private val vertexBuffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer().put(vertices)

    private var program: Int = 0
    private var textureId: Int = 0
    private var frameData: ByteBuffer? = null
    private var frameWidth: Int = 0
    private var frameHeight: Int = 0
    private val lock = Any()

    // --- NEW: Matrices for aspect ratio correction ---
    private val mvpMatrix = FloatArray(16)
    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private var mvpMatrixHandle: Int = 0

    init {
        vertexBuffer.position(0)
    }

    fun updateFrame(data: ByteArray, width: Int, height: Int) {
        synchronized(lock) {
            frameData = ByteBuffer.wrap(data)
            frameWidth = width
            frameHeight = height
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 0.0f) // Transparent background

        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, readShaderFile("shaders/vertex_shader.glsl"))
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, readShaderFile("shaders/fragment_shader.glsl"))

        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vertexShader)
            GLES20.glAttachShader(it, fragmentShader)
            GLES20.glLinkProgram(it)
        }

        // --- NEW: Get a handle to the uMVPMatrix in the shader ---
        mvpMatrixHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix")

        // Create texture
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        textureId = textures[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)

        // --- NEW: Calculate the projection matrix based on aspect ratio ---
        val ratio: Float = width.toFloat() / height.toFloat()
        Matrix.setLookAtM(viewMatrix, 0, -2.6f, 0f, -3f, 0f, 0f, 0f, 0f, 1.0f, 0.0f)

        // This projection matrix is applied to object coordinates in onDrawFrame()
        // We are using an orthographic projection which is suitable for 2D rendering.
        Matrix.orthoM(projectionMatrix, 0, ratio, -ratio, -1f, 1f, 3f, 7f)
    }

    override fun onDrawFrame(gl: GL10?) {
        var localFrameData: ByteBuffer? = null
        var localFrameWidth = 0
        var localFrameHeight = 0

        synchronized(lock) {
            if (frameData != null) {
                localFrameData = frameData
                localFrameWidth = frameWidth
                localFrameHeight = frameHeight
                frameData = null // Mark as consumed
            }
        }

        if (localFrameData != null && localFrameWidth > 0 && localFrameHeight > 0) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE, localFrameWidth, localFrameHeight, 0,
                GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, localFrameData
            )
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(program)

        // --- NEW: Combine the view and projection matrices ---
        Matrix.multiplyMM(mvpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)
        // --- NEW: Pass the combined matrix to the shader ---
        GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)


        val positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        val texCoordHandle = GLES20.glGetAttribLocation(program, "aTexCoord")

        vertexBuffer.position(0)
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 20, vertexBuffer)
        GLES20.glEnableVertexAttribArray(positionHandle)

        vertexBuffer.position(3)
        GLES20.glVertexAttribPointer(texCoordHandle, 2, GLES20.GL_FLOAT, false, 20, vertexBuffer)
        GLES20.glEnableVertexAttribArray(texCoordHandle)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(texCoordHandle)
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        return GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, shaderCode)
            GLES20.glCompileShader(shader)
        }
    }

    private fun readShaderFile(fileName: String): String {
        return context.assets.open(fileName).bufferedReader().use { it.readText() }
    }
}