shader_type spatial;
render_mode unshaded;
global uniform float night;
uniform vec3 col : source_color = vec3(1.0, 0.72, 0.38);
uniform float day_e = 0.55;
uniform float night_e = 3.2;
void fragment() { ALBEDO = col * mix(day_e, night_e, night); }
