package net.qrxclient.qrx.client.gui.store;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.qrxclient.qrx.client.emotes.EmoteCatalog;
import net.qrxclient.qrx.client.emotes.EmoteLibrary;
import net.qrxclient.qrx.client.emotes.Emotes;
import net.qrxclient.qrx.client.gui.widget.EntityPreviewWidget;
import net.qrxclient.qrx.client.gui.widget.QrxButton;
import net.qrxclient.qrx.client.gui.widget.QrxDraw;
import net.qrxclient.qrx.client.gui.widget.QrxStyle;
import net.qrxclient.qrx.client.gui.widget.QrxUi;
import net.qrxclient.qrx.client.gui.window.QrxWindow;
import net.qrxclient.qrx.client.network.StoreClient;

import java.util.List;

/**
 * One emote: you doing it in 3D on a loop (with its sounds and particles), the price and Buy (QRX_ Coins) - and once
 * it's yours, which wheel slot it sits in (1-8) and "Play now".
 */
public final class EmoteDetailScreen extends net.qrxclient.qrx.client.gui.window.QrxPopup {

	private static final int PREVIEW_WIDTH = 230;

	private final EmoteCatalog.EmoteType type;
	private String status = "";
	private boolean busy;

	public EmoteDetailScreen(Screen parent, EmoteCatalog.EmoteType type) {
		super(parent, Text.literal(type.name()), 600, 400);
		this.type = type;
		onClosed(() -> Emotes.setPreview(null));
	}

	@Override
	protected void layoutPopup() {
		this.clearChildren();
		Emotes.setPreview(type.id()); // after the page underneath dropped its try-ons
		int x = contentX();
		addDrawableChild(new EntityPreviewWidget(x, contentY(), PREVIEW_WIDTH, contentBottom() - contentY()).spin(0f, 20f));

		int ix = x + PREVIEW_WIDTH + 16;
		int iw = contentX() + contentWidth() - ix;
		boolean owned = EmoteCatalog.owns(type.id());
		int price = StoreClient.price(type.itemId(), type.price());
		if (!owned) {
			QrxButton buy = new QrxButton(ix, contentY() + 70, iw, 20,
					Text.literal(busy ? "..." : StoreClient.buyLabel(price)), b -> PurchaseConfirm.ask(this, type.name(), price, this::buy));
			buy.primary();
			addDrawableChild(buy);
			return;
		}
		boolean inWorld = net.minecraft.client.MinecraftClient.getInstance().player != null;
		QrxButton play = new QrxButton(ix, contentY() + 70, iw, 20, Text.literal(inWorld ? "Play now" : "Play now (join a world)"), b -> playNow());
		play.primary();
		play.active = inWorld;
		addDrawableChild(play);
		// wheel slots 1-8
		int slot = EmoteCatalog.slotOf(type.id());
		int size = Math.min(26, (iw - 7 * 4) / 8);
		for (int i = 0; i < EmoteCatalog.SLOTS; i++) {
			int index = i;
			QrxButton b = new QrxButton(ix + i * (size + 4), contentY() + 122, size, 20, Text.literal(String.valueOf(i + 1)), btn -> {
				EmoteCatalog.setSlot(index, slot == index ? null : type.id());
				status = slot == index ? "Taken off the wheel" : "On your wheel at " + (index + 1);
				layoutContent();
			});
			if (i == slot) {
				b.primary();
			}
			addDrawableChild(b);
		}
	}

	private void playNow() {
		var module = net.qrxclient.qrx.client.modules.cosmetics.EmotesModule.get();
		if (module == null) {
			return;
		}
		Emotes.setPreview(null);
		this.client.setScreen(null);
		module.play(type.id());
	}

	private void buy() {
		if (busy) {
			return;
		}
		if (!StoreClient.connected()) {
			status = "Connect to QRX_ Network first (in a world with a Microsoft account)";
			return;
		}
		busy = true;
		status = "Buying...";
		layoutContent();
		StoreClient.buyOrClaim(type.itemId(), () -> {
			busy = false;
			int slot = EmoteCatalog.slot(0) == null ? 0 : EmoteCatalog.slotOf(type.id());
			status = slot >= 0 ? "It's yours - on your emote wheel (hold B)" : "It's yours - pick a wheel slot below";
			layoutContent();
		}, error -> {
			busy = false;
			status = error;
			layoutContent();
		});
	}

	@Override
	protected void renderPopupOver(DrawContext context, int mouseX, int mouseY, float delta) {
		// (the preview draws the emote's effects and props itself, in 3D)
		int ix = contentX() + PREVIEW_WIDTH + 16;
		int iw = contentX() + contentWidth() - ix;
		int y = contentY();
		int accent = type.accent();
		String tag = "EMOTE";
		QrxDraw.fillRounded(context, ix, y, this.textRenderer.getWidth(tag) + 12, 12, 4, QrxUi.withAlpha(accent, 0xD0));
		context.drawTextWithShadow(this.textRenderer, tag, ix + 5, y + 2, 0xFF101014);
		context.drawTextWithShadow(this.textRenderer, QrxUi.trim(type.name(), iw), ix, y + 18, QrxStyle.text());
		List<String> lines = QrxUi.wrap(type.description(), iw);
		for (int i = 0; i < Math.min(3, lines.size()); i++) {
			context.drawTextWithShadow(this.textRenderer, lines.get(i), ix, y + 32 + i * 10, QrxStyle.textMuted());
		}
		EmoteLibrary.Emote emote = EmoteLibrary.get(type.id());
		String facts = emote == null ? "Loading..." : String.format(java.util.Locale.ROOT, "%s  ·  %.1f s",
				emote.loop() ? "Loops until you move" : "Plays once", emote.durationSeconds());
		if (emote != null && emote.credit() != null) {
			context.drawTextWithShadow(this.textRenderer, QrxUi.trim("♪ " + emote.credit(), iw), ix, contentBottom() - 26, QrxUi.withAlpha(accent, 0xFF));
		}
		context.drawTextWithShadow(this.textRenderer, QrxUi.trim(facts, iw), ix, y + 96, QrxStyle.textMuted());
		if (EmoteCatalog.owns(type.id())) {
			context.drawTextWithShadow(this.textRenderer, "Emote wheel slot (hold B in game)", ix, y + 110, QrxStyle.textMuted());
			// what's in the slot under the mouse
			int size = Math.min(26, (iw - 7 * 4) / 8);
			for (int i = 0; i < EmoteCatalog.SLOTS; i++) {
				int bx = ix + i * (size + 4);
				if (mouseX >= bx && mouseX < bx + size && mouseY >= y + 122 && mouseY < y + 142) {
					String holder = EmoteCatalog.slot(i);
					String hint = holder == null ? "Slot " + (i + 1) + ": empty" : holder.equals(type.id()) ? "Click to take it off the wheel"
							: "Slot " + (i + 1) + ": replaces " + EmoteCatalog.name(holder);
					context.drawTextWithShadow(this.textRenderer, QrxUi.trim(hint, iw), ix, y + 148, QrxStyle.textMuted());
				}
			}
		}
		context.drawTextWithShadow(this.textRenderer, QrxUi.trim(status, iw), ix, contentBottom() - 12, QrxStyle.text());
	}
}
