package net.qrxclient.qrx;

import net.qrxclient.legacy.QrxLegacy;
import org.apache.logging.log4j.Logger;

/** What the clip sources shared with the modern mod need of its main class (its logger). */
public final class QrxClient {

	public static final Logger LOGGER = QrxLegacy.LOGGER;

	private QrxClient() {
	}
}
