precision mediump float;
varying vec2 vTexCoord;
uniform sampler2D sTexture;
void main() {
    // The Canny output is grayscale (1-channel), stored in the 'r' component of the texture.
    float intensity = texture2D(sTexture, vTexCoord).r;
    // Draw the pixel as white where there's an edge (intensity=1.0) and black otherwise.
    gl_FragColor = vec4(intensity, intensity, intensity, intensity);
}