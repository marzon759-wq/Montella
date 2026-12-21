shader_type spatial;
#include "res://shaders/night.gdshaderinc"
varying vec3 nl;
global uniform float wind_t;
varying vec3 tn;
const vec3 C[8] = {vec3(.80,.06,.25),vec3(.92,.55,.05),vec3(.05,.40,.48),vec3(.90,.88,.84),vec3(.08,.09,.12),vec3(.35,.10,.48),vec3(.12,.35,.70),vec3(.85,.30,.08)};
void vertex() {
	float r = INSTANCE_CUSTOM.x; tn = C[int(floor(r * 7.999))];
	float b = abs(sin(wind_t * 6.6 + r * 40.0)) * (0.05 + 0.16 * step(0.45, r));      // jump to the beat
	float arm = smoothstep(1.40, 1.75, VERTEX.y) * smoothstep(0.16, 0.30, abs(VERTEX.x));
	VERTEX.x += sin(wind_t * 6.6 + r * 9.0) * 0.12 * arm; VERTEX.xz += vec2(sin(wind_t * 3.3 + r * 20.0), 0.0) * 0.05 * VERTEX.y;
	VERTEX.y += b;
 nl = night_light((MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz, VERTEX.y); }
void fragment() { ALBEDO = tn * COLOR.rgb; ROUGHNESS = 0.8;  EMISSION += ALBEDO * nl; }
