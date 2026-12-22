#version 330

// Icon: abgerundete Rechtecke, Schatten, Glow und Rahmen per Signed Distance Field.
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec4 Color;
in vec2 UV0;       // Position relativ zur Rechteckmitte
in ivec2 UV1;      // halbe Breite/Hoehe * 4
in ivec2 UV2;      // Radius * 4, Weichheit * 4
in float LineWidth; // Rahmenbreite (0 = gefuellt)

out vec4 vertexColor;
out vec2 localPos;
flat out vec2 halfSize;
flat out float radius;
flat out float softness;
flat out float border;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    localPos = UV0;
    halfSize = vec2(UV1) / 4.0;
    radius = float(UV2.x) / 4.0;
    softness = float(UV2.y) / 4.0;
    border = LineWidth;
}
