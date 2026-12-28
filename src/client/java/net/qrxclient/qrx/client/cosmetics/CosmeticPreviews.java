package net.qrxclient.qrx.client.cosmetics;

/**
 * Try-on previews (Locker tabs, Store pages) belong to the screen that set them. The screens cleared them only at the
 * end of their close animation, which never runs when the window is swapped instead (a Locker tab that opens another
 * screen, a page switch in the one-window menu, a key that opens something else, a disconnect): the try-on - often
 * "nothing" - then stayed on you in game while the Locker showed the real equip, and a cloak or wings equipped from the
 * launcher never appeared. Back in game with no screen open, a preview a screen set is dropped.
 *
 * <p>Previews set with no screen open (dev tours and benches posing the player in the world) are left alone.
 */
public final class CosmeticPreviews {

	private static volatile boolean fromScreen;
	private static final boolean POSED = System.getProperty("qrx.screenshotTour") != null || System.getProperty("qrx.benchCosmetics") != null
			|| Boolean.getBoolean("qrx.portSmoke");

	/** Try-ons of added cosmetics (shields): dropped with the built-in ones. */
	public static final java.util.List<Runnable> CLEARERS = new java.util.ArrayList<>();

	private CosmeticPreviews() {
	}

	/** A manager's setPreview was called. */
	public static void noteSet() {
		if (!POSED && net.qrxclient.qrx.client.util.ClientCompat.currentScreen() != null) {
			fromScreen = true;
		}
	}

	/** Every client tick. */
	static void tick() {
		if (fromScreen && net.qrxclient.qrx.client.util.ClientCompat.currentScreen() == null) {
			fromScreen = false;
			clearAll();
		}
	}

	public static void clearAll() {
		CapeManager.clearPreviewOverride();
		net.qrxclient.qrx.client.cosmetics.wings.WingsManager.clearPreview();
		net.qrxclient.qrx.client.cosmetics.aura.AuraManager.clearPreview();
		net.qrxclient.qrx.client.cosmetics.wear.WearManager.clearPreview();
		CLEARERS.forEach(Runnable::run);
	}
}
