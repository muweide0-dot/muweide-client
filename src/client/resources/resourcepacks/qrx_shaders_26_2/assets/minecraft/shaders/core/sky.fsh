#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <minecraft:qrx_lib.glsl>
#moj_import <minecraft:qrx_sky.glsl>

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec3 qrxSkyPos;

out vec4 fragColor;

void main() {
    if (!qrx_on() || !qrx_flag(QRX_SKY)) {
        fragColor = apply_fog(ColorModulator, sphericalVertexDistance, cylindricalVertexDistance, 0.0, FogSkyEnd, FogSkyEnd, FogSkyEnd, FogColor);
        return;
    }
    vec3 color = qrx_sky(normalize(qrxSkyPos), ColorModulator.rgb, FogColor.rgb);
    // Vanilla fades the sky disc into the fog colour towards its rim (where it meets the clear
    // colour below the horizon) - kept, but later, so sunsets and the low sun survive.
    float fogValue = linear_fog_value(sphericalVertexDistance, 0.0, FogSkyEnd);
    color = mix(color, FogColor.rgb, pow(fogValue, 2.5) * FogColor.a);
    // Tiny dither: no banding in the gradients.
    color += (fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5) / 255.0;
    fragColor = vec4(color, ColorModulator.a);
}
