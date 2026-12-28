package net.qrxclient.qrx.preview;

import net.qrxclient.qrx.client.addon.QrxAddon;
import net.qrxclient.qrx.module.ModuleRegistry;

/**
 * Dev build only: registers the features that aren't released yet (QrxClientMod.loadAddons loads this class by name;
 * release jars don't contain it). Hooks inside existing code check {@link net.qrxclient.qrx.client.Preview#ON} instead.
 */
public final class QrxPreview implements QrxAddon {

	@Override
	public void onQrxInitialize() {
		ModuleRegistry.register(new net.qrxclient.qrx.preview.tweaks.RideableOpacityModule());
		net.qrxclient.qrx.preview.guide.GuideTrigger.register();
		// Dev build only (src/dev, ./build-dev.sh): features still being tested - release jars don't contain the class.
		try {
			Class.forName("net.qrxclient.qrx.devbuild.DevFeatures").asSubclass(QrxAddon.class).getDeclaredConstructor().newInstance().onQrxInitialize();
		} catch (ClassNotFoundException releaseBuild) {
			// not a dev build
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			net.qrxclient.qrx.QrxClient.LOGGER.error("Dev build features failed to initialize", e);
		}
	}
}
