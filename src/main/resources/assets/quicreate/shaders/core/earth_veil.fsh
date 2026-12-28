#version 150

// The Star Nose's scent wave: it runs outward from the wearer over whatever is in sight, and all it has passed lies in cold blue.

uniform sampler2D Sampler0; // how far off everything is
uniform mat4 Back;          // from the picture back into the world, measured from the eye
uniform vec3 Nose;          // where the wave comes from, measured from the eye
uniform vec3 Place;         // where the eye is, so that the grain lies still on the ground
uniform float Front;        // how far the wave has got
uniform float Reach;        // how far it goes
uniform float Clouds;       // the underside of the clouds, measured from the eye
uniform float Strength;
uniform float Lines;        // how far off the edges of things are drawn

in vec2 at;

out vec4 fragColor;

const vec3 LOW = vec3(0.031, 0.118, 0.290), HIGH = vec3(0.063, 0.227, 0.463), CREST = vec3(0.60, 0.90, 1.0);

float grain(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

// Squares as large as a few of the blocks' own pixels, larger far away, so that they never swim.
vec3 squares(vec3 p, float far) {
    float s = clamp(exp2(floor(log2(90.0 / max(far, 0.1)))), 0.25, 8.0);
    return (floor((p + Place) * s) + 0.5) / s - Place;
}

// A sharp front, a tail that crumbles away behind it, and two weaker waves that follow.
float crest(vec3 p, vec3 cell, float wide) {
    float x = Front - distance(cell, Nose);
    float g = x < 0.0 ? 0.0 : exp(-x / (1.5 * wide));
    float a = (x - 6.0 * wide) / (0.9 * wide), b = (x - 11.0 * wide) / (1.1 * wide);
    float tail = 0.55 * exp(-a * a) + 0.3 * exp(-b * b) + 0.75 * g;
    return clamp(g * g * 0.9 + step(grain(cell + Place), tail) * tail * 0.8, 0.0, 1.0);
}

vec3 place(vec2 uv) {
    vec4 there = Back * vec4(uv * 2.0 - 1.0, texture(Sampler0, uv).r * 2.0 - 1.0, 1.0);
    return there.xyz / there.w;
}

// How far this neighbour is off the plane of the face one looks at, as a slope: 0 on the same face, more past an edge.
float off(vec3 n, vec3 p, vec3 q) {
    vec3 d = q - p;
    return abs(dot(n, d)) / max(length(d), 1e-5);
}

void main() {
    float depth = texture(Sampler0, at).r;
    vec3 p = place(at);
    float far = length(p), wide = 1.0 + Front * 0.022, ends = 1.0 - smoothstep(Reach * 0.75, Reach, Front);
    vec3 way = p / far;
    float under, light = 0.0, line = 0.0;
    vec3 rock = mix(LOW, HIGH, at.y);
    bool cloud = far > 24.0 && p.y > Clouds - 0.6 && p.y < Clouds + 4.8;
    if (depth > 0.99999 || cloud || distance(p.xz, Nose.xz) > Reach + 8.0) {
        under = smoothstep(Reach * 0.45, Reach, Front);           // nothing there but sky, or clouds, which go with it: blue last of all, and all at once
    } else {
        vec2 px = 1.0 / vec2(textureSize(Sampler0, 0));
        vec3 l = place(at - vec2(px.x, 0.0)), r = place(at + vec2(px.x, 0.0)), d = place(at - vec2(0.0, px.y)), u = place(at + vec2(0.0, px.y));
        // of the two neighbours either way the one on the same face
        vec3 n = cross(distance(l, p) < distance(r, p) ? p - l : r - p, distance(d, p) < distance(u, p) ? p - d : u - p);
        n = dot(n, n) > 0.0 ? normalize(n) : way;
        if (dot(n, way) < 0.0) n = -n;
        vec3 cell = squares(p + n * 0.02, far);                   // a little way into the block, or the grain on its face flickers
        under = smoothstep(0.0, 1.2 * wide, Front - distance(cell, Nose));
        light = crest(p, cell, wide);
        // close by one has to find one's way: every side of the rock has a shade of its own, lighter the nearer it is, and its edges are drawn
        float near = 1.0 - smoothstep(Lines * 0.35, max(Lines, 0.01), far);
        if (near > 0.0) {
            float lit = n.y < -0.5 ? 1.0 : n.y > 0.5 ? 0.15 : abs(n.x) > abs(n.z) ? 0.38 : 0.62;     // n looks away from the eye
            rock = mix(rock, mix(vec3(0.016, 0.060, 0.170), vec3(0.150, 0.420, 0.690), lit * (0.55 + 0.45 * near)), near);
            float edge = max(max(off(n, p, l), off(n, p, r)), max(off(n, p, d), off(n, p, u)));
            vec3 g = abs(fract(p + Place + n * 0.02 + 0.5) - 0.5), a = abs(n);      // and faintly, every block
            float thin = 0.012 + far * 0.0016, grid = 1.0 - smoothstep(thin * 0.5, thin, min(min(g.x + a.x * 9.0, g.y + a.y * 9.0), g.z + a.z * 9.0));
            line = near * max(smoothstep(0.25, 0.5, edge), 0.22 * grid * (1.0 - smoothstep(10.0, 22.0, far)));
        }
    }
    float down = Nose.y - 1.0;                                     // the ground the wearer stands on: there the ring runs on behind walls and hills
    if (way.y * down > 0.0 && down / way.y > far + 0.5) {
        vec3 q = way * (down / way.y);
        light = max(light, 0.4 * smoothstep(0.02, 0.1, abs(way.y)) * crest(q, squares(q + vec3(0.0, -0.02, 0.0), length(q)), wide));
    }
    light *= ends;
    fragColor = vec4(mix(mix(rock, vec3(0.45, 0.80, 1.0), line * 0.85), CREST, light), max(under * 0.87, light * 0.9) * Strength);
}
