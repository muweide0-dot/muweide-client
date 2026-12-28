package net.qrxclient.qrx.client.modules.performance;

/** Where the camera was when a draw list was made (TurboPlantBatchMixin puts it on Sodium's list). */
public interface PlantBatchKey {
	long qrx$cameraKey();

	void qrx$cameraKey(long key);
}
