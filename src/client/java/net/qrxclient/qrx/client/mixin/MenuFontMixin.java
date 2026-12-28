package net.qrxclient.qrx.client.mixin;

import net.qrxclient.qrx.client.gui.QrxFonts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Every glyph lookup (measuring and drawing) passes through this one private method, so swapping
 * the font id here moves QRX_ menus onto Inter without touching any call site - see
 * {@link QrxFonts} for the scope and the per-GUI-scale font trick.
 */
//? if <1.21.5 {
/*// 1.21.1: every glyph lookup asks getFontStorage(Identifier) for the font.
@Mixin(net.minecraft.client.font.TextRenderer.class)
public abstract class MenuFontMixin {

	@ModifyVariable(method = "getFontStorage", at = @At("HEAD"), argsOnly = true)
	private net.minecraft.util.Identifier qrx$menuFont(net.minecraft.util.Identifier id) {
		return net.qrxclient.qrx.client.compat.StyleSpriteSource.id(QrxFonts.remap(net.qrxclient.qrx.client.compat.StyleSpriteSource.of(id)));
	}
}
*///?} else if <26.1 {
@Mixin(net.minecraft.client.font.TextRenderer.class)
public abstract class MenuFontMixin {

	@ModifyVariable(method = "getGlyphs", at = @At("HEAD"), argsOnly = true)
	private net.minecraft.text.StyleSpriteSource qrx$menuFont(net.minecraft.text.StyleSpriteSource source) {
		return QrxFonts.remap(source);
	}
}
//?} else {
/*@Mixin(net.minecraft.client.gui.Font.class)
public abstract class MenuFontMixin {

	@ModifyVariable(method = "getGlyphSource", at = @At("HEAD"), argsOnly = true)
	private net.minecraft.network.chat.FontDescription qrx$menuFont(net.minecraft.network.chat.FontDescription source) {
		return QrxFonts.remap(source);
	}
}
*///?}
