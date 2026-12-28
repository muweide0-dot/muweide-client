#ifndef MINECRAFT_GLOBALS_GLSL
#define MINECRAFT_GLOBALS_GLSL

// Vanilla's Globals block (26.3 member order) plus QRX_ Shaders' data (QrxShadersGlobalsMixin appends it every frame).
layout(std140) uniform Globals {
    ivec3 CameraBlockPos;
    float GlintAlpha;
    vec3 CameraOffset;
    float GameTime;
    vec2 ScreenSize;
    int MenuBlurRadius;
    int UseRgss;
    vec4 QrxSun;    // xyz: direction to the sun (world), w: daylight 0-1
    vec4 QrxCam;    // xyz: camera position (x/z mod 2048), w: seconds
    vec4 QrxSky;    // rgb: vanilla sky colour, a: rain 0-1
    uvec4 QrxPack;  // terrain settings, 8 bits each (see qrx_lib.glsl)
    uvec4 QrxPack2; // sky + post settings
    uvec4 QrxPack3; // colours: zenith, horizon, sunset, post tint (rgb + amount)
    uvec4 QrxPack4; // x: milky way, shooting stars, shader clouds
    mat4 QrxProj;      // world projection (this frame)
    mat4 QrxInvProj;
    mat4 QrxView;      // world -> view rotation
    mat4 QrxInvView;
    mat4 QrxShadowMat; // camera-relative world -> sun shadow map clip space
    vec4 QrxLightInfo;  // x: light count, y: ray-traced shadows, z: ambient occlusion, w: coloured light strength
    vec4 QrxLightInfo2; // x: 1 = depth range 0..1 (Vulkan), y: debug view, z: god rays, w: volumetric fog
    vec4 QrxLightInfo3; // x: sunlight & shade colours, y: shader cloud coverage, z: camera in 1 water / 2 lava / 3 powder snow, w: entity near map drawn
    vec4 QrxShadowInfo; // x: shadow map in use, y: its half-size (blocks), z: its size (texels), w: shadow capsule count
    vec4 QrxLights[64]; // per light: (camera-relative position, radius), (rgb, intensity)
    vec4 QrxEntities[32]; // per entity shadow capsule: (camera-relative feet, radius), (height, 0, 0, 0)
    mat4 QrxShadowNearMat; // camera-relative world -> entity near shadow map clip space
};

#endif
