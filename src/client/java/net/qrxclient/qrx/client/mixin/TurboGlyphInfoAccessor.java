package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
/*import org.spongepowered.asm.mixin.gen.Accessor;
*///?} else if >=26.1 {
/*import org.spongepowered.asm.mixin.gen.Accessor;
*///?}

/** QRX_ Turbo (26.2+): a font glyph's atlas UVs and box, for the bulk glyph path ({@link TurboGlyphBulkMixin}). */
//? if >=26.3 {
/*@Mixin(net.minecraft.client.gui.font.glyphs.BakedSheetGlyph.class)
public interface TurboGlyphInfoAccessor {

	@Accessor("u0")
	float qrx$u0();

	@Accessor("u1")
	float qrx$u1();

	@Accessor("v0")
	float qrx$v0();

	@Accessor("v1")
	float qrx$v1();

	@Accessor("left")
	float qrx$left();

	@Accessor("right")
	float qrx$right();

	@Accessor("up")
	float qrx$up();

	@Accessor("down")
	float qrx$down();
}
*///?} else if >=26.1 {
/*@Mixin(net.minecraft.client.gui.font.glyphs.BakedSheetGlyph.class)
public interface TurboGlyphInfoAccessor {

	@Accessor("u0")
	float qrx$u0();

	@Accessor("u1")
	float qrx$u1();

	@Accessor("v0")
	float qrx$v0();

	@Accessor("v1")
	float qrx$v1();

	@Accessor("left")
	float qrx$left();

	@Accessor("right")
	float qrx$right();

	@Accessor("up")
	float qrx$up();

	@Accessor("down")
	float qrx$down();
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public interface TurboGlyphInfoAccessor {
}
//?}
