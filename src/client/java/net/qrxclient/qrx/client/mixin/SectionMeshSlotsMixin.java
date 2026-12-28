package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.qrxclient.qrx.client.util.AllocationSlots;
import org.spongepowered.asm.mixin.Unique;
*///?}

/**
 * Lets a compiled chunk section mesh hold its own terrain buffer allocations (26.x): one slot per
 * uber buffer that holds it - three block layers times vertex + index buffer. See
 * {@link net.qrxclient.qrx.client.util.SlotMirrorMap}. Plain fields rather than arrays, so the
 * lookup touches nothing but the mesh object the renderer just read anyway.
 */
//? if >=26.1 {
/*@Mixin(CompiledSectionMesh.class)
public abstract class SectionMeshSlotsMixin implements AllocationSlots {

	@Unique
	private Object qrx$owner0, qrx$owner1, qrx$owner2, qrx$owner3, qrx$owner4, qrx$owner5;
	@Unique
	private Object qrx$value0, qrx$value1, qrx$value2, qrx$value3, qrx$value4, qrx$value5;
	// Set once more owners than slots ever held this mesh; from then on the maps answer.
	@Unique
	private boolean qrx$overflow;

	@Override
	public Object qrx$slotGet(Object owner) {
		if (qrx$overflow) {
			return UNKNOWN;
		}
		if (qrx$owner0 == owner) {
			return qrx$value0;
		}
		if (qrx$owner1 == owner) {
			return qrx$value1;
		}
		if (qrx$owner2 == owner) {
			return qrx$value2;
		}
		if (qrx$owner3 == owner) {
			return qrx$value3;
		}
		if (qrx$owner4 == owner) {
			return qrx$value4;
		}
		if (qrx$owner5 == owner) {
			return qrx$value5;
		}
		return null; // every put for this key went through a slot, so the map has nothing either
	}

	@Override
	public void qrx$slotPut(Object owner, Object value) {
		if (qrx$overflow) {
			return;
		}
		// Existing slot for this owner first - claiming a freed earlier slot instead would leave a
		// stale duplicate behind.
		if (qrx$owner0 == owner) {
			qrx$value0 = value;
		} else if (qrx$owner1 == owner) {
			qrx$value1 = value;
		} else if (qrx$owner2 == owner) {
			qrx$value2 = value;
		} else if (qrx$owner3 == owner) {
			qrx$value3 = value;
		} else if (qrx$owner4 == owner) {
			qrx$value4 = value;
		} else if (qrx$owner5 == owner) {
			qrx$value5 = value;
		} else if (qrx$owner0 == null) {
			qrx$owner0 = owner;
			qrx$value0 = value;
		} else if (qrx$owner1 == null) {
			qrx$owner1 = owner;
			qrx$value1 = value;
		} else if (qrx$owner2 == null) {
			qrx$owner2 = owner;
			qrx$value2 = value;
		} else if (qrx$owner3 == null) {
			qrx$owner3 = owner;
			qrx$value3 = value;
		} else if (qrx$owner4 == null) {
			qrx$owner4 = owner;
			qrx$value4 = value;
		} else if (qrx$owner5 == null) {
			qrx$owner5 = owner;
			qrx$value5 = value;
		} else {
			qrx$overflow = true;
		}
	}

	@Override
	public void qrx$slotRemove(Object owner) {
		if (qrx$owner0 == owner) {
			qrx$owner0 = null;
			qrx$value0 = null;
		} else if (qrx$owner1 == owner) {
			qrx$owner1 = null;
			qrx$value1 = null;
		} else if (qrx$owner2 == owner) {
			qrx$owner2 = null;
			qrx$value2 = null;
		} else if (qrx$owner3 == owner) {
			qrx$owner3 = null;
			qrx$value3 = null;
		} else if (qrx$owner4 == owner) {
			qrx$owner4 = null;
			qrx$value4 = null;
		} else if (qrx$owner5 == owner) {
			qrx$owner5 = null;
			qrx$value5 = null;
		}
	}
}
*///?} else {
@Mixin(net.minecraft.client.render.WorldRenderer.class)
public abstract class SectionMeshSlotsMixin {
}
//?}
