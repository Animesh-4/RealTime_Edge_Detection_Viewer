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
        jbyteArray output_bytes) {

    jbyteArray y_byte_array = (jbyteArray) env->GetObjectArrayElement(yuv_bytes, 0);
    jbyteArray u_byte_array = (jbyteArray) env->GetObjectArrayElement(yuv_bytes, 1);
    jbyteArray v_byte_array = (jbyteArray) env->GetObjectArrayElement(yuv_bytes, 2);

    jbyte *y_ptr = env->GetByteArrayElements(y_byte_array, nullptr);
    jbyte *u_ptr = env->GetByteArrayElements(u_byte_array, nullptr);
    jbyte *v_ptr = env->GetByteArrayElements(v_byte_array, nullptr);

    jint *strides_ptr = env->GetIntArrayElements(yuv_strides, nullptr);
    int y_stride = strides_ptr[0];
    int u_stride = strides_ptr[1];
    int v_stride = strides_ptr[2];

    cv::Mat y_mat(height, y_stride, CV_8UC1, y_ptr);
    cv::Mat u_mat(height / 2, u_stride, CV_8UC1, u_ptr);
    cv::Mat v_mat(height / 2, v_stride, CV_8UC1, v_ptr);

    cv::Mat y_mat_cropped = y_mat(cv::Rect(0, 0, width, height));

    cv::Mat rgba_mat(height, width, CV_8UC4);

    cv::Mat gray_mat = y_mat_cropped;

    cv::Mat edges_mat;
    cv::Canny(gray_mat, edges_mat, 50, 150);

    jbyte* output_ptr = env->GetByteArrayElements(output_bytes, nullptr);
    cv::Mat output_mat(height, width, CV_8UC1, output_ptr);

    edges_mat.copyTo(output_mat);

    env->ReleaseByteArrayElements(y_byte_array, y_ptr, JNI_ABORT);
    env->ReleaseByteArrayElements(u_byte_array, u_ptr, JNI_ABORT);
    env->ReleaseByteArrayElements(v_byte_array, v_ptr, JNI_ABORT);
    env->ReleaseByteArrayElements(output_bytes, output_ptr, 0);
    env->ReleaseIntArrayElements(yuv_strides, strides_ptr, JNI_ABORT);
}