shader_type spatial;
#include "res://shaders/night.gdshaderinc"
varying vec3 nl;
global uniform float wet;
uniform vec3 color : source_color = vec3(0.8, 0.05, 0.02);
uniform vec3 color2 : source_color = vec3(0.8, 0.05, 0.02);   // flip tint seen at grazing angles
uniform float metal = 0.35;
uniform float rough = 0.24;
uniform float dirt = 0.0;
uniform float gap = 0.0;               // 1 = shut line: dark up close, melts into the paint far away (no dashed aliasing)
uniform float wetness = 0.0;
uniform sampler2D noise_tex : filter_linear_mipmap, repeat_enable;
#include "res://shaders/env.gdshaderinc"
uniform vec4 hubs = vec4(1.3, 1.3, 0.33, 0.40);         // axle z front/rear, hub height, tyre radius
varying vec3 op;
void vertex() { op = VERTEX; vec3 w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz; nl = night_light(w, 0.0) * (0.35 + 0.65 * clamp(normalize((MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz).y + 0.35, 0.0, 1.0)); }
void fragment() {
	float f = pow(1.0 - clamp(dot(NORMAL, VIEW), 0.0, 1.0), 2.2);
	vec3 c = mix(color, color2, f * 0.85);
	float fl = texture(noise_tex, op.xz * 9.0 + op.y * 7.0).g;                         // metallic flake
	c *= 0.93 + 0.22 * fl * metal;
	float n = texture(noise_tex, op.zy * 0.9).r * 0.6 + texture(noise_tex, op.xz * 2.7).g * 0.4;
	float low = smoothstep(0.95, 0.05, op.y) * 0.85 + 0.12 + 0.30 * smoothstep(-1.0, -2.2, -op.z);
	float d = smoothstep(0.35, 0.95, dirt * low * 1.5 + (n - 0.5) * 0.55) * step(0.01, dirt);
	ALBEDO = mix(c, vec3(0.30, 0.21, 0.14) * (0.8 + 0.4 * n), d * 0.9);
	float tub = step(min(distance(op.zy, vec2(-hubs.x, hubs.z)), distance(op.zy, vec2(hubs.y, hubs.z))), hubs.w);
	float gk = gap * mix(mix(1.0, 0.40, smoothstep(2.5, 9.0, -VERTEX.z)), 1.0, max(tub, step(op.y, hubs.z * 0.75))); ALBEDO *= 1.0 - gk;
	METALLIC = metal * (1.0 - d); ROUGHNESS = mix(rough, 0.9, d); SPECULAR = 0.55;
	CLEARCOAT = 1.0 - d; CLEARCOAT_ROUGHNESS = 0.04;
	float nv = clamp(dot(NORMAL, VIEW), 0.0, 1.0); float F = 0.045 + 0.955 * pow(1.0 - nv, 5.0);
	vec3 rw = (INV_VIEW_MATRIX * vec4(reflect(-VIEW, NORMAL), 0.0)).xyz; vec3 er = env_ref(rw, noise_tex);
	float occ = smoothstep(0.12, 0.55, op.y);
	EMISSION = er * (F * 0.72 + c * (0.20 + 0.35 * F)) * (1.0 - d) * mix(0.35, 1.0, occ) * (1.0 - gk);
	if (wetness > 0.01) { float b = texture(noise_tex, op.xz * 3.5 + op.y).b; ROUGHNESS = mix(ROUGHNESS, 0.10, wetness * smoothstep(0.4, 0.7, b)); }
	EMISSION += ALBEDO * nl * 0.62;
}
