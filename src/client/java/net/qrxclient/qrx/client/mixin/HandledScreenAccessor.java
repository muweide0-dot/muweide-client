package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Hovered slot and on-screen position/size of an inventory screen (Shulker Preview). */
//? if <26.1 {
@Mixin(net.minecraft.client.gui.screen.ingame.HandledScreen.class)
public interface HandledScreenAccessor {
	@Accessor("focusedSlot")
	net.minecraft.screen.slot.Slot qrx$hoveredSlot();

	@Accessor("x")
	int qrx$left();

	@Accessor("y")
	int qrx$top();

	@Accessor("backgroundWidth")
	int qrx$width();

	@Accessor("backgroundHeight")
	int qrx$height();
}
//?} else if <26.4 {
/*@Mixin(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class)
public interface HandledScreenAccessor {
	@Accessor("hoveredSlot")
	net.minecraft.world.inventory.Slot qrx$hoveredSlot();

	@Accessor("leftPos")
	int qrx$left();

	@Accessor("topPos")
	int qrx$top();

	@Accessor("imageWidth")
	int qrx$width();

	@Accessor("imageHeight")
	int qrx$height();
}
*///?} else {
/*@Mixin(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class)
public interface HandledScreenAccessor {
	// 26.4: slots are widgets now; the hovered one is asked for
	@org.spongepowered.asm.mixin.gen.Invoker("getHoveredSlot")
	net.minecraft.client.gui.components.inventory.SlotWidget qrx$hoveredWidget();

	@Accessor("leftPos")
	int qrx$left();

	@Accessor("topPos")
	int qrx$top();

	@Accessor("imageWidth")
	int qrx$width();

	@Accessor("imageHeight")
	int qrx$height();
}
*///?}
