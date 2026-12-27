#version 150

uniform sampler2D Scene;
uniform float Aspect;
uniform float Clock;
uniform vec4 Ripple0; // where it is, how far it has run, how strong (negative strength pulls: a hole in space)
uniform vec4 Ripple1;
uniform vec4 Ripple2;
uniform vec4 Ripple3;
uniform vec4 Grade;   // stopped time, impact frame, broken space, vignette
uniform vec4 Tint;
uniform vec4 Heart;   // where space breaks; z = speed lines

in vec2 uv;
out vec4 fragColor;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
vec2 hash2(vec2 p) { return vec2(hash(p), hash(p + 17.3)); }

vec2 bend(vec4 r, vec2 p, inout float split) {
    if (r.w == 0.0) return vec2(0.0);
    vec2 d = (p - r.xy) * vec2(Aspect, 1.0);
    float l = length(d) + 1e-4;
    vec2 n = d / l;
    float k;
    if (r.w > 0.0) {
        float w = 0.035 + r.z * 0.22;
        float x = (l - r.z) / w;
        k = -x * exp(-x * x) * r.w;
        split += abs(k) * 0.22;
    } else {
        // the light is dragged round and in
        float q = r.z / l;
        k = r.w * q * q * exp(-l * 1.6);
        k = max(k, -l);
        float a = k * 5.0;
        n = vec2(n.x * cos(a) - n.y * sin(a), n.x * sin(a) + n.y * cos(a));
        split += abs(k) * 0.12;
    }
    return n * k / vec2(Aspect, 1.0);
}

void main() {
    vec2 p = uv;
    float split = 0.0, edge = 0.0;
    if (Grade.z > 0.001) {
        vec2 g = (uv - Heart.xy) * vec2(Aspect, 1.0);
        // shards: small round the heart of it, large outside
        float l = length(g);
        vec2 q = g * (5.5 / (0.35 + l * 1.4));
        vec2 c = floor(q);
        float m1 = 9.0, m2 = 9.0;
        vec2 id = c;
        for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
            vec2 o = c + vec2(x, y);
            float d = length(o + hash2(o) - q);
            if (d < m1) { m2 = m1; m1 = d; id = o; } else if (d < m2) m2 = d;
        }
        float near = smoothstep(Heart.w, Heart.w * 0.55, l);
        vec2 off = (hash2(id + 3.1) - 0.5) * 0.17 * Grade.z * near;
        p += off + g * (hash(id) - 0.4) * 0.14 * Grade.z * near;
        edge = smoothstep(0.045, 0.0, m2 - m1) * near * min(1.0, Grade.z * 1.6);
        split += Grade.z * 0.006 * near;
    }
    vec2 b = bend(Ripple0, p, split) + bend(Ripple1, p, split) + bend(Ripple2, p, split) + bend(Ripple3, p, split);
    p = clamp(p + b, vec2(0.001), vec2(0.999));
    vec2 ca = normalize(uv - 0.5 + 1e-4) * min(split, 0.008) + b * 0.06;
    vec3 col = vec3(texture(Scene, clamp(p + ca, 0.001, 0.999)).r, texture(Scene, p).g, texture(Scene, clamp(p - ca, 0.001, 0.999)).b);
    col += edge * vec3(0.42, 0.46, 0.70);
    float lum = dot(col, vec3(0.299, 0.587, 0.114));
    if (Grade.x > 0.001) {
        vec3 cold = vec3(pow(lum, 0.92)) * vec3(0.80, 0.86, 1.0);
        // what he has made himself keeps its violet: only the world loses its colour
        col = mix(col, cold, Grade.x * (1.0 - 0.85 * smoothstep(0.02, 0.12, min(col.r, col.b) - col.g)));
    }
    if (Tint.a > 0.001) col = mix(col, col * Tint.rgb * 1.7 + Tint.rgb * 0.035, Tint.a);
    vec2 v = (uv - Heart.xy) * vec2(Aspect, 1.0);
    if (Heart.z > 0.001) {
        // lines that run in from the rim, as a pen would draw them
        float a = atan(v.y, v.x);
        float n = hash(vec2(floor(a * 26.0), floor(Clock * 0.5)));
        float inside = 0.42 + 0.4 * hash(vec2(floor(a * 26.0), 4.0 + floor(Clock * 0.5)));
        float line = step(0.62, n) * smoothstep(inside, inside + 0.35, length(v)) * (1.0 - abs(fract(a * 26.0) - 0.5) * 2.0);
        col = mix(col, vec3(1.0), line * Heart.z);
    }
    if (Grade.y > 0.001) {
        float t = smoothstep(0.24, 0.42, dot(col, vec3(0.333)));
        col = mix(col, mix(vec3(0.96) , Tint.rgb * 0.10, t), Grade.y);
    }
    vec2 e = uv - 0.5;
    col *= 1.0 - Grade.w * smoothstep(0.18, 0.62, dot(e, e) * 1.6);
    fragColor = vec4(col, 1.0);
}
