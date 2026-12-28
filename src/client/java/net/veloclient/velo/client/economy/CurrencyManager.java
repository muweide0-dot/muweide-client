package net.veloclient.velo.client.economy;

import net.veloclient.velo.client.network.StoreClient;

/** Your QRX_ Coins balance - kept by the QRX_ server; this is the last value it reported (-1 = unknown yet). */
public final class CurrencyManager {

	private CurrencyManager() {
	}

	public static int balance() {
		return StoreClient.balance();
	}
}
