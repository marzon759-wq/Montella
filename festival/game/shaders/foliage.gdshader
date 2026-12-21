shader_type spatial;
render_mode cull_disabled, diffuse_lambert_wrap, specular_disabled, shadows_disabled;
#include "res://shaders/night.gdshaderinc"
varying vec3 nl;
global uniform float wind_t;
global uniform float wet;
uniform sampler2D tex : source_color, filter_linear_mipmap, repeat_disable;
uniform float sway = 0.12;
uniform float height = 9.0;
uniform vec3 tint_a : source_color = vec3(1.0);
uniform vec3 tint_b : source_color = vec3(1.0);
varying vec3 tn;
void vertex() {
	vec3 o = MODEL_MATRIX[3].xyz;
	float ph = dot(o.xz, vec2(0.13, 0.17));
	float k = clamp(VERTEX.y / height, 0.0, 1.0); k *= k;
	float g = sin(wind_t * 1.1 + ph) * 0.6 + sin(wind_t * 2.3 + ph * 2.1) * 0.3;
	vec3 fl = vec3(sin(wind_t * 4.1 + VERTEX.x * 2.0 + ph), sin(wind_t * 3.4 + VERTEX.z * 2.3), cos(wind_t * 3.7 + VERTEX.y * 1.7)) * 0.022 * min(k * 4.0, 1.0);
	VERTEX += vec3(g, 0.0, g * 0.6) * sway * k * height * 0.12 + fl;
	NORMAL = normalize(NORMAL + vec3(0.0, 0.35, 0.0));
	tn = mix(tint_a, tint_b, INSTANCE_CUSTOM.x) * mix(1.0, 0.8, wet) * 0.72;
 nl = night_light((MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz, VERTEX.y); }
void fragment() {
	vec4 t = texture(tex, UV);
	if (!FRONT_FACING) NORMAL = -NORMAL;
	ALBEDO = t.rgb * COLOR.rgb * COLOR.rgb * tn;
	ALPHA = t.a; ALPHA_SCISSOR_THRESHOLD = 0.42; ROUGHNESS = 1.0;
 EMISSION += ALBEDO * nl; }
