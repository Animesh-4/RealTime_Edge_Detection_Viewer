package com.brokentrail.edgedetectionviewer

import android.Manifest
import android.content.pm.PackageManager
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var cameraExecutor: ExecutorService
    private lateinit var previewView: PreviewView
    private lateinit var glSurfaceView: GLSurfaceView
    private lateinit var frameRenderer: ProcessedFrameRenderer
    private lateinit var fpsTextView: TextView

    private var frameCount = 0
    private var lastFpsTimestamp = System.currentTimeMillis()

    private var currentMode = MODE_EDGES_OVERLAY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewView = findViewById(R.id.previewView)
        glSurfaceView = findViewById(R.id.glSurfaceView)
        fpsTextView = findViewById(R.id.fpsTextView)

        setupGL()
        setupButtons()

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(
                this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS
            )
        }

        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btnEdges).setOnClickListener {
            currentMode = MODE_EDGES_OVERLAY
            glSurfaceView.visibility = View.VISIBLE
            previewView.visibility = View.VISIBLE // Show camera
        }
        findViewById<Button>(R.id.btnEdgesBlack).setOnClickListener {
            currentMode = MODE_EDGES_BLACK
            glSurfaceView.visibility = View.VISIBLE
            previewView.visibility = View.GONE // Hide camera
        }
        findViewById<Button>(R.id.btnGrayscale).setOnClickListener {
            currentMode = MODE_GRAYSCALE
            glSurfaceView.visibility = View.VISIBLE
            previewView.visibility = View.GONE // Hide camera
        }
        findViewById<Button>(R.id.btnRaw).setOnClickListener {
            currentMode = MODE_RAW
            glSurfaceView.visibility = View.GONE
            previewView.visibility = View.VISIBLE // Show camera
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy ->
                        val currentTime = System.currentTimeMillis()
                        frameCount++
                        if (currentTime - lastFpsTimestamp >= 1000) {
                            val finalFrameCount = frameCount
                            fpsTextView.post { fpsTextView.text = "FPS: $finalFrameCount" }
                            frameCount = 0
                            lastFpsTimestamp = currentTime
                        }

                        if (currentMode != MODE_RAW) {
                            val yPlane = imageProxy.planes[0]
                            val uPlane = imageProxy.planes[1]
                            val vPlane = imageProxy.planes[2]
                            val yuvBytes = arrayOf(
                                yPlane.buffer.let { b -> ByteArray(b.remaining()).also { b.get(it) } },
                                uPlane.buffer.let { b -> ByteArray(b.remaining()).also { b.get(it) } },
                                vPlane.buffer.let { b -> ByteArray(b.remaining()).also { b.get(it) } }
                            )
                            val yuvStrides = intArrayOf(yPlane.rowStride, uPlane.rowStride, vPlane.rowStride)
                            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                            val rotatedWidth = if (rotationDegrees == 90 || rotationDegrees == 270) imageProxy.height else imageProxy.width
                            val rotatedHeight = if (rotationDegrees == 90 || rotationDegrees == 270) imageProxy.width else imageProxy.height
                            val outputBuffer = ByteArray(rotatedWidth * rotatedHeight)

                            val modeToProcess = if (currentMode == MODE_EDGES_BLACK) MODE_EDGES_OVERLAY else currentMode
                            NativeLib.processFrame(
                                yuvBytes, yuvStrides, imageProxy.width, imageProxy.height, rotationDegrees, modeToProcess, outputBuffer
                            )

                            frameRenderer.updateFrame(outputBuffer, rotatedWidth, rotatedHeight)
                            glSurfaceView.requestRender()
                        }

                        imageProxy.close()
                    }
                }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageAnalyzer
                )
            } catch (exc: Exception) {
                Log.e(TAG, "Use case binding failed", exc)
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun setupGL() {
        glSurfaceView.setEGLContextClientVersion(2)
        frameRenderer = ProcessedFrameRenderer(this)
        glSurfaceView.setZOrderOnTop(true)
        glSurfaceView.setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        glSurfaceView.holder.setFormat(android.graphics.PixelFormat.RGBA_8888)
        glSurfaceView.setRenderer(frameRenderer)
        glSurfaceView.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(
            baseContext, it
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                startCamera()
            } else {
                Toast.makeText(this, "Permissions not granted by the user.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    companion object {
        private const val TAG = "EdgeDetectionViewer"
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA)

        // Mode constants
        private const val MODE_EDGES_OVERLAY = 0
        private const val MODE_GRAYSCALE = 1
        private const val MODE_RAW = 2
        private const val MODE_EDGES_BLACK = 3 // New mode
    }
}