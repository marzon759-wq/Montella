global uniform vec4 sky_top : source_color;
global uniform vec4 sky_hor : source_color;
global uniform vec4 sky_gnd : source_color;
// analytic sky seen in the lacquer: crisp horizon line, streaky clouds, dark ground
vec3 env_ref(vec3 r, sampler2D nt) {
	float y = r.y;
	vec3 s = mix(sky_hor.rgb * 1.12, sky_top.rgb, pow(clamp(y, 0.0, 1.0), 0.55));
	vec2 q = r.xz / (abs(y) + 0.22);
	float c = smoothstep(0.46, 0.74, texture(nt, q * 0.13).r * 0.65 + texture(nt, q * 0.31).g * 0.35);
	s = mix(s, sky_hor.rgb * 1.35, c * 0.55 * smoothstep(0.02, 0.3, y));
	vec3 g = sky_gnd.rgb * mix(1.0, 0.45, clamp(-y * 2.0, 0.0, 1.0));
	return mix(g, s, smoothstep(-0.035, 0.05, y + 0.02 * (texture(nt, vec2(atan(r.x, r.z) * 0.8, 0.3)).r - 0.5) * 6.0));
}
