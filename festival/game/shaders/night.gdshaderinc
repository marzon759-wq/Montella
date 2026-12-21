global uniform float night;
global uniform sampler2D lamp_map : source_color, filter_linear, repeat_disable;
global uniform vec3 car_pos;
global uniform vec3 car_dir;
// baked street light + analytic headlight beams of the player's car; replaces dozens of real lights
vec3 night_light(vec3 wp, float above) {
	if (night < 0.02) return vec3(0.0);
	vec3 l = textureLod(lamp_map, (wp.xz + 1536.0) / 3072.0, 0.0).rgb * 1.75 * exp(-max(above - 2.4, 0.0) * 0.36);
	vec3 d = wp - car_pos; float f = dot(d, car_dir); vec3 s = d - car_dir * f; float w = 1.1 + max(f, 0.0) * 0.20;
	float side = dot(s.xz, vec2(-car_dir.z, car_dir.x)); float two = exp(-pow((side - 0.55) / w, 2.0)) + exp(-pow((side + 0.55) / w, 2.0));
	float beam = smoothstep(2.2, 7.5, f) * two * exp(-f * 0.026) * exp(-pow(max(s.y - 0.6, 0.0) / (0.9 + f * 0.075), 2.0));
	return (l + vec3(1.0, 0.94, 0.82) * beam * 2.8) * night;
}
