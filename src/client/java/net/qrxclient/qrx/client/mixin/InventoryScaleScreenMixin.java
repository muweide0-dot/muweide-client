package net.qrxclient.qrx.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.qrxclient.qrx.client.modules.qol.InventoryScale;
import net.qrxclient.qrx.client.modules.qol.ScaledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Inventory Size: a scaled container screen is laid out for {@code window / scale} and drawn scaled up again. */
@Mixin(Screen.class)
public abstract class InventoryScaleScreenMixin implements ScaledScreen {

	@Unique
	private float qrx$scale = 1f;

	@Override
	public float qrx$inventoryScale() {
		return qrx$scale;
	}

	//? if <1.21.11 {
	/*@WrapMethod(method = "init(Lnet/minecraft/client/MinecraftClient;II)V")
	private void qrx$initSize(net.minecraft.client.MinecraftClient client, int width, int height, Operation<Void> original) {
		qrx$scale = InventoryScale.forLayout(this, qrx$scale, width, height);
		boolean divide = qrx$scale != 1f && InventoryScale.isWindowSize(width, height);
		original.call(client, divide ? InventoryScale.virtual(width, qrx$scale) : width,
				divide ? InventoryScale.virtual(height, qrx$scale) : height);
	}

	@WrapMethod(method = "resize")
	private void qrx$resizeSize(net.minecraft.client.MinecraftClient client, int width, int height, Operation<Void> original) {
		qrx$scale = InventoryScale.forLayout(this, qrx$scale, width, height);
		boolean divide = qrx$scale != 1f && InventoryScale.isWindowSize(width, height);
		original.call(client, divide ? InventoryScale.virtual(width, qrx$scale) : width,
				divide ? InventoryScale.virtual(height, qrx$scale) : height);
	}
	*///?} else {
	@WrapMethod(method = "init(II)V")
	private void qrx$initSize(int width, int height, Operation<Void> original) {
		qrx$scale = InventoryScale.forLayout(this, qrx$scale, width, height);
		boolean divide = qrx$scale != 1f && InventoryScale.isWindowSize(width, height);
		original.call(divide ? InventoryScale.virtual(width, qrx$scale) : width,
				divide ? InventoryScale.virtual(height, qrx$scale) : height);
	}

	@WrapMethod(method = "resize")
	private void qrx$resizeSize(int width, int height, Operation<Void> original) {
		qrx$scale = InventoryScale.forLayout(this, qrx$scale, width, height);
		boolean divide = qrx$scale != 1f && InventoryScale.isWindowSize(width, height);
		original.call(divide ? InventoryScale.virtual(width, qrx$scale) : width,
				divide ? InventoryScale.virtual(height, qrx$scale) : height);
	}
	//?}

	//? if <26.1 {
	@WrapMethod(method = "renderWithTooltip")
	//?} else {
	/*@WrapMethod(method = "extractRenderStateWithTooltipAndSubtitles")
	*///?}
	private void qrx$drawScaled(DrawContext context, int mouseX, int mouseY, float delta, Operation<Void> original) {
		float s = qrx$scale;
		if (s == 1f) {
			original.call(context, mouseX, mouseY, delta);
			return;
		}
		//? if <1.21.5 {
		/*// Older versions work the mouse out themselves, in window units.
		mouseX = (int) (mouseX / s);
		mouseY = (int) (mouseY / s);
		*///?}
		InventoryScale.begin(context, s);
		try {
			original.call(context, mouseX, mouseY, delta);
		} finally {
			InventoryScale.end(context);
		}
	}
}
