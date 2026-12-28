package net.qrxclient.qrx.client.gui.widget;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.narration.NarrationPart;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.qrxclient.qrx.client.cosmetics.AnimatedCapeAsset;
import net.qrxclient.qrx.client.store.StoreAssets;
import net.qrxclient.qrx.client.store.StoreItem;
import net.qrxclient.qrx.client.store.StoreOwnership;
import net.qrxclient.qrx.client.theme.Theme;
import net.qrxclient.qrx.client.theme.ThemeManager;

/**
 * One item in {@link net.qrxclient.qrx.client.gui.store.StoreScreen}'s
 * grid: the cape's live animated back-panel preview (same 10x16-at-(1,1)
 * template region {@link QrxCapeTile} crops, just computed proportionally
 * since the store's bundled art is higher-resolution than the 64x32
 * template), name, price in QRX_ Coins, and an "Owned" tag once bought.
 * Clicking anywhere opens the item's detail/purchase screen - there's no
 * equip/delete split here like the cape library has, buying happens on the
 * detail screen instead.
 */
public final class QrxStoreItemTile extends ClickableWidget {

	private static final int BOTTOM_STRIP_HEIGHT = StoreCard.INFO_H;

	private final StoreItem item;
	private float hover;
	private float phase = (float) (Math.random() * Math.PI * 2);
	private long lastNanos;
	private final Runnable onOpen;

	public QrxStoreItemTile(int x, int y, int width, int iconHeight, StoreItem item, Runnable onOpen) {
		super(x, y, width, iconHeight + BOTTOM_STRIP_HEIGHT, Text.literal(item.name()));
		this.item = item;
		this.onOpen = onOpen;
	}

	private int iconAreaHeight() {
		return getHeight() - BOTTOM_STRIP_HEIGHT;
	}

	@Override
	public void onClick(net.minecraft.client.gui.Click click, boolean doubled) {
		onOpen.run();
	}

	@Override
	protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
		long now = System.nanoTime();
		float dt = QrxStyle.frameDelta(lastNanos, now);
		hover = QrxAnim.step(hover, isHovered() ? 1f : 0f, dt);
		phase = QrxCapeRender.advancePhase(phase, hover, dt);
		lastNanos = now;
		int iconHeight = iconAreaHeight();
		boolean owned = StoreOwnership.owns(item.id());
		int x = getX();
		int y = getY();
		int w = getWidth();

		int accent = 0xFF8B7CF6;
		int h = getHeight();
		int lift = StoreCard.frame(context, x, y, w, h, hover, accent);
		// A still thumbnail (first frame, loaded off-thread and cached); the animation only for the one under the mouse.
		AnimatedCapeAsset preview = isHovered() ? StoreAssets.preview(item) : null;
		float yaw = QrxCapeRender.idleYaw(phase, hover);
		if (preview != null) {
			QrxCapeRender.draw(context, preview.identifier(), preview.width(), preview.height(), x + w / 2f, y - lift + iconHeight - 6,
					iconHeight - 16, yaw);
		} else {
			var thumb = StoreAssets.thumbnail(item);
			if (thumb != null) {
				QrxCapeRender.draw(context, thumb.id(), thumb.width(), thumb.height(), x + w / 2f, y - lift + iconHeight - 6, iconHeight - 16, yaw);
			} else {
				// Loading: a soft pulse where the cloak will be.
				float pulse = 0.5f + 0.5f * (float) Math.sin(now / 2.5e8);
				int pw = Math.max(8, w / 4);
				int ph = Math.max(10, iconHeight - 36);
				QrxDraw.fillRounded(context, x + (w - pw) / 2, y - lift + (iconHeight - ph) / 2, pw, ph, 4,
						QrxUi.withAlpha(0xFFFFFFFF, Math.round(0x0A + 0x10 * pulse)));
			}
		}
		TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
		StoreCard.info(context, textRenderer, x, y, w, h, lift, "Cloak", accent, item.name(), owned ? "Owned" : null, item.priceCoins());
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		builder.put(NarrationPart.TITLE, getMessage());
	}
}
