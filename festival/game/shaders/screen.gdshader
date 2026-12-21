shader_type spatial;
render_mode unshaded;
global uniform float night;
void fragment() {
	vec2 p = UV; float t = TIME;
	vec2 g = fract(p * vec2(96.0, 48.0)) - 0.5;
	float w = sin(p.x * 9.0 + t * 1.7) * 0.18 + sin(p.x * 23.0 - t * 2.9) * 0.06;
	float bar = step(p.y, 0.18 + 0.5 * abs(sin(floor(p.x * 24.0) * 1.7 + t * 3.1)) * (0.6 + 0.4 * sin(t * 7.0)));
	vec3 a = mix(vec3(0.95, 0.10, 0.45), vec3(1.0, 0.62, 0.08), p.x + 0.3 * sin(t * 0.5));
	vec3 b = mix(vec3(0.10, 0.05, 0.35), vec3(0.02, 0.55, 0.62), p.y + 0.2 * sin(t * 0.7));
	float sun = smoothstep(0.23, 0.225, length((p - vec2(0.5, 0.56)) * vec2(1.7, 1.0)) ) * step(0.35, fract(p.y * 14.0 - t * 0.4) + step(0.56, p.y));
	vec3 c = mix(b, a, bar * 0.85) ; c = mix(c, vec3(1.0, 0.80, 0.25), sun); c += vec3(0.3, 0.8, 1.0) * smoothstep(0.02, 0.0, abs(p.y - 0.5 - w));
	c *= smoothstep(0.52, 0.30, max(abs(g.x), abs(g.y))) * 0.6 + 0.5;
	ALBEDO = c * mix(0.9, 1.7, night);
}
