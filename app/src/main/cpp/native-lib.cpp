#include <jni.h>
#include <string>
#include <opencv2/core.hpp>
#include <opencv2/imgproc.hpp>
#include <android/log.h>

extern "C" JNIEXPORT jstring JNICALL
Java_com_brokentrail_edgedetectionviewer_NativeLib_stringFromJNI(
        JNIEnv* env,
        jobject /* this */) {
    std::string hello = "Hello from C++";
    return env->NewStringUTF(hello.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_brokentrail_edgedetectionviewer_NativeLib_processFrame(
        JNIEnv *env,
        jobject /* this */,
        jobjectArray yuv_bytes,
        jintArray yuv_strides,
        jint width,
        jint height,
        jint rotationDegrees,
        jint mode,
        jbyteArray output_bytes) {

    jbyteArray y_byte_array = (jbyteArray) env->GetObjectArrayElement(yuv_bytes, 0);
    jbyte *y_ptr = env->GetByteArrayElements(y_byte_array, nullptr);
    jint *strides_ptr = env->GetIntArrayElements(yuv_strides, nullptr);
    int y_stride = strides_ptr[0];

    cv::Mat gray_mat(height, y_stride, CV_8UC1, y_ptr);
    cv::Mat gray_mat_cropped = gray_mat(cv::Rect(0, 0, width, height));


    cv::Mat rotated_mat;
    switch (rotationDegrees) {
        case 90:
            cv::rotate(gray_mat_cropped, rotated_mat, cv::ROTATE_90_CLOCKWISE);
            break;
        case 180:
            cv::rotate(gray_mat_cropped, rotated_mat, cv::ROTATE_180);
            break;
        case 270:
            cv::rotate(gray_mat_cropped, rotated_mat, cv::ROTATE_90_COUNTERCLOCKWISE);
            break;
        default:
            rotated_mat = gray_mat_cropped;
            break;
    }

    cv::Mat processed_mat;

    switch (mode) {
        case 0: // Canny Edges
            cv::Canny(rotated_mat, processed_mat, 50, 150);
            break;
        case 1: // Grayscale
            processed_mat = rotated_mat;
            break;
        default: // Default to grayscale
            processed_mat = rotated_mat;
            break;
    }


    jbyte* output_ptr = env->GetByteArrayElements(output_bytes, nullptr);
    cv::Mat output_mat(processed_mat.rows, processed_mat.cols, CV_8UC1, output_ptr);

    processed_mat.copyTo(output_mat);


    env->ReleaseByteArrayElements(y_byte_array, y_ptr, JNI_ABORT);
    env->ReleaseByteArrayElements(output_bytes, output_ptr, 0);
    env->ReleaseIntArrayElements(yuv_strides, strides_ptr, JNI_ABORT);
}