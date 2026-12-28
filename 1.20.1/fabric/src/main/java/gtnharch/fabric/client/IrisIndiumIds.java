package gtnharch.fabric.client;

import gtnharch.ArchConfig;
import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.LoggerFactory;

/**
 * Fabric 1.20.1 with Sodium + Indium + Iris: Iris notes one block id per block in Sodium's chunk buffers, and for a shape
 * that is gtnh_arch:shape, which no shader pack lists, so a lamp cut into a shape or put in a detail block cast plain
 * light. Indium writes one face at a time (bufferQuad); before each face of a shape this tells Iris the face's material,
 * by the same rules as Forge's OculusCompat: glow on, a glowing face = the lamp (a sea lantern stand-in when the pack
 * has no id for it) with its light; glow on, a plain face = no block (one block keeps one light entry and plain faces
 * that disagree would make it flicker); glow off = the plain material with light 0. After the face Iris's own values
 * for the block come back. Nothing happens without all three mods.
 */
public final class IrisIndiumIds {
   private static final ThreadLocal<Boolean> SET = ThreadLocal.withInitial(() -> false);
   private static volatile boolean broken;
   private static volatile Class<?> contextClass;
   private static volatile Field info, buffers, state, pos, view;
   private static volatile Method setMaterialId;
   private static volatile Object settings;
   private static volatile Method ids;
   private static volatile boolean announced;

   private IrisIndiumIds() {
   }

   public static void before(Object context, Object quad) {
      if (broken || !(quad instanceof QuadView q)) {
         return;
      }
      try {
         if (contextClass != context.getClass() && !find(context.getClass())) {
            return;
         }
         Object bi = info.get(context);
         if (bi == null || !(state.get(bi) instanceof BlockState st) || !(st.getBlock() instanceof ShapeBlock)) {
            return;
         }
         Map<?, ?> map = packIds();
         Object b = buffers.get(context);
         if (map == null || b == null || !setMaterialId.getDeclaringClass().isInstance(b)) {
            return;
         }
         if (!(view.get(bi) instanceof BlockAndTintGetter lv) || !(pos.get(bi) instanceof BlockPos p) || !(lv.getBlockEntity(p) instanceof ShapeBE be)) {
            return;
         }
         ShapeData d = be.data();
         if (d == null) {
            return;
         }
         BlockState material;
         int lit = 0;
         if (st.getValue(ShapeBlock.GLOW)) {
            BlockState glow = ShapeBlock.glowMaterial(d.base(), d.sec());
            if ((glow == null || glow.getLightEmission() == 0) && d.panels() != null && d.panels().light() != null) {
               glow = d.panels().light();
            }
            boolean bright = glow != null && glow.getLightEmission() > 0;
            if (bright && q.material().emissive() && ArchConfig.SHADER_LIGHT.get()) {
               material = gtnharch.client.UnlistedLights.known(map, glow);
               lit = glow.getLightEmission();
            } else if (bright) {
               material = GtnhArch.SHAPE.get().defaultBlockState();
            } else {
               material = ShapeBlock.plainMaterial(d.base(), d.sec());
            }
         } else {
            material = ShapeBlock.plainMaterial(d.base(), d.sec());
            if (material == null || material.getLightEmission() > 0) {
               return;
            }
         }
         if (material == null) {
            return;
         }
         setMaterialId.invoke(b, material, (short) -1, (byte) lit);
         SET.set(true);
         if (!announced) {
            announced = true;
            LoggerFactory.getLogger("gtnh_arch").info("Shapes pass their materials to Iris (light pieces cast their lamp's light in shader packs)");
         }
      } catch (Throwable t) {
         giveUp(t);
      }
   }

   public static void after(Object context) {
      if (!SET.get()) {
         return;
      }
      SET.set(false);
      try {
         Object bi = info.get(context);
         if (state.get(bi) instanceof BlockState st) {
            setMaterialId.invoke(buffers.get(context), st, (short) -1, (byte) st.getLightEmission());
         }
      } catch (Throwable t) {
         giveUp(t);
      }
   }

   private static Map<?, ?> packIds() throws ReflectiveOperationException {
      if (ids == null) {
         Class<?> c = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
         settings = c.getField("INSTANCE").get(null);
         ids = c.getMethod("getBlockStateIds");
      }
      return ids.invoke(settings) instanceof Map<?, ?> m && !m.isEmpty() ? m : null;
   }

   private static boolean find(Class<?> c) throws ReflectiveOperationException {
      Method set;
      try {
         set = Class.forName("net.irisshaders.iris.compat.sodium.impl.block_context.ChunkBuildBuffersExt")
            .getMethod("iris$setMaterialId", BlockState.class, short.class, byte.class);
      } catch (ClassNotFoundException | NoSuchMethodException e) {
         broken = true;
         return false;
      }
      Field in = null, bf = null;
      for (Class<?> k = c; k != null; k = k.getSuperclass()) {
         for (Field f : k.getDeclaredFields()) {
            if (in == null && f.getName().equals("blockInfo")) {
               in = f;
            } else if (bf == null && f.getName().equals("buffers")) {
               bf = f;
            }
         }
      }
      if (in == null || bf == null) {
         throw new NoSuchFieldException("Indium's blockInfo or buffers");
      }
      Class<?> ic = in.getType();
      Field st = ic.getField("blockState"), ps = ic.getField("blockPos"), vw = ic.getField("blockView");
      in.setAccessible(true);
      bf.setAccessible(true);
      info = in;
      buffers = bf;
      state = st;
      pos = ps;
      view = vw;
      setMaterialId = set;
      contextClass = c;
      return true;
   }

   private static void giveUp(Throwable t) {
      if (!broken) {
         broken = true;
         LoggerFactory.getLogger("gtnh_arch").warn("Could not pass shape materials to Iris; shapes cast plain light in shader packs", t);
      }
   }
}
