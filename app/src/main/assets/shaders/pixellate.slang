#version 450

layout(std140, set = 0, binding = 0) uniform UBO {
    mat4 MVP;
} global;

layout(push_constant) uniform Push {
    vec4 SourceSize;
    vec4 OriginalSize;
    vec4 OutputSize;
    uint FrameCount;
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
    vec2 texelSize = params.SourceSize.zw;
    vec2 range = params.SourceSize.xy * params.OutputSize.zw;
    vec2 tc = vTexCoord;
    vec2 p = floor(tc * params.SourceSize.xy) + 0.5;
    vec2 blend = clamp((fract(tc * params.SourceSize.xy) - 0.5) / max(range, vec2(0.001)) + 0.5, 0.0, 1.0);
    vec3 c = texture(Source, (p - 0.5 + blend) * texelSize).rgb;
    FragColor = vec4(c, 1.0);
}
