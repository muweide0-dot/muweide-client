package net.qrxclient.qrx.config;

import java.nio.file.Path;

/** Offline bench stub: no config folder (set -Dqrx.bench.config=dir to test live reload). */
public final class QrxPaths {
	public static Path config() {
		return Path.of(System.getProperty("qrx.bench.config", "/nonexistent-qrx-config"));
	}
}
