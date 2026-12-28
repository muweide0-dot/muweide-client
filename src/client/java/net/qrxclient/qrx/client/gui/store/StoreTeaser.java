package net.qrxclient.qrx.client.gui.store;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.narration.NarrationPart;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.qrxclient.qrx.client.gui.title.MenuKit;
import net.qrxclient.qrx.client.gui.widget.QrxAnim;
import net.qrxclient.qrx.client.gui.widget.QrxCapeRender;
import net.qrxclient.qrx.client.gui.widget.QrxDraw;
import net.qrxclient.qrx.client.store.StoreAssets;
import net.qrxclient.qrx.client.store.StoreCatalog;
import net.qrxclient.qrx.client.store.StoreCategory;
import net.qrxclient.qrx.client.store.StoreItem;

/** The Locker's way into the Store while you own no cloaks: three Store cloaks fanned out, a line and the button. */
public final class StoreTeaser extends ClickableWidget {

	private final Runnable open;
	private float hover;

	public StoreTeaser(int x, int y, int width, int height, Runnable open) {
		super(x, y, width, height, Text.literal("Open the Store"));
		this.open = open;
	}

	@Override
	public void onClick(net.minecraft.client.gui.Click click, boolean doubled) {
		open.run();
	}

	@Override
	protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
		int x = getX();
		int y = getY();
		int w = getWidth();
		int h = getHeight();
		hover += ((isHovered() ? 1f : 0f) - hover) * 0.2f;
		QrxDraw.fillRounded(context, x, y, w, h, 10, QrxAnim.lerpArgb(0x0FFFFFFF, 0x1AFFFFFF, hover));

		int art = h - 62;
		java.util.List<StoreItem> cloaks = StoreCatalog.byCategory(StoreCategory.CAPES);
		int count = Math.min(3, cloaks.size());
		float step = Math.min(art * 0.55f, w / 4f);
		context.enableScissor(x, y, x + w, y + h);
		// the outer two first, so the middle one stands in front
		int[] order = count == 3 ? new int[] {0, 2, 1} : count == 2 ? new int[] {0, 1} : new int[] {0};
		for (int k = 0; k < count; k++) {
			int i = order[k];
			var thumb = StoreAssets.thumbnail(cloaks.get(i));
			if (thumb == null) {
				continue;
			}
			float side = i - (count - 1) / 2f;
			boolean middle = side == 0f;
			float height = art * (middle ? 0.92f : 0.74f);
			QrxCapeRender.draw(context, thumb.id(), thumb.width(), thumb.height(), x + w / 2f + side * step * (1f + 0.12f * hover),
					y + 10 + art - (middle ? 2f * hover : art * 0.06f), height, QrxCapeRender.idleYaw(i * 1.7f, hover));
		}
		context.disableScissor();

		TextRenderer font = MinecraftClient.getInstance().textRenderer;
		Text title = MenuKit.fit(font, MenuKit.uiBold("Get your first cloak"), w - 16);
		MenuKit.text(context, font, title, x + (w - MenuKit.width(font, title)) / 2, y + h - 46, MenuKit.TEXT);
		Text button = MenuKit.uiBold("Open Store");
		int bw = MenuKit.width(font, button) + 28;
		int bx = x + (w - bw) / 2;
		int by = y + h - 30;
		QrxDraw.fillRounded(context, bx, by, bw, 20, 7, QrxAnim.lerpArgb(MenuKit.accent(), 0xFFFFFFFF, 0.12f * hover));
		MenuKit.text(context, font, button, bx + 14, by + 6, MenuKit.onAccent());
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		builder.put(NarrationPart.TITLE, getMessage());
	}
}
