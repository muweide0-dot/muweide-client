package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import org.spongepowered.asm.mixin.gen.Accessor;
*///?}

/** Field access for {@link TurboBlockModelCacheMixin} (26.1+) and GpuBlockDisplays (26.1+). */
//? if >=26.1 {
/*@Mixin(net.minecraft.client.renderer.block.BlockModelRenderState.class)
public interface TurboBlockModelStateAccessor {

	@Accessor("modelParts")
	java.util.List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> qrx$modelParts();

	@Accessor("modelParts")
	void qrx$setModelParts(java.util.List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> parts);

	@Accessor("transformation")
	org.joml.Matrix4fc qrx$transformation();

	@Accessor("transformation")
	void qrx$setTransformation(org.joml.Matrix4fc transformation);

	@Accessor("renderType")
	net.minecraft.client.renderer.rendertype.RenderType qrx$renderType();

	@Accessor("renderType")
	void qrx$setRenderType(net.minecraft.client.renderer.rendertype.RenderType renderType);

	@Accessor("specialRenderer")
	net.minecraft.client.renderer.special.SpecialModelRenderer<?> qrx$specialRenderer();

	@Accessor("specialRenderer")
	void qrx$setSpecialRenderer(net.minecraft.client.renderer.special.SpecialModelRenderer<?> renderer);

	@Accessor("specialRendererTransformation")
	org.joml.Matrix4fc qrx$specialTransformation();

	@Accessor("specialRendererTransformation")
	void qrx$setSpecialTransformation(org.joml.Matrix4fc transformation);
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public interface TurboBlockModelStateAccessor {
	// 26.2+ only.
}
//?}
