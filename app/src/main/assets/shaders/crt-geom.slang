#version 450

#pragma parameter CRT_GEOM_CURVATURE "CRT Curvature" 0.14 0.0 0.35 0.02
#pragma parameter CRT_GEOM_SCANLINE "Scanline Weight" 0.32 0.0 0.70 0.02
#pragma parameter CRT_GEOM_VIGNETTE "Corner Vignette" 0.28 0.0 0.80 0.04

layout(std140, set = 0, binding = 0) uniform UBO {
    mat4 MVP;
} global;

layout(push_constant) uniform Push {
    vec4 SourceSize;
    vec4 OriginalSize;
    vec4 OutputSize;
    uint FrameCount;
    float CRT_GEOM_CURVATURE;
    float CRT_GEOM_SCANLINE;
    float CRT_GEOM_VIGNETTE;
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
    vec2 cc = vTexCoord - 0.5;
    float d2 = dot(cc, cc) * params.CRT_GEOM_CURVATURE;
    vec2 uv = vTexCoord + cc * d2;
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) {
        FragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    vec3 col = texture(Source, uv).rgb;
    float scan = 1.0 - params.CRT_GEOM_SCANLINE * (0.5 - 0.5 * cos(uv.y * params.OriginalSize.y * 6.2831853));
    float vig = 1.0 - dot(cc, cc) * params.CRT_GEOM_VIGNETTE * 2.2;
    float mask = (mod(gl_FragCoord.x, 2.0) < 1.0) ? 1.04 : 0.90;
    FragColor = vec4(clamp(col * scan * vig * mask * 1.12, 0.0, 1.0), 1.0);
}
