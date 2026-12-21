shader_type spatial;
render_mode diffuse_burley, specular_schlick_ggx;
#include "res://shaders/night.gdshaderinc"
global uniform float wet;
uniform sampler2D height_tex : filter_nearest, repeat_disable;
uniform sampler2D ctrl_tex : filter_linear, repeat_disable;
uniform sampler2D tn_tex : filter_linear, repeat_disable;
uniform sampler2D macro_tex : filter_linear_mipmap, repeat_disable;
uniform sampler2DArray alb : source_color, filter_linear_mipmap_anisotropic, repeat_enable;
uniform sampler2DArray nrm : filter_linear_mipmap, repeat_enable;
uniform float step_cells = 1.0;
varying vec3 wp;
varying float dist;
void vertex() {
	vec3 w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	ivec2 c = clamp(ivec2(round((w.xz + 1536.0) * 0.5)), ivec2(0), ivec2(1536));
	float h = texelFetch(height_tex, c, 0).r;
	float road = texelFetch(tn_tex, c, 0).b;
	float lod = COLOR.g;                       // cells per quad / 8
	h -= road * (0.16 + lod * 8.0 * 0.30);     // keep the bed under the road ribbon at every LOD
	h -= COLOR.r * (1.5 + lod * 24.0);         // skirts
	VERTEX.y = h - MODEL_MATRIX[3].y;
	wp = vec3(w.x, h, w.z);
	NORMAL = vec3(0.0, 1.0, 0.0);
	dist = distance(CAMERA_POSITION_WORLD, wp);
}
void acc(float layer, float w, vec2 uv, vec2 dx, vec2 dy, inout vec3 a, inout vec3 n, inout float t) {
	if (w > 0.02) {
		vec3 al = textureGrad(alb, vec3(uv, layer), dx, dy).rgb;
		// height-ish blending: brighter grains win, gives crisp transitions
		float k = w * (0.35 + 1.3 * dot(al, vec3(0.333)));
		a += al * k;
		n += textureGrad(nrm, vec3(uv, layer), dx, dy).rgb * k;
		t += k;
	}
}
void fragment() {
	vec2 muv = (wp.xz + 1536.0) / 3072.0;
	vec2 tuv = ((wp.xz + 1536.0) * 0.5 + 0.5) / 1537.0;
	vec4 c = texture(ctrl_tex, tuv);
	vec4 tn = texture(tn_tex, tuv);
	vec3 N = vec3(tn.r * 2.0 - 1.0, 0.0, tn.g * 2.0 - 1.0);
	N.y = sqrt(max(0.05, 1.0 - dot(N.xz, N.xz)));
	float slope = 1.0 - N.y;
	float rock = smoothstep(0.13, 0.30, slope + (c.a * 0.04));
	float town = tn.a;
	vec4 w = c * (1.0 - rock) * (1.0 - town);
	float dirt = max(0.0, 1.0 - c.r - c.g - c.b - c.a) * (1.0 - rock) * (1.0 - town);
	// two tiling scales, cross-faded with distance to hide repetition
	float far = smoothstep(28.0, 95.0, dist);
	float sc = mix(0.23, 0.052, step(0.5, far));
	float edge = abs(far - 0.5) * 2.0;
	vec2 uv = wp.xz * sc;
	vec2 dx = dFdx(wp.xz) * sc, dy = dFdy(wp.xz) * sc;
	vec3 a = vec3(0.0), n = vec3(0.0); float t = 0.0001;
	acc(0.0, w.r, uv * 0.8, dx * 0.8, dy * 0.8, a, n, t);
	acc(1.0, w.g, uv, dx, dy, a, n, t);
	acc(2.0, dirt, uv, dx, dy, a, n, t);
	acc(3.0, w.b, uv, dx, dy, a, n, t);
	acc(4.0, w.a, uv, dx, dy, a, n, t);
	acc(6.0, town, uv * 1.5, dx * 1.5, dy * 1.5, a, n, t);
	if (rock > 0.02) {
		bool xa = abs(N.x) > abs(N.z);
		vec2 q = xa ? wp.zy : wp.xy;
		float rs = mix(0.11, 0.03, step(0.5, far));
		acc(5.0, rock * 1.3, q * rs, dFdx(q) * rs, dFdy(q) * rs, a, n, t);
	}
	a /= t; n /= t;
	vec3 mac = texture(macro_tex, muv).rgb * 2.0;
	a *= mac;
	a = mix(a, a * vec3(0.72, 0.68, 0.66), w.a);                       // volcanic ground is darker
	float snow = smoothstep(296.0, 322.0, wp.y + (n.x - 0.5) * 24.0) * smoothstep(0.42, 0.22, slope);
	a = mix(a, vec3(0.56, 0.60, 0.67) * (0.86 + 0.28 * n.x), snow);
	vec3 d = vec3((n.xy * 2.0 - 1.0) * mix(1.0, 0.35, far), 0.0);
	vec3 wn = normalize(N + vec3(d.x, 0.0, -d.y) * 0.85);
	NORMAL = normalize((VIEW_MATRIX * vec4(wn, 0.0)).xyz);
	float damp = wet * (1.0 - snow);
	float shore = smoothstep(1.1, 0.35, wp.y);
	damp = max(damp * 0.75, shore);
	ALBEDO = a * mix(1.0, 0.58, damp);
	ROUGHNESS = mix(clamp(n.z, 0.55, 1.0), 0.38, damp);
	SPECULAR = mix(0.28, 0.5, damp);
	AO = 1.0;
	EMISSION = ALBEDO * night_light(wp, 0.0);
}
