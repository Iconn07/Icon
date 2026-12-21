#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

in vec4 vertexColor;
in vec2 localPos;
flat in vec2 halfSize;
flat in float radius;
flat in float softness;
flat in float border;

out vec4 fragColor;

float roundBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void main() {
    float r = min(radius, min(halfSize.x, halfSize.y));
    float d = roundBox(localPos, halfSize, r);
    float alpha;
    if (softness > 0.0) {
        // Weicher Rand fuer Schatten und Glow (gaussaehnlich)
        float t = clamp(d / softness, -1.0, 1.0);
        alpha = 1.0 - smoothstep(-1.0, 1.0, t);
    } else {
        // Kantenglaettung ueber die Pixelgroesse: scharf auf jeder Skalierung
        float aa = max(fwidth(d), 0.0001);
        alpha = clamp(0.5 - d / aa, 0.0, 1.0);
        if (border > 0.0) alpha *= clamp(0.5 + (d + border) / aa, 0.0, 1.0);
    }
    vec4 color = vertexColor;
    color.a *= alpha;
    if (color.a <= 0.001) {
        discard;
    }
    fragColor = color * ColorModulator;
}
