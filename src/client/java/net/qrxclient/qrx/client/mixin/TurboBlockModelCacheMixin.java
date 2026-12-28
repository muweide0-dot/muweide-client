package net.qrxclient.qrx.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=26.1 {
/*import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * Block model memo (TNT Optimizer's switch, and always with QRX_ Turbo since 2026-11-21): block-shaped entities (primed TNT, falling blocks, block displays, minecart contents
 * ...) rebuild their block model every frame - the model set lookup plus the whole Fabric model pipeline (quads into a
 * mutable view and back). Profiled 2026-11-11 in a TNT farm: 60 primed TNT cost 7% of the render thread. The result
 * only depends on the block state and the display context (the model seed is a constant), so the first build is
 * remembered and later ones copy it - until the model set changes (resource reload). Render thread only, off with -Dqrx.blockModelMemo=false.
 */
//? if >=26.2 {
/*@Mixin(net.minecraft.client.renderer.block.BlockModelResolver.class)
public abstract class TurboBlockModelCacheMixin {

	@Unique
	private static final boolean ON = !"false".equals(System.getProperty("qrx.blockModelMemo"));
	@Unique
	private static final boolean AB = net.qrxclient.qrx.client.util.PerfAB.listed("modelmemo");
	@Unique
	private static final int MAX_ENTRIES = 512;

	@Shadow
	@Final
	private net.minecraft.client.resources.model.ModelManager modelManager;

	@Unique
	private final IdentityHashMap<BlockState, IdentityHashMap<BlockDisplayContext, Object[]>> qrx$memo = new IdentityHashMap<>();
	@Unique
	private Object qrx$modelSet;
	@Unique
	private int qrx$entries;
	@Unique
	private boolean qrx$recording;

	@Inject(method = "update", at = @At("HEAD"), cancellable = true)
	private void qrx$fromMemo(BlockModelRenderState state, BlockState block, BlockDisplayContext context, CallbackInfo ci) {
		qrx$recording = false;
		// TNT Optimizer's switch, or QRX_ Turbo (block displays: server spawns are built from hundreds of them)
		if (!ON || AB && net.qrxclient.qrx.client.util.PerfAB.offPhase || !(net.qrxclient.qrx.client.modules.performance.TntOptimizerModule.reuseModels()
				|| net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo)
				|| !com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
			return;
		}
		Object set = modelManager.getBlockModelSet();
		if (set != qrx$modelSet) {
			qrx$memo.clear();
			qrx$entries = 0;
			qrx$modelSet = set;
		}
		IdentityHashMap<BlockDisplayContext, Object[]> byContext = qrx$memo.get(block);
		Object[] m = byContext == null ? null : byContext.get(context);
		if (m == null) {
			qrx$recording = qrx$entries < MAX_ENTRIES;
			return;
		}
		TurboBlockModelStateAccessor a = (TurboBlockModelStateAccessor) state;
		// a recycled display state still has last time's list (clear() only drops the field): fill that one again
		List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> mine = a.qrx$modelParts();
		state.clear();
		@SuppressWarnings("unchecked")
		List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> parts = (List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>) m[0];
		if (parts != null) {
			if (mine instanceof ArrayList) {
				mine.clear();
				mine.addAll(parts);
			} else {
				mine = new ArrayList<>(parts);
			}
			a.qrx$setModelParts(mine);
		}
		a.qrx$setTransformation((org.joml.Matrix4fc) m[1]);
		a.qrx$setRenderType((net.minecraft.client.renderer.rendertype.RenderType) m[2]);
		a.qrx$setSpecialRenderer((net.minecraft.client.renderer.special.SpecialModelRenderer<?>) m[3]);
		a.qrx$setSpecialTransformation((org.joml.Matrix4fc) m[4]);
		state.tintLayers().addAll((it.unimi.dsi.fastutil.ints.IntList) m[5]);
		state.blockLightCoords = (Integer) m[6];
		if (m[7] != null && !qrx$setMesh(state, m[7])) {
			return; // couldn't hand the geometry over: let vanilla build it (never an empty model)
		}
		ci.cancel();
	}

	@Inject(method = "update", at = @At("RETURN"))
	private void qrx$toMemo(BlockModelRenderState state, BlockState block, BlockDisplayContext context, CallbackInfo ci) {
		if (!qrx$recording) {
			return;
		}
		qrx$recording = false;
		// Fabric API keeps emitted geometry in its own mesh field (a new mesh each update, nulled by clear()). A memo of only
		// the vanilla fields replayed an EMPTY model (primed TNT went invisible, 2026-11-15), so the mesh is copied into the
		// memo and handed back on every hit - one copy per block state, shared read-only (nothing writes a mesh after it
		// was filled: update() clears the state first, which only nulls the field).
		Object meshCopy = null;
		if (qrx$fabricMeshInUse(state)) {
			meshCopy = qrx$copyMesh(state);
			if (meshCopy == null) {
				return; // can't copy it: never memoized
			}
		}
		TurboBlockModelStateAccessor a = (TurboBlockModelStateAccessor) state;
		List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> parts = a.qrx$modelParts();
		Object[] m = {parts == null ? null : List.copyOf(parts), a.qrx$transformation(), a.qrx$renderType(), a.qrx$specialRenderer(),
				a.qrx$specialTransformation(), new it.unimi.dsi.fastutil.ints.IntArrayList(state.tintLayers()), state.blockLightCoords, meshCopy};
		qrx$memo.computeIfAbsent(block, k -> new IdentityHashMap<>()).put(context, m);
		qrx$entries++;
	}

	// A filled copy of the state's Fabric mesh (null when there's nothing to copy or no way to).
	@Unique
	private static Object qrx$copyMesh(BlockModelRenderState state) {
		java.lang.reflect.Field f = qrx$meshField;
		if (f == null) {
			return null;
		}
		try {
			Object mesh = f.get(state);
			if (!(mesh instanceof net.fabricmc.fabric.api.client.renderer.v1.mesh.MeshView view)) {
				return null;
			}
			var copy = net.fabricmc.fabric.api.client.renderer.v1.Renderer.get().mutableMesh();
			view.outputTo(copy.emitter());
			if (copy.size() != view.size() || !f.getType().isInstance(copy)) {
				return null;
			}
			// shared by every block of this kind and never written again: Fabric's per-draw copy of it is made only once
			Object once = new net.qrxclient.qrx.client.util.FrozenMesh(copy);
			return f.getType().isInstance(once) ? once : copy;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}

	@Unique
	private static boolean qrx$setMesh(BlockModelRenderState state, Object mesh) {
		java.lang.reflect.Field f = qrx$meshField;
		if (f == null) {
			return false;
		}
		try {
			f.set(state, mesh);
			return true;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return false;
		}
	}

	@Unique
	private static java.lang.reflect.Field qrx$meshField;
	@Unique
	private static boolean qrx$meshLookedUp;

	// True when Fabric's mixin-added mesh field holds quads - or when it can't be checked at all: Fabric API is always
	// loaded, so a missing/renamed field means "unknown", and an unknown result must never be memoized (invisible TNT).
	@Unique
	private static boolean qrx$fabricMeshInUse(BlockModelRenderState state) {
		if (!qrx$meshLookedUp) {
			qrx$meshLookedUp = true;
			try {
				for (java.lang.reflect.Field f : BlockModelRenderState.class.getDeclaredFields()) {
					if (net.fabricmc.fabric.api.client.renderer.v1.mesh.MeshView.class.isAssignableFrom(f.getType())) {
						f.setAccessible(true);
						qrx$meshField = f;
						break;
					}
				}
			} catch (RuntimeException e) {
				qrx$meshField = null;
			}
		}
		java.lang.reflect.Field f = qrx$meshField;
		if (f == null) {
			return true;
		}
		try {
			Object mesh = f.get(state);
			return mesh != null && ((net.fabricmc.fabric.api.client.renderer.v1.mesh.MeshView) mesh).size() > 0;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return true;
		}
	}
}
*///?} else if >=26.1 {
/*// 26.1: the same memo; the render state has no block light field yet
@Mixin(net.minecraft.client.renderer.block.BlockModelResolver.class)
public abstract class TurboBlockModelCacheMixin {

	@Unique
	private static final boolean ON = !"false".equals(System.getProperty("qrx.blockModelMemo"));
	@Unique
	private static final boolean AB = net.qrxclient.qrx.client.util.PerfAB.listed("modelmemo");
	@Unique
	private static final int MAX_ENTRIES = 512;

	@Shadow
	@Final
	private net.minecraft.client.resources.model.ModelManager modelManager;

	@Unique
	private final IdentityHashMap<BlockState, IdentityHashMap<BlockDisplayContext, Object[]>> qrx$memo = new IdentityHashMap<>();
	@Unique
	private Object qrx$modelSet;
	@Unique
	private int qrx$entries;
	@Unique
	private boolean qrx$recording;

	@Inject(method = "update", at = @At("HEAD"), cancellable = true)
	private void qrx$fromMemo(BlockModelRenderState state, BlockState block, BlockDisplayContext context, CallbackInfo ci) {
		qrx$recording = false;
		// TNT Optimizer's switch, or QRX_ Turbo (block displays: server spawns are built from hundreds of them)
		if (!ON || AB && net.qrxclient.qrx.client.util.PerfAB.offPhase || !(net.qrxclient.qrx.client.modules.performance.TntOptimizerModule.reuseModels()
				|| net.qrxclient.qrx.client.modules.performance.PerformanceBoostModule.turbo)
				|| !com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
			return;
		}
		Object set = modelManager.getBlockModelSet();
		if (set != qrx$modelSet) {
			qrx$memo.clear();
			qrx$entries = 0;
			qrx$modelSet = set;
		}
		IdentityHashMap<BlockDisplayContext, Object[]> byContext = qrx$memo.get(block);
		Object[] m = byContext == null ? null : byContext.get(context);
		if (m == null) {
			qrx$recording = qrx$entries < MAX_ENTRIES;
			return;
		}
		TurboBlockModelStateAccessor a = (TurboBlockModelStateAccessor) state;
		// a recycled display state still has last time's list (clear() only drops the field): fill that one again
		List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> mine = a.qrx$modelParts();
		state.clear();
		@SuppressWarnings("unchecked")
		List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> parts = (List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>) m[0];
		if (parts != null) {
			if (mine instanceof ArrayList) {
				mine.clear();
				mine.addAll(parts);
			} else {
				mine = new ArrayList<>(parts);
			}
			a.qrx$setModelParts(mine);
		}
		a.qrx$setTransformation((org.joml.Matrix4fc) m[1]);
		a.qrx$setRenderType((net.minecraft.client.renderer.rendertype.RenderType) m[2]);
		a.qrx$setSpecialRenderer((net.minecraft.client.renderer.special.SpecialModelRenderer<?>) m[3]);
		a.qrx$setSpecialTransformation((org.joml.Matrix4fc) m[4]);
		state.tintLayers().addAll((it.unimi.dsi.fastutil.ints.IntList) m[5]);
		if (m[7] != null && !qrx$setMesh(state, m[7])) {
			return; // couldn't hand the geometry over: let vanilla build it (never an empty model)
		}
		ci.cancel();
	}

	@Inject(method = "update", at = @At("RETURN"))
	private void qrx$toMemo(BlockModelRenderState state, BlockState block, BlockDisplayContext context, CallbackInfo ci) {
		if (!qrx$recording) {
			return;
		}
		qrx$recording = false;
		// Fabric API keeps emitted geometry in its own mesh field (a new mesh each update, nulled by clear()). A memo of only
		// the vanilla fields replayed an EMPTY model (primed TNT went invisible, 2026-11-15), so the mesh is copied into the
		// memo and handed back on every hit - one copy per block state, shared read-only (nothing writes a mesh after it
		// was filled: update() clears the state first, which only nulls the field).
		Object meshCopy = null;
		if (qrx$fabricMeshInUse(state)) {
			meshCopy = qrx$copyMesh(state);
			if (meshCopy == null) {
				return; // can't copy it: never memoized
			}
		}
		TurboBlockModelStateAccessor a = (TurboBlockModelStateAccessor) state;
		List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> parts = a.qrx$modelParts();
		Object[] m = {parts == null ? null : List.copyOf(parts), a.qrx$transformation(), a.qrx$renderType(), a.qrx$specialRenderer(),
				a.qrx$specialTransformation(), new it.unimi.dsi.fastutil.ints.IntArrayList(state.tintLayers()), null, meshCopy};
		qrx$memo.computeIfAbsent(block, k -> new IdentityHashMap<>()).put(context, m);
		qrx$entries++;
	}

	// A filled copy of the state's Fabric mesh (null when there's nothing to copy or no way to).
	@Unique
	private static Object qrx$copyMesh(BlockModelRenderState state) {
		java.lang.reflect.Field f = qrx$meshField;
		if (f == null) {
			return null;
		}
		try {
			Object mesh = f.get(state);
			if (!(mesh instanceof net.fabricmc.fabric.api.client.renderer.v1.mesh.MeshView view)) {
				return null;
			}
			var copy = net.fabricmc.fabric.api.client.renderer.v1.Renderer.get().mutableMesh();
			view.outputTo(copy.emitter());
			if (copy.size() != view.size() || !f.getType().isInstance(copy)) {
				return null;
			}
			// shared by every block of this kind and never written again: Fabric's per-draw copy of it is made only once
			Object once = new net.qrxclient.qrx.client.util.FrozenMesh(copy);
			return f.getType().isInstance(once) ? once : copy;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}

	@Unique
	private static boolean qrx$setMesh(BlockModelRenderState state, Object mesh) {
		java.lang.reflect.Field f = qrx$meshField;
		if (f == null) {
			return false;
		}
		try {
			f.set(state, mesh);
			return true;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return false;
		}
	}

	@Unique
	private static java.lang.reflect.Field qrx$meshField;
	@Unique
	private static boolean qrx$meshLookedUp;

	// True when Fabric's mixin-added mesh field holds quads - or when it can't be checked at all: Fabric API is always
	// loaded, so a missing/renamed field means "unknown", and an unknown result must never be memoized (invisible TNT).
	@Unique
	private static boolean qrx$fabricMeshInUse(BlockModelRenderState state) {
		if (!qrx$meshLookedUp) {
			qrx$meshLookedUp = true;
			try {
				for (java.lang.reflect.Field f : BlockModelRenderState.class.getDeclaredFields()) {
					if (net.fabricmc.fabric.api.client.renderer.v1.mesh.MeshView.class.isAssignableFrom(f.getType())) {
						f.setAccessible(true);
						qrx$meshField = f;
						break;
					}
				}
			} catch (RuntimeException e) {
				qrx$meshField = null;
			}
		}
		java.lang.reflect.Field f = qrx$meshField;
		if (f == null) {
			return true;
		}
		try {
			Object mesh = f.get(state);
			return mesh != null && ((net.fabricmc.fabric.api.client.renderer.v1.mesh.MeshView) mesh).size() > 0;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return true;
		}
	}
}
*///?} else {
@Mixin(targets = "net.minecraft.client.MinecraftClient")
public abstract class TurboBlockModelCacheMixin {
	// 26.1+ only.
}
//?}
