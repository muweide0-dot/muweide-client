package net.qrxclient.qrx.client.redstone;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.qrxclient.qrx.client.gui.widget.QrxButton;
import net.qrxclient.qrx.client.gui.widget.QrxUi;
import net.qrxclient.qrx.client.gui.window.QrxWindow;

/**
 * Name and save the selection (Save in Redstone Mode) as a .qrxschem, or as a .litematic to share with friends who
 * use Litematica instead of QRX_.
 */
public final class SchematicSaveScreen extends QrxWindow {

	private TextFieldWidget name;
	/** Remembered while the game runs, so sharing several builds doesn't mean switching every time. */
	private static boolean litematic;

	public SchematicSaveScreen() {
		super(Text.literal("Save Schematic"), 360, 172);
	}

	/** Dev-only (screenshot tour): picks the format as its button would. */
	public void litematicForTour(boolean on) {
		litematic = on;
		layoutContent();
	}

	@Override
	protected void layoutContent() {
		String value = name != null ? name.getText() : "redstone-" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("MMdd-HHmm"));
		this.clearChildren();
		name = new TextFieldWidget(this.textRenderer, contentX(), contentY() + 14, contentWidth(), 16, Text.literal("Name"));
		name.setMaxLength(64);
		name.setText(value);
		addDrawableChild(name);
		setInitialFocus(name);
		int half = (contentWidth() - 8) / 2;
		addDrawableChild(new QrxButton(contentX(), contentY() + 50, half, 18, Text.literal(".qrxschem (QRX_)"), b -> {
			litematic = false;
			layoutContent();
		}).selected(!litematic));
		addDrawableChild(new QrxButton(contentX() + half + 8, contentY() + 50, half, 18, Text.literal(".litematic (Litematica)"), b -> {
			litematic = true;
			layoutContent();
		}).selected(litematic));
		addDrawableChild(new QrxButton(contentX(), contentBottom() - 20, half, 20, Text.literal("Save"), b -> {
			SchematicIO.saveSelection(name.getText(), litematic);
			requestClose();
		}));
		addDrawableChild(new QrxButton(contentX() + half + 8, contentBottom() - 20, half, 20, Text.literal("Cancel"), b -> requestClose()));
	}

	@Override
	protected void renderContentLayer(DrawContext context, int mouseX, int mouseY, float delta) {
		context.drawTextWithShadow(this.textRenderer, "Name (" + RmState.volume() + " blocks)", contentX(), contentY() + 3, QrxUi.muted());
		String where = litematic ? "Saved to schematics/ - friends without QRX_ can load it in Litematica"
				: "Saved to schematics/qrx - keeps running clocks exactly; listed under Schematics > QRX_";
		context.drawTextWithShadow(this.textRenderer, QrxUi.trim(where, contentWidth()), contentX(), contentY() + 38, QrxUi.muted());
	}
}
