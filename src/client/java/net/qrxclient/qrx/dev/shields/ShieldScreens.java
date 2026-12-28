package net.qrxclient.qrx.dev.shields;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.narration.NarrationPart;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.qrxclient.qrx.client.cosmetics.CosmeticsCatalog;
import net.qrxclient.qrx.client.gui.CapeEquipScreen;
import net.qrxclient.qrx.client.gui.widget.StoreCard;
import net.qrxclient.qrx.client.gui.widget.EntityPreviewWidget;
import net.qrxclient.qrx.client.gui.widget.QrxAnim;
import net.qrxclient.qrx.client.gui.widget.QrxButton;
import net.qrxclient.qrx.client.gui.widget.QrxDraw;
import net.qrxclient.qrx.client.gui.widget.QrxStyle;
import net.qrxclient.qrx.client.gui.widget.QrxUi;
import net.qrxclient.qrx.client.gui.window.QrxWindow;
import net.qrxclient.qrx.client.network.StoreClient;

import java.util.ArrayList;
import java.util.List;

/** Shields in the menus: the Store's Shields tab (cards + an item page) and the Locker's Shields tab. */
final class ShieldScreens {

	private ShieldScreens() {
	}

	static void register() {
		net.qrxclient.qrx.client.gui.store.StoreScreen.registerPage("Shields", "NEW", (store, w, h) -> {
			List<ClickableWidget> cards = new ArrayList<>();
			var shop = (net.qrxclient.qrx.client.gui.store.StoreScreen) store;
			for (var item : ShieldCosmetics.shown()) {
				var pick = pickOf(item);
				Card card = new Card(w, h, item, () -> shop.pick(pick));
				shop.mark(pick, card);
				cards.add(card);
			}
			return cards;
		});
		ShieldLockerScreen.tabIndex = CapeEquipScreen.registerTab(new CapeEquipScreen.ExtraTab("Shields", "SHIELD", "shield",
				() -> ShieldCosmetics.name(ShieldCosmetics.equippedId()), ShieldLockerScreen::new));
	}

	/** Picked in the Store: you hold it, with its name and Buy under you. */
	private static net.qrxclient.qrx.client.gui.store.StorePick pickOf(CosmeticsCatalog.Item item) {
		String id = ShieldCosmetics.idOf(item);
		return new net.qrxclient.qrx.client.gui.store.StorePick("shield:" + id, item.name(), "Shield, in your off hand", item.id(),
				ShieldCosmetics.price(item), () -> StoreClient.owns(item.id()), () -> id.equals(ShieldCosmetics.equippedId()),
				() -> ShieldCosmetics.equip(id), () -> ShieldCosmetics.equip(null), () -> {
					ShieldTryOn.set(id);
					return true;
				}, parent -> new Detail(parent, item));
	}

	/** A shield in the Store: its turntable, the name and the price - or "Owned" / "Equipped". Click opens its page. */
	static final class Card extends ClickableWidget {

		private final CosmeticsCatalog.Item item;
		private final Runnable onOpen;
		private float hover;

		Card(int width, int height, CosmeticsCatalog.Item item, Runnable onOpen) {
			super(0, 0, width, height, Text.literal(item.name()));
			this.item = item;
			this.onOpen = onOpen;
		}

		@Override
		public void onClick(net.minecraft.client.gui.Click click, boolean doubled) {
			onOpen.run();
		}

		@Override
		protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
			hover = QrxAnim.step(hover, isHovered() ? 1f : 0f, 0.016f * 6);
			int x = getX();
			int y = getY();
			int w = getWidth();
			int h = getHeight();
			int accent = ShieldCosmetics.accent(item);
			int lift = StoreCard.frame(context, x, y, w, h, hover, accent);
			int area = h - StoreCard.INFO_H;
			int size = Math.min(w - 4, area - 4);
			String id = ShieldCosmetics.idOf(item);
			context.enableScissor(x + 1, y - lift + 1, x + w - 1, y - lift + area - 1);
			// it turns while the mouse is on it
			ShieldPreviews.draw(context, id, x + (w - size) / 2, y - lift + (area - size) / 2, size, !isHovered());
			context.disableScissor();
			String state = id.equals(ShieldCosmetics.equippedId()) ? "Equipped" : StoreClient.owns(item.id()) ? "Owned" : null;
			StoreCard.info(context, MinecraftClient.getInstance().textRenderer, x, y, w, h, lift, "Shield", accent, item.name(), state, ShieldCosmetics.price(item));
		}

		@Override
		protected void appendClickableNarrations(NarrationMessageBuilder builder) {
			builder.put(NarrationPart.TITLE, getMessage());
		}
	}

	/** One shield in the Store: its turntable on a dark stage, the price and Buy (QRX_ Coins) - or equip / take off. */
	static final class Detail extends net.qrxclient.qrx.client.gui.window.QrxPopup {

		private static final int PREVIEW_WIDTH = 250;

		private final CosmeticsCatalog.Item item;
		private final String shieldId;
		private String status = "";
		private boolean busy;

		Detail(Screen parent, CosmeticsCatalog.Item item) {
			super(parent, Text.literal(item.name()), 620, 380);
			this.item = item;
			this.shieldId = ShieldCosmetics.idOf(item);
		}

		/** The shield turns on you; only where the game can't draw you without a world does the turntable stand in. */
		private static boolean standing() {
			return MinecraftClient.getInstance().player != null || EntityPreviewWidget.STANDING;
		}

		@Override
		public void removed() {
			ShieldTryOn.set(null);
			super.removed();
		}

		@Override
		protected void layoutPopup() {
			this.clearChildren();
			if (standing()) {
				ShieldTryOn.set(shieldId);
				addDrawableChild(new EntityPreviewWidget(contentX(), contentY(), PREVIEW_WIDTH, contentBottom() - contentY())
						.spin(0f, 25f).noStage().zoom(1.15f));
			}
			int ix = contentX() + PREVIEW_WIDTH + 16;
			int iw = contentX() + contentWidth() - ix;
			boolean owned = StoreClient.owns(item.id());
			boolean on = shieldId.equals(ShieldCosmetics.equippedId());
			QrxButton action = new QrxButton(ix, contentY() + 70, iw, 20, Text.literal(busy ? "..." : on ? "Take it off"
					: owned ? "Equip" : StoreClient.buyLabel(ShieldCosmetics.price(item))), b -> action(owned, on));
			if (!on) {
				action.primary();
			}
			addDrawableChild(action);
		}

		private void action(boolean owned, boolean on) {
			if (busy) {
				return;
			}
			if (on) {
				ShieldCosmetics.equip(null);
				status = "Taken off";
				layoutContent();
				return;
			}
			if (owned) {
				wear();
				return;
			}
			if (!StoreClient.connected()) {
				status = "Connect to QRX_ Network first (in a world with a Microsoft account)";
				return;
			}
			busy = true;
			status = "Buying...";
			layoutContent();
			StoreClient.buyOrClaim(item.id(), () -> {
				busy = false;
				wear();
				status = "It's yours - your shield is " + item.name() + " now!";
			}, error -> {
				busy = false;
				status = error;
				layoutContent();
			});
		}

		private void wear() {
			ShieldCosmetics.equip(shieldId);
			status = "Your shield is " + item.name() + " now";
			layoutContent();
		}

		@Override
		protected void renderPopup(DrawContext context, int mouseX, int mouseY, float delta) {
			int px = contentX();
			int py = contentY();
			int ph = contentBottom() - contentY();
			QrxDraw.fillRounded(context, px, py, PREVIEW_WIDTH, ph, 8, 0xFF0E0E14);
			if (!standing()) {
				int size = Math.min(PREVIEW_WIDTH - 8, ph - 8);
				ShieldPreviews.draw(context, shieldId, px + (PREVIEW_WIDTH - size) / 2, py + (ph - size) / 2, size, false);
			}

			int ix = contentX() + PREVIEW_WIDTH + 16;
			int iw = contentX() + contentWidth() - ix;
			int y = contentY();
			int accent = ShieldCosmetics.accent(item);
			String tag = "SHIELD";
			QrxDraw.fillRounded(context, ix, y, this.textRenderer.getWidth(tag) + 12, 12, 4, QrxUi.withAlpha(accent, 0xD0));
			context.drawTextWithShadow(this.textRenderer, tag, ix + 5, y + 2, 0xFF101014);
			context.drawTextWithShadow(this.textRenderer, QrxUi.trim(item.name(), iw), ix, y + 18, QrxStyle.text());
			List<String> lines = QrxUi.wrap(item.description() == null ? "" : item.description(), iw);
			for (int i = 0; i < Math.min(3, lines.size()); i++) {
				context.drawTextWithShadow(this.textRenderer, lines.get(i), ix, y + 32 + i * 10, QrxStyle.textMuted());
			}
			List<String> how = QrxUi.wrap("A skin for the shield you hold and block with, in either hand. Every QRX_ player around you sees it."
					+ " A shield with a banner on it keeps its banner.", iw);
			for (int i = 0; i < Math.min(4, how.size()); i++) {
				context.drawTextWithShadow(this.textRenderer, how.get(i), ix, y + 100 + i * 10, QrxStyle.textMuted());
			}
			if (!status.isEmpty()) {
				for (String line : QrxUi.wrap(status, iw)) {
					context.drawTextWithShadow(this.textRenderer, line, ix, contentBottom() - 14, QrxStyle.text());
					break;
				}
			}
		}
	}
}
