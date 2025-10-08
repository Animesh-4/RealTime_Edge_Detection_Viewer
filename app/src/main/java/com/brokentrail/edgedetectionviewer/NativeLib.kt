package com.brokentrail.edgedetectionviewer

object NativeLib {
    init {
        System.loadLibrary("edgedetectionviewer")
    }
    external fun stringFromJNI(): String
    external fun processFrame(yuvBytes: Array<ByteArray>, yuvStrides: IntArray, width: Int, height: Int, rotationDegrees: Int, mode: Int, output: ByteArray)
}