// This function will run once the HTML document is fully loaded.
document.addEventListener('DOMContentLoaded', () => {

    // Get a reference to the image element from our HTML file.
    const frameImage = document.getElementById('processed-frame') as HTMLImageElement;

    // Get a reference to the stats overlay div.
    const statsOverlay = document.getElementById('stats-overlay') as HTMLDivElement;

    if (frameImage) {
        // Set the 'src' attribute of the image tag to our sample frame.
        // The path is relative to the index.html file.
        frameImage.src = "assets/sample-frame.jpeg";
    }

    if (statsOverlay) {
        // Set the text content for the stats overlay.
        const resolution = "1280x720";
        const fps = "30 FPS (Sample)";
        statsOverlay.innerText = `Resolution: ${resolution}\n${fps}`;
    }
});