package net.qrxclient.launcher.data;

import net.qrxclient.launcher.social.StoreApi;

/** Which store items you own - the QRX_ server's record. */
public final class StoreOwnership {

	private StoreOwnership() {
	}

	public static boolean owns(String itemId) {
		return StoreApi.owns(itemId);
	}
}
