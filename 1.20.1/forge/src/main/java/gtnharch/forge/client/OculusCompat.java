package gtnharch.forge.client;

import java.lang.reflect.Method;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shaders (Oculus / Iris) decide what glows from the block id and light value Oculus attaches to each block's
 * vertices. For a shape that was gtnh_arch:shape for every face, so the light pieces of a shape did not glow in shader
 * packs. EmbeddiumBlockRendererMixin keeps the chunk build buffers of the block being rendered; EmbeddiumHook draws a
 * shape in two parts and calls tag() before each: the plain faces as their material with light 0, the glowing faces as
 * the light block they are made of. Only the light pieces glow; the rest of the shape stays as it is.
 * Without Oculus or Embeddium nothing happens.
 */
public final class OculusCompat {
    public static final ThreadLocal<Object> BUFFERS = new ThreadLocal<>();
    private static volatile boolean tried;
    private static volatile Method setMaterialId;
    private static volatile boolean announced;
    private static volatile boolean idsTried;
    private static volatile Object settings;
    private static volatile Method getIds;

    private OculusCompat() {
    }

    /** true when Oculus is there and the current block's buffers take a material */
    public static boolean available() {
        Object buffers = BUFFERS.get();
        if (buffers == null) return false;
        if (!tried) {
            tried = true;
            try {
                Class<?> ext = Class.forName("net.irisshaders.iris.compat.sodium.impl.block_context.ChunkBuildBuffersExt");
                setMaterialId = ext.getMethod("iris$setMaterialId", BlockState.class, short.class, byte.class);
            } catch (Throwable t) {
                setMaterialId = null;
            }
        }
        Method m = setMaterialId;
        return m != null && m.getDeclaringClass().isInstance(buffers);
    }

    /**
     * A light block the loaded shader pack has no entry for (most modded lights) would not glow: for the glowing
     * faces, the closest listed lamp takes its place.
     */
    private static BlockState known(BlockState material) {
        try {
            if (!idsTried) {
                idsTried = true;
                Class<?> c = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
                settings = c.getField("INSTANCE").get(null);
                getIds = c.getMethod("getBlockStateIds");
            }
            if (getIds == null) return material;
            Object ids = getIds.invoke(settings);
            if (ids instanceof java.util.Map<?, ?> map && !map.isEmpty()) {
                return gtnharch.client.UnlistedLights.known(map, material);
            }
        } catch (Throwable t) {
            getIds = null;
        }
        return material;
    }

    /**
     * The faces that follow are no block the shader pack knows (our own block, which no pack lists). Packs skip such
     * faces when they note what each block is, so they cannot overwrite what the block's light faces say.
     */
    public static void tagUnknown() {
        if (!available()) return;
        try {
            setMaterialId.invoke(BUFFERS.get(), gtnharch.GtnhArch.SHAPE.get().defaultBlockState(), (short) -1, (byte) 0);
        } catch (Throwable t) {
            setMaterialId = null;
        }
    }

    public static void tag(BlockState material, int light) {
        if (material == null || !available()) return;
        if (light > 0) material = known(material);
        try {
            setMaterialId.invoke(BUFFERS.get(), material, (short) -1, (byte) Math.max(0, Math.min(15, light)));
            if (!announced) {
                announced = true;
                org.slf4j.LoggerFactory.getLogger("gtnh_arch").info("Shapes pass their materials to Oculus (light pieces glow in shader packs, the rest does not)");
            }
        } catch (Throwable t) {
            setMaterialId = null;
        }
    }
}
