shader_type spatial;
#include "res://shaders/env.gdshaderinc"
uniform sampler2D noise_tex : filter_linear_mipmap, repeat_enable;
uniform vec4 tint : source_color = vec4(0.012, 0.016, 0.02, 0.62);
void fragment() {
	float nv = abs(dot(NORMAL, VIEW)); float F = 0.06 + 0.94 * pow(1.0 - nv, 4.0);
	vec3 rw = (INV_VIEW_MATRIX * vec4(reflect(-VIEW, NORMAL), 0.0)).xyz;
	ALBEDO = tint.rgb; ROUGHNESS = 0.03; SPECULAR = 0.6;
	EMISSION = env_ref(rw, noise_tex) * F * 1.15;
	ALPHA = mix(tint.a, 1.0, F);
}
