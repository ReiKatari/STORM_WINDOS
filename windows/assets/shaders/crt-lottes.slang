#version 450

#pragma parameter CRT_LOTTES_MASK_DARK "CRT Lottes Mask Dark" 0.50 0.0 1.0 0.05
#pragma parameter CRT_LOTTES_MASK_LIGHT "CRT Lottes Mask Light" 1.50 1.0 2.0 0.05
#pragma parameter CRT_LOTTES_HARD_SCAN "CRT Lottes Hard Scanlines" -8.0 -16.0 -2.0 1.0
#pragma parameter CRT_LOTTES_BLOOM "CRT Lottes Glow Bloom" 0.25 0.0 0.8 0.05

layout(std140, set = 0, binding = 0) uniform UBO {
    mat4 MVP;
} global;

layout(push_constant) uniform Push {
    vec4 SourceSize;
    vec4 OriginalSize;
    vec4 OutputSize;
    uint FrameCount;
    float CRT_LOTTES_MASK_DARK;
    float CRT_LOTTES_MASK_LIGHT;
    float CRT_LOTTES_HARD_SCAN;
    float CRT_LOTTES_BLOOM;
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

vec3 Fetch(vec2 pos, vec2 off) {
    vec2 p = (floor(pos * params.SourceSize.xy + off) + 0.5) * params.SourceSize.zw;
    return pow(clamp(texture(Source, p).rgb, 0.0, 1.0), vec3(2.2));
}

void main() {
    vec2 pos = vTexCoord;
    vec2 dist = fract(pos * params.SourceSize.xy) - 0.5;
    vec3 c0 = Fetch(pos, vec2(0.0, 0.0));
    vec3 cL = Fetch(pos, vec2(-1.0, 0.0));
    vec3 cR = Fetch(pos, vec2(1.0, 0.0));
    vec3 cU = Fetch(pos, vec2(0.0, -1.0));
    vec3 cD = Fetch(pos, vec2(0.0, 1.0));
    vec3 horiz = mix(c0, (cL + c0 + cR) * 0.3333, 0.22);
    float scanW = exp2(params.CRT_LOTTES_HARD_SCAN * dist.y * dist.y);
    float scanNb = exp2(params.CRT_LOTTES_HARD_SCAN * (dist.y - sign(dist.y)) * (dist.y - sign(dist.y)));
    vec3 color = horiz * scanW + (dist.y < 0.0 ? cU : cD) * scanNb * 0.45;
    vec2 gxy = vTexCoord * params.OutputSize.xy;
    vec3 mask = vec3(params.CRT_LOTTES_MASK_DARK);
    int mx = int(mod(gxy.x, 3.0));
    if (mx == 0) mask.r = params.CRT_LOTTES_MASK_LIGHT;
    else if (mx == 1) mask.g = params.CRT_LOTTES_MASK_LIGHT;
    else mask.b = params.CRT_LOTTES_MASK_LIGHT;
    color = color * mask + c0 * params.CRT_LOTTES_BLOOM * 0.18;
    FragColor = vec4(pow(clamp(color, 0.0, 1.0), vec3(1.0 / 2.2)), 1.0);
}
