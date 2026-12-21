shader_type spatial;
render_mode cull_disabled, diffuse_lambert_wrap, specular_disabled, shadows_disabled;
#include "res://shaders/night.gdshaderinc"
varying vec3 nl;
uniform sampler2D tex : source_color, filter_linear_mipmap, repeat_disable;
uniform float gain = 1.05;
uniform vec2 cell = vec2(0.0);
uniform vec3 tint_a : source_color = vec3(1.0);
uniform vec3 tint_b : source_color = vec3(1.0);
varying vec3 tn;
void vertex() {
	// yaw-only billboard
	vec3 o = MODEL_MATRIX[3].xyz; float s = length(MODEL_MATRIX[1].xyz);
	vec3 f = CAMERA_POSITION_WORLD - o; f.y = 0.0; f = normalize(f + vec3(1e-4));
	vec3 r = vec3(f.z, 0.0, -f.x);
	vec3 w = o + (r * VERTEX.x + vec3(0.0, VERTEX.y, 0.0)) * s;
	VERTEX = (inverse(MODEL_MATRIX) * vec4(w, 1.0)).xyz;       // keeps fog distance right
	NORMAL = normalize(f + vec3(0.0, 1.2, 0.0)); NORMAL = normalize((inverse(MODEL_MATRIX) * vec4(NORMAL, 0.0)).xyz);
	nl = night_light(w, VERTEX.y);
	tn = mix(tint_a, tint_b, INSTANCE_CUSTOM.x);
}
void fragment() {
	vec4 t = texture(tex, (UV + cell) * vec2(0.25, 0.5));
	ALBEDO = t.rgb * tn * gain; ALPHA = t.a; ALPHA_SCISSOR_THRESHOLD = 0.4; ROUGHNESS = 1.0;
	EMISSION = ALBEDO * nl;
}
