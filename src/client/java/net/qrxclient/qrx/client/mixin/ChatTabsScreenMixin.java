package net.qrxclient.qrx.client.mixin;

import net.qrxclient.qrx.client.chat.ChatBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The tab and shortcut row of the open chat (see {@link ChatBar}). */
//? if <26.1 {
@Mixin(net.minecraft.client.gui.screen.ChatScreen.class)
public abstract class ChatTabsScreenMixin {

	@Shadow
	protected net.minecraft.client.gui.widget.TextFieldWidget chatField;

	@Inject(method = "render", at = @At("TAIL"), require = 0)
	private void qrx$bar(net.minecraft.client.gui.DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (chatField != null) {
			net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
			ChatBar.render(context, chatField.getText(), client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight(), mouseX, mouseY);
		}
	}

	//? if <1.21.5 {
	/*@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
	private void qrx$click(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
		if (button <= 1 && ChatBar.click(x, y, button)) {
			qrx$type();
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, require = 0)
	private void qrx$key(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
		if (ChatBar.key(key)) {
			qrx$type();
			cir.setReturnValue(true);
		}
	}
	*///?} else {
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
	private void qrx$click(net.minecraft.client.gui.Click click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
		if (click.button() <= 1 && ChatBar.click(click.x(), click.y(), click.button())) {
			qrx$type();
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, require = 0)
	private void qrx$key(net.minecraft.client.input.KeyInput input, CallbackInfoReturnable<Boolean> cir) {
		if (ChatBar.key(input.key())) {
			qrx$type();
			cir.setReturnValue(true);
		}
	}
	//?}

	@Inject(method = "removed", at = @At("HEAD"), require = 0)
	private void qrx$closed(CallbackInfo ci) {
		ChatBar.closed();
	}

	private void qrx$type() {
		String typed = ChatBar.takeTyped();
		if (typed != null && chatField != null) {
			chatField.setText(typed);
		}
	}
}
//?} else {
/*@Mixin(net.minecraft.client.gui.screens.ChatScreen.class)
public abstract class ChatTabsScreenMixin {

	@Shadow
	protected net.minecraft.client.gui.components.EditBox input;

	@Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
	private void qrx$bar(net.minecraft.client.gui.GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (input != null) {
			net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
			ChatBar.render(context, input.getValue(), client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight(), mouseX, mouseY);
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
	private void qrx$click(net.minecraft.client.input.MouseButtonEvent click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
		if (click.button() <= 1 && ChatBar.click(click.x(), click.y(), click.button())) {
			qrx$type();
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, require = 0)
	private void qrx$key(net.minecraft.client.input.KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (ChatBar.key(event.key())) {
			qrx$type();
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "removed", at = @At("HEAD"), require = 0)
	private void qrx$closed(CallbackInfo ci) {
		ChatBar.closed();
	}

	private void qrx$type() {
		String typed = ChatBar.takeTyped();
		if (typed != null && input != null) {
			input.setValue(typed);
		}
	}
}
*///?}
