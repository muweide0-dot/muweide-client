package net.qrxclient.qrx.devbuild.mixin;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.11 && <26.1 {
/** Rewind Studio: whom of the scene an entity's render state belongs to. */
@Mixin(net.minecraft.client.render.entity.state.EntityRenderState.class)
public abstract class StudioStateMixin implements net.qrxclient.qrx.devbuild.rewind.StudioState {

	@org.spongepowered.asm.mixin.Unique
	private Object qrx$studioActor;

	@Override
	public Object qrx$studio() {
		return this.qrx$studioActor;
	}

	@Override
	public void qrx$studio(Object o) {
		this.qrx$studioActor = o;
	}
}
//?} else if <1.21.11 {
/*@Mixin(net.minecraft.client.MinecraftClient.class)
public abstract class StudioStateMixin {
}
*///?} else {
/*@Mixin(net.minecraft.client.renderer.entity.state.EntityRenderState.class)
public abstract class StudioStateMixin implements net.qrxclient.qrx.devbuild.rewind.StudioState {

	@org.spongepowered.asm.mixin.Unique
	private Object qrx$studioActor;

	@Override
	public Object qrx$studio() {
		return this.qrx$studioActor;
	}

	@Override
	public void qrx$studio(Object o) {
		this.qrx$studioActor = o;
	}
}
*///?}
