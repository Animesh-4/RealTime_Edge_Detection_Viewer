# For more information about using CMake with Android Studio, read the
# documentation: https://d.android.com/studio/projects/add-native-code.html.
# For more examples on how to use CMake, see https://github.com/android/ndk-samples.

# Sets the minimum CMake version required for this project.
cmake_minimum_required(VERSION 3.22.1)

# Declares the project name. The project name can be accessed via ${ PROJECT_NAME},
# Since this is the top level CMakeLists.txt, the project name is also accessible
# with ${CMAKE_PROJECT_NAME} (both CMake variables are in-sync within the top level
# build script scope).
project("edgedetectionviewer")

# Creates and names a library, sets it as either STATIC
# or SHARED, and provides the relative paths to its source code.
# You can define multiple libraries, and CMake builds them for you.
# Gradle automatically packages shared libraries with your APK.
#
# In this top level CMakeLists.txt, ${CMAKE_PROJECT_NAME} is used to define
# the target library name; in the sub-module's CMakeLists.txt, ${PROJECT_NAME}
# is preferred for the same purpose.
#
# In order to load a library into your app from Java/Kotlin, you must call
# System.loadLibrary() and pass the name of the library defined here;
# for GameActivity/NativeActivity derived applications, the same library name must be
# used in the AndroidManifest.xml file.
# --- OpenCV Integration ---
# IMPORTANT: UPDATE THIS PATH to where you extracted the OpenCV Android SDK
set(OpenCV_DIR "C:/Users/aniau/Downloads/OpenCV-android-sdk/sdk/native/jni")

# This command finds the OpenCV package using the directory set above
find_package(OpenCV REQUIRED)

# Add our native C++ source file
add_library(edgedetectionviewer SHARED native-lib.cpp)

# Find and link the Android logging library
find_library(log-lib log)

# --- Link All Libraries ---
# We add ${OpenCV_LIBS} to link our code against OpenCV
target_link_libraries(
        edgedetectionviewer
        ${log-lib}
        ${OpenCV_LIBS} )