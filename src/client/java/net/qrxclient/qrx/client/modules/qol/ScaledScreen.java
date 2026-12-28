package net.qrxclient.qrx.client.modules.qol;

/** On every Screen: the size factor it was laid out with (1 = normal). */
public interface ScaledScreen {

	float qrx$inventoryScale();

	/** On the mouse and the draw context once their half of Inventory Size is in; without both, nothing is scaled. */
	interface Hooked {
	}
}
