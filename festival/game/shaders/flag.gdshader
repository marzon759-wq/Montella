shader_type spatial;
render_mode cull_disabled, diffuse_lambert_wrap;
global uniform float wind_t;
#include "res://shaders/night.gdshaderinc"
varying vec3 nl;
varying float inst;
const vec3 C[5] = {vec3(.85,.04,.32),vec3(.95,.36,.02),vec3(.95,.66,.04),vec3(.02,.45,.50),vec3(.30,.07,.50)};
void vertex() { float k = UV.x; float ph = MODEL_MATRIX[3].x * 0.3; VERTEX.z += sin(k * 6.0 - wind_t * 5.5 + ph + VERTEX.y) * 0.20 * k; VERTEX.x -= k * k * 0.10; VERTEX.y -= k * 0.08; inst = INSTANCE_CUSTOM.x; nl = night_light((MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz, 1.0); }
void fragment() {
	int i = int(floor(inst * 4.999)); vec3 a = C[i]; vec3 b = C[(i + 2) % 5];
	vec2 p = UV; float m = step(0.42, fract(p.y * 1.5 + abs(p.x - 0.5) * 0.7)); 
	ALBEDO = mix(a, b, m * step(0.25, p.y) * step(p.y, 0.75)); ROUGHNESS = 0.8; BACKLIGHT = ALBEDO * 0.5; EMISSION = ALBEDO * (nl + vec3(0.16, 0.13, 0.11) * night);
}
