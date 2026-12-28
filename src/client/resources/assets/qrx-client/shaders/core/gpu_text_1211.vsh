#version 330

// QRX_ Turbo GPU text on 1.21.11 (GpuTextMeshes): vanilla's rendertype_text* vertex shaders, except that the text is
// stored once in its own space instead of being re-posed and re-written on the CPU every frame:
//   ModelViewMat = view          (vanilla's)
//   TextureMat   = pose          (to camera-relative world space first, as vanilla's CPU-posed vertices: same rounding)
// QRX_BACKGROUND: the background quads (no texture); QRX_SEE_THROUGH: no fog, no lightmap. Vanilla's fragment shaders.

#ifndef QRX_SEE_THROUGH
#moj_import <minecraft:fog.glsl>
#endif
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
#ifndef QRX_BACKGROUND
in vec2 UV0;
#endif
#ifndef QRX_SEE_THROUGH
in ivec2 UV2;

uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
#endif

out vec4 vertexColor;
#ifndef QRX_BACKGROUND
out vec2 texCoord0;
#endif

void main() {
    vec3 world = (TextureMat * vec4(Position, 1.0)).xyz;
    gl_Position = ProjMat * ModelViewMat * vec4(world, 1.0);

#ifndef QRX_SEE_THROUGH
    sphericalVertexDistance = fog_spherical_distance(world);
    cylindricalVertexDistance = fog_cylindrical_distance(world);
    vertexColor = Color * texelFetch(Sampler2, UV2 / 16, 0);
#else
    vertexColor = Color;
#endif
#ifndef QRX_BACKGROUND
    texCoord0 = UV0;
#endif
}
