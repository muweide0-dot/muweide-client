package net.qrxclient.qrx.dev.pets;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.qrxclient.qrx.client.cosmetics.CosmeticsCatalog;
import net.qrxclient.qrx.client.gui.widget.QrxButton;
import net.qrxclient.qrx.client.gui.widget.QrxDraw;
import net.qrxclient.qrx.client.gui.widget.QrxStyle;
import net.qrxclient.qrx.client.gui.widget.QrxUi;
import net.qrxclient.qrx.client.gui.window.QrxWindow;
import net.qrxclient.qrx.client.network.StoreClient;

import java.util.List;

/** One pet in the Store: its turntable on a dark stage, the price and Buy (QRX_ Coins) - or take it out / put it away. */
final class PetDetailScreen extends net.qrxclient.qrx.client.gui.window.QrxPopup {

	private static final int PREVIEW_WIDTH = 250;

	private final CosmeticsCatalog.Item item;
	private final String petId;
	private String status = "";
	private boolean busy;

	PetDetailScreen(Screen parent, CosmeticsCatalog.Item item) {
		super(parent, Text.literal(item.name()), 620, 380);
		this.item = item;
		this.petId = PetStore.petId(item);
	}

	@Override
	protected void layoutPopup() {
		this.clearChildren();
		int ix = contentX() + PREVIEW_WIDTH + 16;
		int iw = contentX() + contentWidth() - ix;
		boolean owned = StoreClient.owns(item.id());
		boolean out = petId.equals(PetsModule.pet());
		QrxButton action = new QrxButton(ix, contentY() + 70, iw, 20, Text.literal(busy ? "..." : out ? "Put it away"
				: owned ? "Take it out" : StoreClient.buyLabel(PetStore.price(item))), b -> action(owned, out));
		if (!out) {
			action.primary();
		}
		addDrawableChild(action);
	}

	private void action(boolean owned, boolean out) {
		if (busy) {
			return;
		}
		if (out) {
			PetsModule.setPet("");
			status = "Put away";
			layoutContent();
			return;
		}
		if (owned) {
			takeOut();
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
			takeOut();
			status = "It's yours - " + item.name() + " follows you now!";
		}, error -> {
			busy = false;
			status = error;
			layoutContent();
		});
	}

	private void takeOut() {
		PetsModule.setPet(petId);
		PetsModule.enableIfOff();
		status = item.name() + " follows you now";
		layoutContent();
	}

	@Override
	protected void renderPopupOver(DrawContext context, int mouseX, int mouseY, float delta) {
		int px = contentX();
		int py = contentY();
		int ph = contentBottom() - contentY();
		QrxDraw.fillRounded(context, px, py, PREVIEW_WIDTH, ph, 8, 0xFF0E0E14);
		int size = Math.min(PREVIEW_WIDTH - 8, ph - 8);
		context.enableScissor(px + 1, py + 1, px + PREVIEW_WIDTH - 1, py + ph - 1);
		if (!PetPreviews.draw(context, petId, px + (PREVIEW_WIDTH - size) / 2, py + (ph - size) / 2, size, true)) {
			String loading = "Loading the preview...";
			context.drawTextWithShadow(this.textRenderer, loading, px + (PREVIEW_WIDTH - this.textRenderer.getWidth(loading)) / 2, py + ph / 2 - 4, QrxStyle.textMuted());
		}
		context.disableScissor();

		int ix = contentX() + PREVIEW_WIDTH + 16;
		int iw = contentX() + contentWidth() - ix;
		int y = contentY();
		int accent = PetStore.accent(item);
		String tag = "PET";
		QrxDraw.fillRounded(context, ix, y, this.textRenderer.getWidth(tag) + 12, 12, 4, QrxUi.withAlpha(accent, 0xD0));
		context.drawTextWithShadow(this.textRenderer, tag, ix + 5, y + 2, 0xFF101014);
		context.drawTextWithShadow(this.textRenderer, QrxUi.trim(item.name(), iw), ix, y + 18, QrxStyle.text());
		List<String> lines = QrxUi.wrap(item.description() == null ? "" : item.description(), iw);
		for (int i = 0; i < Math.min(3, lines.size()); i++) {
			context.drawTextWithShadow(this.textRenderer, lines.get(i), ix, y + 32 + i * 10, QrxStyle.textMuted());
		}
		List<String> how = QrxUi.wrap("Follows you everywhere, does tricks when you stand still, sits on your shoulder and celebrates your kills."
				+ " Every QRX_ player around you sees it. Size: Locker > Pets. Tricks: the Pets module.", iw);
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
