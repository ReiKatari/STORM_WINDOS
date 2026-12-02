#version 450

#pragma parameter LCD_GRID_STRENGTH "LCD Grid Strength" 0.30 0.0 0.80 0.05
#pragma parameter LCD_GAMMA "LCD Gamma" 2.20 1.40 2.80 0.05

layout(std140, set = 0, binding = 0) uniform UBO {
    mat4 MVP;
} global;

layout(push_constant) uniform Push {
    vec4 SourceSize;
    vec4 OriginalSize;
    vec4 OutputSize;
    uint FrameCount;
    float LCD_GRID_STRENGTH;
    float LCD_GAMMA;
} params;

#pragma stage vertex
layout(location = 0) in vec4 Position;
layout(location = 1) in vec2 TexCoord;
layout(location = 0) out vec2 vTexCoord;
void main() {
    gl_Position = global.MVP * Position;
    vTexCoord = TexCoord;
}

#pragma stage fragment
layout(location = 0) in vec2 vTexCoord;
layout(location = 0) out vec4 FragColor;
layout(set = 0, binding = 2) uniform sampler2D Source;

void main() {
    vec2 f = fract(vTexCoord * params.SourceSize.xy);
    vec3 col = pow(clamp(texture(Source, vTexCoord).rgb, 0.0, 1.0), vec3(params.LCD_GAMMA / 2.2));
    float borderX = smoothstep(0.0, 0.14, f.x) * (1.0 - smoothstep(0.86, 1.0, f.x));
    float borderY = smoothstep(0.0, 0.14, f.y) * (1.0 - smoothstep(0.86, 1.0, f.y));
    float grid = mix(1.0, borderX * borderY, params.LCD_GRID_STRENGTH);
    FragColor = vec4(col * grid * 1.08, 1.0);
}
