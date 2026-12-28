package net.qrxclient.qrx.client.mixin;

import net.qrxclient.qrx.client.modules.performance.DistantDetailModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Distant Detail with Sodium: tells the module which section a chunk-builder thread is meshing, so the block-state and
 * lighting hooks know whether it is a far one. The task's section field is "render" up to Sodium 0.8 and "section" from
 * 0.9, so it is found once by type name (no Sodium classes needed to compile; same code for every Sodium version).
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public abstract class DistantDetailSodiumTaskMixin {

	@Unique
	private static java.lang.invoke.MethodHandle qrx$section;
	@Unique
	private static java.lang.invoke.MethodHandle qrx$x;
	@Unique
	private static java.lang.invoke.MethodHandle qrx$y;
	@Unique
	private static java.lang.invoke.MethodHandle qrx$z;
	@Unique
	private static boolean qrx$failed;

	@Inject(method = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;",
			at = @At("HEAD"), remap = false, require = 0)
	private void qrx$begin(CallbackInfoReturnable<Object> cir) {
		if (!DistantDetailModule.terrainOn() || qrx$failed) {
			DistantDetailModule.endSection();
			return;
		}
		try {
			if (qrx$section == null) {
				qrx$resolve();
			}
			Object section = qrx$section.invoke((Object) this);
			DistantDetailModule.beginSection((int) qrx$x.invoke(section), (int) qrx$y.invoke(section), (int) qrx$z.invoke(section));
		} catch (Throwable e) {
			qrx$failed = true;
			DistantDetailModule.endSection();
			net.qrxclient.qrx.QrxClient.LOGGER.warn("Distant Detail: Sodium's section could not be read - far terrain stays as it is", e);
		}
	}

	@Inject(method = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;",
			at = @At("RETURN"), remap = false, require = 0)
	private void qrx$end(CallbackInfoReturnable<Object> cir) {
		DistantDetailModule.endSection(cir.getReturnValue() != null); // null: cancelled, the old mesh stays
	}

	@Unique
	private static synchronized void qrx$resolve() throws ReflectiveOperationException {
		if (qrx$section != null) {
			return;
		}
		Class<?> task = Class.forName("net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderTask");
		Class<?> renderSection = Class.forName("net.caffeinemc.mods.sodium.client.render.chunk.RenderSection");
		java.lang.reflect.Field field = null;
		for (java.lang.reflect.Field f : task.getDeclaredFields()) {
			if (f.getType() == renderSection) {
				field = f;
			}
		}
		if (field == null) {
			throw new NoSuchFieldException("RenderSection field of ChunkBuilderTask");
		}
		field.setAccessible(true);
		var lookup = java.lang.invoke.MethodHandles.lookup();
		var asInt = java.lang.invoke.MethodType.methodType(int.class, Object.class);
		qrx$x = lookup.unreflect(renderSection.getMethod("getChunkX")).asType(asInt);
		qrx$y = lookup.unreflect(renderSection.getMethod("getChunkY")).asType(asInt);
		qrx$z = lookup.unreflect(renderSection.getMethod("getChunkZ")).asType(asInt);
		qrx$section = lookup.unreflectGetter(field).asType(java.lang.invoke.MethodType.methodType(Object.class, Object.class));
	}
}
