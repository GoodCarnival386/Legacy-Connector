#version 150

// Legacy Connector: an edge-detection pass for 1.12 post chains that name the vanilla "sobel" program,
// which the modern game no longer ships. Standard 3x3 Sobel operator on each colour channel.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

vec3 px(float dx, float dy) {
    return texture(DiffuseSampler, texCoord + vec2(dx, dy) * oneTexel).rgb;
}

void main() {
    vec3 tl = px(-1.0, -1.0), tc = px(0.0, -1.0), tr = px(1.0, -1.0);
    vec3 ml = px(-1.0,  0.0),                     mr = px(1.0,  0.0);
    vec3 bl = px(-1.0,  1.0), bc = px(0.0,  1.0), br = px(1.0,  1.0);
    vec3 gx = (tr + 2.0 * mr + br) - (tl + 2.0 * ml + bl);
    vec3 gy = (bl + 2.0 * bc + br) - (tl + 2.0 * tc + tr);
    vec3 edge = clamp(sqrt(gx * gx + gy * gy), 0.0, 1.0);
    fragColor = vec4(edge, 1.0);
}
