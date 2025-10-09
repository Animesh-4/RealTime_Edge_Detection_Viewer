# Real-Time Edge Detection Viewer

This project is a submission for the Software Engineering Intern (R&D) technical assessment. It is an Android application that captures a live camera feed, processes it in real-time using OpenCV in C++, renders the output with OpenGL ES, and includes a simple web-based viewer.

## Features Implemented

### Android App
- **Live Camera Feed:** Utilizes CameraX with a `PreviewView` to display a low-latency, real-time camera stream.
- **Native C++ Processing:** Each camera frame is passed to a native C++ layer via JNI for processing.
- **OpenCV Filters:** The C++ layer uses OpenCV to apply different visual effects based on user selection:
    - Canny Edge Detection
    - Grayscale View
- **OpenGL ES 2.0 Rendering:** The processed frame is rendered as a texture on a `GLSurfaceView`, correctly handling aspect ratio and orientation.
- **(Bonus) Mode Switching:** UI buttons allow the user to toggle between multiple view modes in real-time: Edges on Camera, Edges on Black, Grayscale, and Raw Camera Feed.
- **(Bonus) Real-Time FPS Counter:** An on-screen FPS counter displays the real-time performance of the processing pipeline.

### Web Viewer
- **TypeScript Project:** A minimal web project built with TypeScript and HTML, demonstrating project setup and build process with `tsc`.
- **Static Frame Display:** The web page displays a static sample image captured from the working Android app.
- **Text Overlay:** The script adds a text overlay for sample frame stats like FPS and resolution.

## Demo

**Android App in Action (Mode Switching)**
<br><p align="center">
<img src="https://raw.githubusercontent.com/Animesh-4/RealTime_Edge_Detection_Viewer/main/web-viewer/src/assets/recording.gif"
alt="Android App Demo GIF" width="250" style="border-radius:8px;">
</p>
<!-- Single-row, centered, responsive -->
<div style="display:flex; justify-content:center; gap:20px; flex-wrap:wrap; align-items:center">
  <img src="https://raw.githubusercontent.com/Animesh-4/RealTime_Edge_Detection_Viewer/main/web-viewer/src/assets/sample-frame.png"
       alt="Sample Frame" style="width:200px; height:auto; display:block; border-radius:6px;">
  <img src="https://raw.githubusercontent.com/Animesh-4/RealTime_Edge_Detection_Viewer/main/web-viewer/src/assets/Edges(Black).png"
       alt="Edges (Black)" style="width:200px; height:auto; display:block; border-radius:6px;">
  <img src="https://raw.githubusercontent.com/Animesh-4/RealTime_Edge_Detection_Viewer/main/web-viewer/src/assets/Grayscale.png"
       alt="Grayscale" style="width:200px; height:auto; display:block; border-radius:6px;">
  <img src="https://raw.githubusercontent.com/Animesh-4/RealTime_Edge_Detection_Viewer/main/web-viewer/src/assets/Raw-image.png"
       alt="Raw image" style="width:200px; height:auto; display:block; border-radius:6px;">

</div>

**Standalone Web Viewer**
<br><p align = "center">
<img src="https://raw.githubusercontent.com/Animesh-4/RealTime_Edge_Detection_Viewer/main/web-viewer/src/assets/web-viewer.png"
alt="Web Viewer Screenshot"
style="max-width:600px; width:90%; height:auto; border-radius:6px; margin-top:8px;">
</p>


## Setup Instructions

### Prerequisites
- Android Studio (latest version recommended)
- NDK and CMake (installed via Android Studio's SDK Manager)
- OpenCV Android SDK (e.g., version 4.x)
- Node.js and npm (for the web viewer's build tools)

### Android App
1.  Clone the repository: `git clone <your-repo-url>`
2.  Download the **OpenCV Android SDK** from the [official releases page](https://github.com/opencv/opencv/releases).
3.  Unzip the SDK to a known location on your computer.
4.  Open the file `android-app/app/src/main/cpp/CMakeLists.txt`.
5.  On line 7, update the placeholder path in `set(OpenCV_DIR "...")` to the full path of the `sdk/native/jni` folder from the OpenCV SDK you just unzipped.
6.  Open the `android-app` folder in Android Studio.
7.  Let Gradle sync the project.
8.  Build and run the app on a physical Android device.

### Web Viewer (Static Version)
1.  Navigate to the `web-viewer` directory in your terminal: `cd web-viewer`.
2.  Install dependencies: `npm install typescript --save-dev`.
3.  Compile the TypeScript code: `npx tsc`.
4.  Open the `web-viewer/src/index.html` file directly in your web browser to view the page.

## Architecture Explanation

### Android App Frame Flow
The application operates on two parallel rendering streams for a responsive user experience.

1.  **Frame Capture:** The CameraX API is configured with two "use cases":
    - A `Preview` use case streams frames directly to a `PreviewView` with very low latency. This serves as the live color background.
    - An `ImageAnalysis` use case provides a separate, sequential stream of frames for processing on a background thread.

2.  **JNI Bridge:** For each frame from `ImageAnalysis`, the YUV image data, dimensions, rotation, and the currently selected processing mode are passed from Kotlin to the native C++ layer by calling the `NativeLib.processFrame` function.

3.  **C++ & OpenCV Processing:** The C++ function receives the data. It wraps the Y-plane (grayscale) data in an OpenCV `cv::Mat`, applies the correct rotation using `cv::rotate`, and then runs a `switch` statement based on the selected mode to either apply `cv::Canny` or pass the grayscale image through.

4.  **OpenGL ES Rendering:** The processed byte array is returned to Kotlin. It is then passed to a custom `ProcessedFrameRenderer` which runs on a `GLSurfaceView`. The renderer uploads the byte array to the GPU as a `GL_LUMINANCE` texture and draws it onto a quad. A transformation matrix is calculated per-frame and passed to the vertex shader to correct for aspect ratio, ensuring the overlay is not stretched or distorted.

### Web Viewer
The web viewer is a simple, client-side application that demonstrates proficiency with TypeScript and DOM manipulation.
- It consists of a single `index.html` file that links to a `main.js` script.
- The TypeScript source (`main.ts`) is compiled to JavaScript using `tsc`.
- When the page loads, the script runs, finds the image and div elements by their ID, and updates their content to display a static, locally stored image and hardcoded sample text.