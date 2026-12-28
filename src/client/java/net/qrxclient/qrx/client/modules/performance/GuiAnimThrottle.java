package net.qrxclient.qrx.client.modules.performance;

/**
 * QRX_ Turbo: animated GUI items (enchant glint, clocks) and the inventory's player preview were re-rendered into their
 * textures on EVERY frame (vanilla: an animated item gets a fresh atlas slot each frame; the preview renders its entity
 * each frame) - ~5% of the render thread with an open inventory or enchanted hotbar at 400+ FPS. Both now refresh at most
 * every {@link #ITEM_NS} / {@link #PIP_NS} and show the previous picture in between (glint scrolls over seconds, the preview
 * follows the mouse - 40-50 Hz is not visible). Kill switches: {@code -Dqrx.itemAnimThrottle=false},
 * {@code -Dqrx.pipEntityThrottle=false}; the interval in ms: {@code -Dqrx.itemAnimMs=25}, {@code -Dqrx.pipEntityMs=20}.
 * 26.1+ (GuiItemAtlas / PictureInPictureRenderer); elsewhere unused.
 */
public final class GuiAnimThrottle {

	public static final boolean ITEM_ON = !"false".equals(System.getProperty("qrx.itemAnimThrottle"));
	public static final boolean PIP_ON = !"false".equals(System.getProperty("qrx.pipEntityThrottle"));
	public static final long ITEM_NS = Long.getLong("qrx.itemAnimMs", 25L) * 1_000_000L;
	public static final long PIP_NS = Long.getLong("qrx.pipEntityMs", 20L) * 1_000_000L;

	private GuiAnimThrottle() {
	}
}
