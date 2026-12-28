package net.qrxclient.qrx.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.text.Text;
import net.qrxclient.qrx.client.gui.QrxBadge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * Draws a small QRX_ Client badge before a player's name in the tab (player
 * list) HUD - the same "which client is this player using" badge
 * Lunar/NoRisk-style clients show. Always shown for the local player; also
 * shown for other players currently online with QRX_ Client on the
 * configured server, if any (see {@link QrxBadge#isKnownQrxName}).
 * {@link QrxBadge} draws the identical badge in chat ({@link ChatHudMixin})
 * and above players' heads ({@link PlayerNameTagBadgeMixin}).
 *
 * <p>{@code PlayerListHud#render} calls {@code DrawContext#drawTextWithShadow
 * (TextRenderer, Text, int, int, int)} three times: the player name (what
 * this redirects, {@code ordinal = 0}), the right-aligned score text, and
 * the heart-count fallback text - all three share the exact same method
 * descriptor, so without the ordinal this would also (wrongly) fire for the
 * score column.
 */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {

	// @WrapOperation, not @Redirect: other clients (Lunar's tab logo) redirect the same call, and two redirects on one
	// call crash the game at start. The plain name still goes through original so their change keeps working.
	@WrapOperation(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V",
			ordinal = 0))
	//? if <1.21.5 {
	/*private int qrx$drawNameWithBadge(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color, Operation<Integer> original) {
		qrx$drawName(context, textRenderer, text, x, y, color, (c, t, tx, ty, col) -> original.call(c, textRenderer, t, tx, ty, col));
		return x + textRenderer.getWidth(text);
	}

	private void qrx$drawName(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color, net.qrxclient.qrx.client.gui.TabNames.NameDraw plain) {
	*///?} else {
	private void qrx$drawNameWithBadge(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color, Operation<Void> original) {
		net.qrxclient.qrx.client.gui.TabNames.NameDraw plain = (c, t, tx, ty, col) -> original.call(c, textRenderer, t, tx, ty, col);
	//?}
		color = net.qrxclient.qrx.dev.tweaks.BetterTabListModule.fadeText(color); // Better Tab List open/close fade
		Object[] row = net.qrxclient.qrx.client.gui.TabNames.rowFor(text);
		int room = net.qrxclient.qrx.client.gui.TabNames.room(x);
		if (row == null) {
			qrx$draw(context, textRenderer, text, x, y, color, room, plain);
			net.qrxclient.qrx.client.voice.VoiceIndicators.tabRow(context, textRenderer, text, x, y, room);
			return;
		}
		text = (Text) row[0];
		if (!(Boolean) row[1]) {
			qrx$draw(context, textRenderer, text, x, y, color, room, plain);
			net.qrxclient.qrx.client.voice.VoiceIndicators.tabRow(context, textRenderer, text, x, y, room);
			return;
		}
		// Before the name (like Lunar/NoRisk), not after it - the name is shifted right by the badge's width plus a gap
		// (TabNames measured the column with it), vertically centered against the font height.
		int[] kinds = (int[]) row[2];
		int shift = net.qrxclient.qrx.client.gui.TabNames.badgeShift(kinds);
		int badgeY = y + (textRenderer.fontHeight - QrxBadge.SIZE) / 2;
		QrxBadge.draw(context, x, badgeY, kinds);
		qrx$draw(context, textRenderer, text, x + shift, y, color, room - shift, plain);
		net.qrxclient.qrx.client.voice.VoiceIndicators.tabRow(context, textRenderer, text, x + shift, y, room == Integer.MAX_VALUE ? room : room - shift);
	}

	/** Fits: through the original call (other mods' changes apply); too long: QRX_'s own ellipsis drawing. */
	private static void qrx$draw(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color, int room, net.qrxclient.qrx.client.gui.TabNames.NameDraw plain) {
		if (room == Integer.MAX_VALUE || textRenderer.getWidth(text) <= room) {
			plain.draw(context, text, x, y, color);
		} else {
			net.qrxclient.qrx.client.gui.TabNames.draw(context, textRenderer, text, x, y, color, room);
		}
	}
}
