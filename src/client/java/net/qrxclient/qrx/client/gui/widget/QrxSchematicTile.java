package net.qrxclient.qrx.client.gui.widget;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.narration.NarrationPart;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * One schematic file in {@link net.qrxclient.qrx.client.gui.SchematicsScreen}'s grid: a picture of the build drawn
 * from its blocks, its name, size and block count. Clicking selects it for the large preview.
 */
public final class QrxSchematicTile extends ClickableWidget {

	/** Room under the picture for the two text lines. */
	public static final int TEXT_HEIGHT = 14;

	private final SchematicPreviews.Entry entry;
	private final String name;
	private final boolean selected;
	private final Runnable onSelect;

	public QrxSchematicTile(int width, int height, SchematicPreviews.Entry entry, String name, boolean selected, Runnable onSelect) {
		super(0, 0, width, height, Text.literal(name));
		this.entry = entry;
		this.name = name;
		this.selected = selected;
		this.onSelect = onSelect;
	}

	@Override
	public void onClick(net.minecraft.client.gui.Click click, boolean doubled) {
		onSelect.run();
	}

	@Override
	protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
		int x = getX();
		int y = getY();
		int w = getWidth();
		int pictureHeight = getHeight() - TEXT_HEIGHT;
		QrxDraw.fillRounded(context, x, y, w, getHeight(), 6, isHovered() || selected ? QrxStyle.cardHover() : QrxStyle.card());
		QrxDraw.fillRounded(context, x + 3, y + 3, w - 6, pictureHeight - 3, 4, QrxStyle.sunken());
		QrxDraw.strokeRounded(context, x, y, w, getHeight(), 6,
				selected ? QrxStyle.accent() : isHovered() ? QrxStyle.borderStrong() : QrxStyle.border());

		TextRenderer font = MinecraftClient.getInstance().textRenderer;
		if (!SchematicPreviews.draw(context, entry, x + 5, y + 5, w - 10, pictureHeight - 7)) {
			String text = entry.failed() ? "No preview" : "Loading...";
			context.drawTextWithShadow(font, text, x + (w - MinecraftClient.getInstance().textRenderer.getWidth(text)) / 2, y + pictureHeight / 2 - 4, QrxStyle.textFaint());
		}
		// only the name: size and block count are in the panel beside the grid, so many builds fit on screen
		context.drawTextWithShadow(font, QrxUi.trim(name, w - 8), x + 4, y + pictureHeight + 3, QrxStyle.text());
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
		builder.put(NarrationPart.TITLE, getMessage());
	}
}
