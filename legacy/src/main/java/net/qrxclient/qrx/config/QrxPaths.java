package net.qrxclient.qrx.config;

import java.nio.file.Path;

/** The QRX_ folder, for the sources shared with the modern mod. */
public final class QrxPaths {

	private QrxPaths() {
	}

	public static Path root() {
		return net.qrxclient.legacy.QrxPaths.root();
	}
}
