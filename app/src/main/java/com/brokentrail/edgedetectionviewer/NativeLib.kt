package com.brokentrail.edgedetectionviewer

object NativeLib {
    init {
        System.loadLibrary("edgedetectionviewer")
    }

    external fun stringFromJNI(): String
}