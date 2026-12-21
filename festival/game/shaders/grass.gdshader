shader_type spatial;
render_mode cull_disabled, diffuse_lambert_wrap, specular_disabled, shadows_disabled;
#include "res://shaders/night.gdshaderinc"
// every tuft wraps around the camera and reads terrain height + biome itself: endless grass, zero CPU work
global uniform float wind_t;
global uniform vec3 cam_pos;
uniform sampler2D tex : source_color, filter_linear_mipmap, repeat_disable;
uniform sampler2D height_tex : filter_nearest, repeat_disable;
uniform sampler2D ctrl_tex : filter_linear, repeat_disable;
uniform sampler2D tn_tex : filter_linear, repeat_disable;
uniform sampler2D noise_tex : filter_linear, repeat_enable;
uniform float R = 90.0;
varying vec3 col; varying vec3 nl;
void vertex() {
	vec3 o = MODEL_MATRIX[3].xyz;
	vec2 p = o.xz + floor((cam_pos.xz - o.xz) / R + 0.5) * R;
	vec2 g = (p + 1536.0) * 0.5; ivec2 i = ivec2(floor(g)); vec2 f = g - floor(g);
	i = clamp(i, ivec2(0), ivec2(1535));
	float h = mix(mix(texelFetch(height_tex, i, 0).r, texelFetch(height_tex, i + ivec2(1, 0), 0).r, f.x), mix(texelFetch(height_tex, i + ivec2(0, 1), 0).r, texelFetch(height_tex, i + ivec2(1), 0).r, f.x), f.y);
	vec2 uv = (g + 0.5) / 1537.0;
	vec4 c = textureLod(ctrl_tex, uv, 0.0); vec4 t = textureLod(tn_tex, uv, 0.0);
	float n = textureLod(noise_tex, p * 0.021, 0.0).r;
	float dry = clamp(1.0 - c.r - c.g - c.b - c.a, 0.0, 1.0);
	float dens = max(max(c.g, c.b * 0.7), dry * 0.30 * step(0.55, n)) * (1.0 - t.a) * (1.0 - smoothstep(0.02, 0.2, t.b));
	dens *= smoothstep(R * 0.5, R * 0.36, distance(p, cam_pos.xz)) * step(1.6, h);
	float r = INSTANCE_CUSTOM.x;
	float s = dens > r * 0.75 ? mix(0.55, 1.25, INSTANCE_CUSTOM.y) * smoothstep(0.0, 0.45, dens) * (0.65 + 0.8 * n) : 0.0;
	vec3 v = mat3(MODEL_MATRIX) * VERTEX * s;
	float k = clamp(VERTEX.y / 0.6, 0.0, 1.0);
	v.xz += vec2(sin(wind_t * 1.7 + p.x * 0.21 + p.y * 0.13), cos(wind_t * 1.3 + p.y * 0.2)) * 0.11 * k * k * s;
	vec2 away = p - car_pos.xz; float dc = length(away);
	v.xz += normalize(away + 0.001) * smoothstep(2.2, 0.8, dc) * 0.45 * k * s; v.y *= 1.0 - 0.6 * smoothstep(2.0, 0.8, dc);
	VERTEX = transpose(mat3(MODEL_MATRIX)) * (vec3(p.x, h, p.y) + v - o);          // real position, so fog and lights see it too
	vec3 gc = mix(vec3(0.62, 0.80, 0.36), vec3(0.98, 0.88, 0.46), n);
	col = mix(gc, vec3(0.42, 0.66, 0.28), c.b); col = mix(col, vec3(1.05, 0.86, 0.52), dry) * mix(0.45, 1.05, k);
	NORMAL = vec3(0.0, 1.0, 0.0); nl = night_light(vec3(p.x, h, p.y), 0.0);
}
void fragment() {
	vec4 t = texture(tex, UV);
	ALBEDO = t.rgb * col; ALPHA = t.a; ALPHA_SCISSOR_THRESHOLD = 0.35; ROUGHNESS = 1.0;
	NORMAL = normalize((VIEW_MATRIX * vec4(0.0, 1.0, 0.0, 0.0)).xyz); BACKLIGHT = ALBEDO * 0.18;
	EMISSION = ALBEDO * nl;
}
