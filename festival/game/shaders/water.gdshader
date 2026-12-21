shader_type spatial;
render_mode specular_schlick_ggx;
global uniform float wind_t;
uniform sampler2D height_tex : filter_linear, repeat_disable;
uniform sampler2D nrm : filter_linear_mipmap, repeat_enable;
uniform sampler2D noise_tex : filter_linear_mipmap, repeat_enable;
uniform vec3 deep : source_color = vec3(0.004, 0.055, 0.095);
uniform vec3 shallow : source_color = vec3(0.03, 0.34, 0.36);
varying vec3 wp;
void vertex() { wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz; }
void fragment() {
	vec2 uv = (wp.xz + 1537.0) / 3074.0;
	float h = -22.0;
	if (abs(wp.x) < 1536.0 && abs(wp.z) < 1536.0) h = texture(height_tex, uv).r;
	float d = max(-h, 0.0);
	float t = wind_t;
	vec2 a = texture(nrm, wp.xz * 0.045 + vec2(t * 0.018, t * 0.011)).xy + texture(nrm, wp.xz * 0.013 - vec2(t * 0.007, t * 0.012)).xy - 1.0;
	vec2 b = texture(nrm, wp.xz * 0.19 + vec2(-t * 0.03, t * 0.026)).xy - 0.5;
	float dist = length(CAMERA_POSITION_WORLD - wp);
	vec2 n = (a * 0.9 + b * 0.55 * smoothstep(160.0, 20.0, dist)) * mix(0.42, 0.16, smoothstep(60.0, 900.0, dist));
	NORMAL = normalize((VIEW_MATRIX * vec4(normalize(vec3(n.x, 1.0, n.y)), 0.0)).xyz);
	vec3 c = mix(shallow, deep, 1.0 - exp(-d * 0.22));
	float no = texture(noise_tex, wp.xz * 0.05 + vec2(t * 0.01)).g;
	float wave = sin(d * 3.2 + t * 1.15 + no * 5.0) * 0.5 + 0.5;
	float foam = smoothstep(1.5, 0.05, d) * smoothstep(0.35, 0.95, wave * 0.6 + no * 0.75) + smoothstep(0.28, 0.0, d) * 0.6;
	ALBEDO = mix(c, vec3(0.88, 0.93, 0.93), clamp(foam, 0.0, 1.0));
	ROUGHNESS = mix(0.06, 0.8, foam); SPECULAR = 0.62; METALLIC = 0.0;
	ALPHA = clamp(smoothstep(0.0, 0.55, d) * 0.5 + 0.42 + foam, 0.0, 1.0) * smoothstep(-0.12, 0.03, d);
}
