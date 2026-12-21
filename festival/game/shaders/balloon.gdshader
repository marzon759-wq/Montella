shader_type spatial;
global uniform float night;
varying float inst;
const vec3 C[6] = {vec3(.85,.05,.25),vec3(.95,.40,.02),vec3(.96,.70,.05),vec3(.02,.45,.52),vec3(.32,.08,.50),vec3(.90,.88,.82)};
void vertex() { inst = INSTANCE_CUSTOM.x; }
void fragment() {
	int i = int(floor(inst * 5.999)); float g = floor(UV.x + 0.001); float z = UV.y;
	float zig = step(fract(z * 4.0 + abs(fract(UV.x * 0.5) - 0.5) * 0.9), 0.5);
	int k = int(mod(g + floor(z * 4.0) * step(0.5, fract(inst * 3.0)), 3.0));
	ALBEDO = C[(i + k * 2) % 6] * mix(1.0, 0.82, zig * step(0.3, z) * step(z, 0.8)); ROUGHNESS = 0.55;
	EMISSION = ALBEDO * night * 0.55 * smoothstep(0.9, 0.0, z);
}
