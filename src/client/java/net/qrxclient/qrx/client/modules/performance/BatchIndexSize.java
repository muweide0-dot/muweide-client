package net.qrxclient.qrx.client.modules.performance;

/** The index count of a kept draw list (TurboBatchSizeMixin puts it on Sodium's list). 0: not counted. */
public interface BatchIndexSize {
	int qrx$indexSize();

	void qrx$indexSize(int size);
}
