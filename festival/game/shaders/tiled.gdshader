shader_type spatial;
#include "res://shaders/night.gdshaderinc"
varying vec3 nl;
global uniform float wet;
uniform sampler2D alb : source_color, filter_linear_mipmap_anisotropic, repeat_enable;
uniform sampler2D nrm : filter_linear_mipmap, repeat_enable;
uniform float scale = 0.4;
uniform float bump = 0.8;
uniform vec3 tint : source_color = vec3(1.0);
uniform bool palette = false;            // colonial wall colours picked per instance
uniform float grime = 0.0;
varying float inst; varying float hy; varying float dk;
const vec3 PAL[10] = {vec3(.93,.60,.20),vec3(.80,.27,.17),vec3(.23,.50,.62),vec3(.95,.83,.60),vec3(.88,.45,.46),vec3(.44,.62,.44),vec3(.94,.90,.83),vec3(.56,.33,.52),vec3(.91,.70,.34),vec3(.31,.60,.58)};
void vertex() { inst = INSTANCE_CUSTOM.x; hy = VERTEX.y;  nl = night_light((MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz, VERTEX.y); }
void fragment() {
	vec2 uv = UV * scale;
	vec3 a = texture(alb, uv).rgb; vec3 n = texture(nrm, uv).rgb;
	vec3 t = tint;
	if (palette) { vec3 p = PAL[int(floor(inst * 9.999))]; t = p * p * 1.05; }
	a *= t * COLOR.rgb;
	float g = grime * smoothstep(1.6, 0.0, hy + (a.r - 0.4)) * 0.45; a *= 1.0 - g;
	ALBEDO = a * mix(1.0, 0.72, wet * 0.8);
	NORMAL_MAP = vec3(n.xy, 1.0); NORMAL_MAP_DEPTH = bump;
	ROUGHNESS = mix(clamp(n.z, 0.45, 1.0), 0.42, wet * 0.7); SPECULAR = 0.4;
 EMISSION += ALBEDO * nl; }
