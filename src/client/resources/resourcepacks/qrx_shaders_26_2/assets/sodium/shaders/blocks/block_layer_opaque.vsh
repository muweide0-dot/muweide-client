#version 330 core

#moj_import <sodium:globals.glsl>
#moj_import <sodium:fog.glsl>
#moj_import <sodium:chunk_vertex.glsl>
#define QRX_VERTEX
#moj_import <minecraft:qrx_lib.glsl>

out vec4 v_Color;
out vec2 v_TexCoord;

// always written: the fragment shader reads both (Sodium 0.9.4 no longer defines USE_FOG)
out vec2 v_FragDistance;
out float fadeFactor;

out vec3 v_QrxPos;
out vec2 v_QrxLight;
out float v_QrxWater;
out vec4 v_QrxTint;
out float v_QrxLava;
out float v_QrxEmissive;
out vec2 v_QrxFlow;
// QRX_'s light of an axis-aligned face, worked out per vertex (rgb light, a: sunlight share); a < 0: the fragment
// shader lights it (plants and other quads that aren't axis-aligned, or meshes without face codes)
out vec4 v_QrxShade;

uniform isamplerBuffer u_SectionTimeInfo;

#ifdef VULKAN
layout(push_constant) uniform PC {
    vec3 u_RegionOffset;
    int u_CurrentTime;
    uint u_RegionID;
};
#else
uniform vec3 u_RegionOffset;
uniform int u_CurrentTime;
uniform uint u_RegionID;
#endif

uniform sampler2D u_LightTex; // The light map texture sampler

uvec3 _get_relative_chunk_coord(uint pos) {
    // Packing scheme is defined by LocalSectionIndex
    return uvec3(pos) >> uvec3(5u, 0u, 2u) & uvec3(7u, 3u, 7u);
}

vec3 _get_draw_translation(uint pos) {
    return _get_relative_chunk_coord(pos) * vec3(16.0);
}

void main() {
    _vert_init();

    // Transform the chunk-local vertex position into world model space
    vec3 translation = u_RegionOffset + _get_draw_translation(_draw_id);
    vec3 position = _vert_position + translation;
#ifndef USE_FOG
    position -= u_CameraOffset; // Sodium 0.9.4+, the first without USE_FOG, draws relative to a camera offset
#endif

    // Sway code in the colour's alpha (255 = rigid): decode, then back to opaque.
    int qrxRaw = int(255.0 - floor(_vert_color.a * 255.0 + 0.5));
    int qrxCode = qrxRaw & 31;
    int qrxFace = qrxRaw >> 5;
    if (qrxFace > 0) {
        _vert_color.a = 1.0;
    }
    v_QrxLava = qrxCode == 6 ? 1.0 : 0.0;
    // material: 1 light source, 2 powered redstone, 3 glass, 4 leaves, 5 plants (light shines through those two)
    v_QrxEmissive = qrxCode >= 7 && qrxCode <= 9 ? float(qrxCode - 6) : qrxCode == 2 ? 4.0 : qrxCode == 3 || qrxCode == 4 ? 5.0 : 0.0;
    // 16..31: flowing water, direction (qrxCode - 16) / 16 of a turn
    bool qrxFlowing = qrxCode >= 16 && qrxCode <= 31;
    float flowAngle = float(qrxCode - 16) / 16.0 * 6.2831853;
    v_QrxFlow = qrxFlowing ? vec2(cos(flowAngle), sin(flowAngle)) : vec2(0.0);
    if ((qrxCode >= 5 && qrxCode <= 9) || qrxFlowing) {
        _vert_color.a = 1.0;
    }
    if (qrxCode >= 2 && qrxCode <= 4) {
        _vert_color.a = 1.0;
        if (qrx_on()) {
            position += qrx_sway(position, qrxCode);
        }
    }

    v_QrxWater = 0.0;
    if (qrx_on() && qrx_flag(QRX_WATER) && (qrxCode == 5 || qrxFlowing || qrx_water_tint(_vert_color.rgb))) {
        v_QrxWater = 1.0;
        if (!qrxFlowing) {
            position.y += qrx_water_offset(position, _vert_position.y); // still water only: flowing surfaces tore apart
        }
    }

    v_FragDistance = getFragDistance(position);

    int chunkId = int(_draw_id);
    int chunkFade = texelFetch(u_SectionTimeInfo, int((u_RegionID * 256u) + uint(chunkId))).r;
    int fadeTime = u_CurrentTime - chunkFade;
    float elapsed = float(fadeTime);
    float fade = clamp(float(u_CurrentTime - chunkFade) * u_FadePeriodInv, 0.0, 1.0);
    fadeFactor = (chunkFade < 0) ? 1.0 : fade;

    // Transform the vertex position into model-view-projection space
    gl_Position = u_ProjectionMatrix * u_ModelViewMatrix * vec4(position, 1.0);

    // Add the light color to the vertex color, and pass the texture coordinates to the fragment shader
    v_Color = _vert_color * texture(u_LightTex, _vert_tex_light_coord);
    v_TexCoord = (_vert_tex_diffuse_coord_bias * u_TexCoordShrink) + _vert_tex_diffuse_coord; // FMA for precision
    v_QrxPos = position;
    v_QrxLight = clamp(_vert_tex_light_coord * (256.0 / 240.0), 0.0, 1.0);
    v_QrxTint = _vert_color;
    v_QrxShade = vec4(0.0, 0.0, 0.0, -1.0);
    if (qrxFace > 0 && qrx_on() && !qrx_ab_flat()) {
        // The light only depends on the face, the light levels and the sun: per vertex instead of per pixel (cheaper,
        // and the light levels interpolate across the face just the same).
        vec3 n = qrx_face_dir(qrxFace);
        float ndl = dot(n, qrx_light_dir());
        if (v_QrxEmissive > 3.5) {
            ndl = qrx_foliage_ndl(ndl, position, v_QrxEmissive > 4.5 ? 0.75 : 1.0);
        }
        v_QrxShade = qrx_shade(vec3(1.0), v_QrxLight, ndl);
        v_QrxTint.rgb = qrx_unshade(_vert_color.rgb, n);
    }
}
