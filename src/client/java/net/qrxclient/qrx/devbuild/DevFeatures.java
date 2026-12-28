package net.qrxclient.qrx.devbuild;

import net.qrxclient.qrx.client.addon.QrxAddon;
import net.qrxclient.qrx.module.ModuleRegistry;

/** Modules promoted from the dev build (loaded by name from QrxPreview). */
public final class DevFeatures implements QrxAddon {

	@Override
	public void onQrxInitialize() {
		ModuleRegistry.register(new ShieldIndicatorModule());
		ModuleRegistry.register(new net.qrxclient.qrx.devbuild.slots.NumberedInventoryModule());
		ModuleRegistry.register(new net.qrxclient.qrx.devbuild.colors.ColorCodesModule());
		//? if >=1.21.11 {
		ModuleRegistry.register(new net.qrxclient.qrx.devbuild.rewind.RewindModule());
		net.qrxclient.qrx.devbuild.accounts.AccountSwitcher.register();
		//?}
	}
}
