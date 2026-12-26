#version 150

// Buildings and ores under the Star Nose: not there until the wave comes by, bright for a moment as it does.

uniform vec4 ColorModulator;
uniform vec3 Nose;   // where the wave comes from, as the eye sees it
uniform float Front;
uniform float Reach;
uniform float Halo;  // for the glow round the ores: how much stronger it is in the wave

in vec3 seen;
in vec4 tint;

out vec4 fragColor;

void main() {
    float x = Front - distance(seen, Nose);
    if (x < 0.0) discard;
    float light = exp(-x / (2.4 * (1.0 + Front * 0.022))) * (1.0 - smoothstep(Reach * 0.75, Reach, Front));
    fragColor = vec4(mix(tint.rgb, vec3(0.78, 0.95, 1.0), light * 0.55), min(tint.a * ColorModulator.a * (1.0 + Halo * light), 1.0));
}
