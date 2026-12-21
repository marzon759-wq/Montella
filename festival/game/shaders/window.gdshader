shader_type spatial;
global uniform float night;
varying vec3 wp; varying float inst;
void vertex() { wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz; inst = INSTANCE_CUSTOM.x; }
void fragment() {
	vec3 q = floor(wp / vec3(2.6, 3.4, 2.6)); float h = fract(sin(dot(q, vec3(12.98, 78.23, 37.7))) * 43758.5);
	float cur = smoothstep(0.35, 0.36, abs(fract(UV.x * 1.0 + h) - 0.5)) ;
	ALBEDO = mix(vec3(0.02, 0.028, 0.035), vec3(0.30, 0.27, 0.22), cur * 0.35); ROUGHNESS = 0.07; SPECULAR = 0.7; METALLIC = 0.0;
	EMISSION = vec3(1.0, 0.62, 0.28) * step(0.42, h) * night * (0.5 + 0.9 * fract(h * 7.0)) * (0.75 + 0.25 * cur);
}
