shader_type sky;
global uniform float cloud_t;
uniform vec3 top : source_color = vec3(0.10, 0.28, 0.62);
uniform vec3 hor : source_color = vec3(0.62, 0.74, 0.88);
uniform vec3 gnd : source_color = vec3(0.20, 0.17, 0.13);
uniform vec3 sun_c : source_color = vec3(1.0, 0.9, 0.75);
uniform vec3 sun_dir = vec3(0.3, 0.6, 0.2);
uniform vec3 cloud_c : source_color = vec3(1.0);
uniform vec3 cloud_s : source_color = vec3(0.55, 0.60, 0.70);
uniform float cover = 0.45;
uniform float stars = 0.0;
uniform float energy = 1.0;
uniform sampler2D noise_tex : filter_linear_mipmap, repeat_enable;
float cl(vec2 p) { return texture(noise_tex, p).r * 0.55 + texture(noise_tex, p * 2.7 + 0.3).r * 0.28 + texture(noise_tex, p * 7.1).g * 0.17; }
void sky() {
	vec3 d = EYEDIR; float y = d.y;
	float s = max(dot(d, sun_dir), 0.0);
	vec3 c = mix(hor, top, pow(clamp(y, 0.0, 1.0), 0.52));
	c = mix(c, sun_c * 1.1, pow(s, 6.0) * 0.38 * (1.0 - clamp(y * 1.4, 0.0, 0.85)));
	if (y > 0.0) {
		if (stars > 0.01 && !AT_CUBEMAP_PASS) {
			vec3 q = floor(d * 190.0); float h = fract(sin(dot(q, vec3(12.9898, 78.233, 37.719))) * 43758.5453);
			float r = length(fract(d * 190.0) - 0.5);
			c += vec3(0.9, 0.95, 1.0) * step(0.9935, h) * (0.35 + 0.65 * fract(h * 7919.0)) * smoothstep(0.42, 0.0, r) * stars * 1.6;
		}
		if (stars > 0.01) { float band = dot(d, normalize(vec3(0.55, 0.42, -0.72))); float mw = exp(-band * band * 16.0) * (0.35 + 1.1 * texture(noise_tex, d.xz * 0.6 + d.y * 0.4).r) * smoothstep(0.05, 0.5, y); c += vec3(0.055, 0.06, 0.11) * mw * stars; c += vec3(0.10, 0.055, 0.045) * exp(-y * 9.0) * stars; }
		vec2 p = d.xz / (y + 0.13);
		float n = cl(p * 0.055 + vec2(cloud_t, cloud_t * 0.4));
		float m = smoothstep(1.0 - cover, 1.28 - cover, n + 0.12) * smoothstep(0.0, 0.16, y);
		float n2 = cl((p + sun_dir.xz * 0.35) * 0.055 + vec2(cloud_t, cloud_t * 0.4));
		float lit = clamp(0.62 + (n - n2) * 3.2, 0.0, 1.0);
		vec3 cc = mix(cloud_s, cloud_c, lit) + sun_c * pow(s, 24.0) * 0.5 * (1.0 - m * 0.6);
		c = mix(c, cc, m * 0.93);
		c += sun_c * (smoothstep(0.99965, 0.99985, s) * 14.0 * (1.0 - m) + pow(s, 420.0) * 1.6 * (1.0 - m * 0.8));
	} else {
		c = mix(hor * 0.75, gnd, smoothstep(0.0, -0.22, y));
	}
	if (AT_CUBEMAP_PASS) {       // dark ridge line gives car paint something to reflect
		float az = atan(d.z, d.x); float r = 0.045 + 0.035 * sin(az * 3.0) + 0.02 * sin(az * 11.0 + 1.0);
		c = mix(c, gnd * 0.7, smoothstep(r + 0.012, r - 0.012, y) * 0.85);
	}
	COLOR = c * energy;
}
