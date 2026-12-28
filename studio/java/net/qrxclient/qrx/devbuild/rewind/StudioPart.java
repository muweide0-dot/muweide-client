package net.qrxclient.qrx.devbuild.rewind;

import java.util.Map;

/** A model part, the same on every version (StudioPartMixin puts it on the game's class). */
public interface StudioPart {

	/** x, y, z (pixels), rx, ry, rz (radians), sx, sy, sz. */
	void qrx$get(float[] into);

	void qrx$set(float[] from);

	/** Back to how the model was made. */
	void qrx$rest();

	/** Its children by name. */
	Map<String, ?> qrx$inside();

	/** Its own boxes: min x, y, z, max x, y, z each. */
	float[] qrx$boxes();
}
