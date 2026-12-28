package net.qrxclient.qrx;

import net.fabricmc.api.ModInitializer;
import net.qrxclient.qrx.config.QrxPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common (non-client-only) entrypoint. QRX_ Client is a client-side-only mod
 * today, but module registration/config live outside the {@code client}
 * source set so a future companion server plugin (e.g. exposing TPS for the
 * Server Tools graphs) can depend on this jar without pulling in rendering code.
 */
public final class QrxClient implements ModInitializer {

	public static final String MOD_ID = "qrx-client";
	public static final Logger LOGGER = LoggerFactory.getLogger("QRX_ Client");

	@Override
	public void onInitialize() {
		QrxPaths.ensureDirectories();
		LOGGER.info("QRX_ Client initializing (config root: {})", QrxPaths.root());
	}
}
