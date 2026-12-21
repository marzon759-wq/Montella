shader_type spatial;
global uniform float wet;
uniform float wobble = 0.0;
global uniform float wind_t;
void vertex() { if (wobble > 0.0) { VERTEX.z += sin(wind_t * 2.0 + VERTEX.x * 1.5 + MODEL_MATRIX[3].x) * 0.05 * wobble; } }
void fragment() { ALBEDO = COLOR.rgb; ROUGHNESS = mix(clamp(COLOR.a, 0.25, 1.0), 0.25, wet * 0.6); SPECULAR = 0.45; }
