package com.brokentrail.edgedetectionviewer

import android.Manifest
import android.content.pm.PackageManager
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import android.widget.TextView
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewView = findViewById(R.id.previewView)
        glSurfaceView = findViewById(R.id.glSurfaceView)
        fpsTextView = findViewById(R.id.fpsTextView)

        // Initialize the GL renderer
        setupGL()

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(
                this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS
            )
        }

        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    private fun setupGL() {
        glSurfaceView.setEGLContextClientVersion(2)
        frameRenderer = ProcessedFrameRenderer(this)

        // This line is the key fix. It places our GL surface on top.
        glSurfaceView.setZOrderOnTop(true)

        // These lines make the GL surface transparent.
        glSurfaceView.setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        glSurfaceView.holder.setFormat(android.graphics.PixelFormat.RGBA_8888)

        glSurfaceView.setRenderer(frameRenderer)
        glSurfaceView.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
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
//                            Log.d(TAG, "FPS: $frameCount")
                            val finalFrameCount = frameCount

                            fpsTextView.post {
                                fpsTextView.text = "FPS: $finalFrameCount"
                            }
                            frameCount = 0
                            lastFpsTimestamp = currentTime
                        }
                        // Get the YUV planes and their strides from the camera image.
                        val yPlane = imageProxy.planes[0]
                        val uPlane = imageProxy.planes[1]
                        val vPlane = imageProxy.planes[2]
                        val yuvBytes = arrayOf(
                            yPlane.buffer.let { b -> ByteArray(b.remaining()).also { b.get(it) } },
                            uPlane.buffer.let { b -> ByteArray(b.remaining()).also { b.get(it) } },
                            vPlane.buffer.let { b -> ByteArray(b.remaining()).also { b.get(it) } }
                        )
                        val yuvStrides = intArrayOf(yPlane.rowStride, uPlane.rowStride, vPlane.rowStride)

                        // Get the rotation of the image.
                        val rotationDegrees = imageProxy.imageInfo.rotationDegrees

                        // Calculate the final dimensions after rotation.
                        val rotatedWidth = if (rotationDegrees == 90 || rotationDegrees == 270) imageProxy.height else imageProxy.width
                        val rotatedHeight = if (rotationDegrees == 90 || rotationDegrees == 270) imageProxy.width else imageProxy.height

                        // Create the output buffer with the correct rotated size.
                        val outputBuffer = ByteArray(rotatedWidth * rotatedHeight)

                        // Call our C++ function to process the frame.
                        NativeLib.processFrame(
                            yuvBytes,
                            yuvStrides,
                            imageProxy.width,
                            imageProxy.height,
                            rotationDegrees,
                            outputBuffer
                        )

                        // Update the OpenGL renderer with the processed data and the correct rotated dimensions.
                        frameRenderer.updateFrame(outputBuffer, rotatedWidth, rotatedHeight)
                        glSurfaceView.requestRender()

                        // IMPORTANT: Close the imageProxy to allow the next frame to be processed.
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
    }
}