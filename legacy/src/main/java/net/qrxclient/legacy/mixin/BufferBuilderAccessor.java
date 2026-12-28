package net.qrxclient.legacy.mixin;

import net.minecraft.client.render.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.nio.IntBuffer;

/** Lets {@link net.qrxclient.legacy.ui.Verts} append whole runs of vertices in one copy. */
@Mixin(BufferBuilder.class)
public interface BufferBuilderAccessor {

	@Accessor("intBuffer")
	IntBuffer qrx$intBuffer();

	@Accessor("vertexCount")
	int qrx$vertexCount();

	@Accessor("vertexCount")
	void qrx$setVertexCount(int count);

	@Invoker("grow")
	void qrx$grow(int ints);
}
