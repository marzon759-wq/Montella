shader_type spatial;
#include "res://shaders/night.gdshaderinc"
global uniform float wet;
uniform sampler2D alb : source_color, filter_linear_mipmap_anisotropic, repeat_enable;
uniform sampler2D worn : source_color, filter_linear_mipmap, repeat_enable;
uniform sampler2D nrm : filter_linear_mipmap_anisotropic, repeat_enable;
uniform sampler2D side : source_color, filter_linear_mipmap, repeat_enable;
uniform sampler2D noise_tex : filter_linear_mipmap, repeat_enable;
uniform float hw = 5.6;
uniform int kind = 0;       // 0 asphalt, 1 dirt, 2 cobble
varying vec3 wp;
void vertex() { wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz; }
float ln(float x, float c, float w, float fw) { return 1.0 - smoothstep(w - fw, w + fw, abs(x - c)); }
void fragment() {
	float x = UV.x, l = UV.y;
	vec2 uv = wp.xz;
	vec4 no = texture(noise_tex, uv * 0.013);
	vec4 no2 = texture(noise_tex, uv * 0.11);
	float fw = fwidth(x) * 0.7 + 0.004;
	vec3 n = texture(nrm, uv * (kind == 2 ? 0.36 : 0.24)).rgb;
	vec3 a = texture(alb, uv * (kind == 2 ? 0.36 : 0.24)).rgb;
	vec3 sd = texture(side, uv * 0.23).rgb;
	sd = mix(sd, vec3(0.55, 0.59, 0.66), smoothstep(294.0, 312.0, wp.y));      // snowy shoulders up on the volcano
	float rough = n.z, bump = 1.0, puddle = 0.0;
	if (kind == 0) {
		vec3 wn = texture(worn, uv * 0.17).rgb;
		a = mix(a, wn, smoothstep(0.45, 0.62, no.r));
		a *= 0.86 + 0.30 * no.g;
		a = mix(vec3(0.115, 0.112, 0.108), a, 0.58);       // calmer grain: less shimmer on small screens
		// polished wheel tracks and oil line
		float lane = abs(abs(x) - hw * 0.5);
		float track = smoothstep(0.55, 0.0, abs(lane - 0.85));
		a *= 1.0 + 0.16 * track; rough -= 0.10 * track;
		a *= 1.0 - 0.18 * smoothstep(0.5, 0.0, lane);
		// tar seams
		float seam = ln(fract(l / 38.0 + no.b * 0.03) * 38.0, 19.0, 0.05, fw) * step(0.5, no.g);
		a *= 1.0 - 0.5 * seam;
		// paint: double yellow centre / dashed white, solid edges; worn away by noise
		float wear = smoothstep(0.24, 0.42, no2.g + 0.12);
		float edge_l = ln(abs(x), hw - 0.42, 0.075, fw);
		float solid = step(0.52, texture(noise_tex, vec2(floor(l / 90.0) * 0.137, 0.31)).r);
		float dash = step(fract(l / 9.0), 0.45);
		float cen = mix(ln(x, 0.0, 0.07, fw) * dash, max(ln(x, 0.13, 0.055, fw), ln(x, -0.13, 0.055, fw)), solid);
		a = mix(a, vec3(0.78, 0.77, 0.74), edge_l * wear * 0.92);
		a = mix(a, vec3(0.86, 0.60, 0.10), cen * wear * 0.95);
		rough = mix(rough, 0.55, max(edge_l, cen) * wear);
		puddle = smoothstep(0.50, 0.66, no.b + no.r * 0.12 + 0.10 * smoothstep(hw * 0.5, hw, abs(x))) ;
	} else if (kind == 1) {
		float lane = abs(abs(x) - 1.35);
		float rut = smoothstep(0.75, 0.1, lane + (no2.r - 0.5) * 0.5);
		a *= (0.92 + 0.35 * (no.g - 0.3)); a = mix(a, a * vec3(0.80, 0.76, 0.72), rut);
		puddle = rut * smoothstep(0.42, 0.62, no.r);
	} else { a *= 0.85 + 0.35 * no.g; puddle = smoothstep(0.55, 0.7, no.b); }
	// sand and gravel creep in over the shoulder
	float e = abs(x) - hw + (no2.r - 0.5) * 1.1 + (no.g - 0.5) * 0.9;
	float sh = smoothstep(kind == 1 ? -1.6 : -0.25, kind == 1 ? 0.3 : 0.55, e);
	a = mix(a, sd * (0.85 + 0.3 * no.g), sh);
	rough = mix(rough, 0.95, sh);
	puddle *= (1.0 - sh) * smoothstep(0.25, 0.9, wet);
	float damp = wet * (1.0 - 0.4 * sh);
	a *= mix(1.0, 0.52, damp);
	rough = mix(rough, mix(0.34, 0.04, puddle), damp);
	vec3 d = vec3(n.x * 2.0 - 1.0, 0.0, -(n.y * 2.0 - 1.0)) * mix(0.8, 0.0, puddle) * bump;
	vec3 gn = normalize((INV_VIEW_MATRIX * vec4(NORMAL, 0.0)).xyz);
	NORMAL = normalize((VIEW_MATRIX * vec4(normalize(gn + d), 0.0)).xyz);
	ALBEDO = a; ROUGHNESS = clamp(rough, 0.03, 1.0); SPECULAR = mix(0.35, 0.6, damp);
	EMISSION = a * night_light(wp, 0.0);
}
