package gtnharch.client;

import gtnharch.ArchConfig;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.LoggerFactory;

/**
 * Shader packs (Iris) decide what glows and what colour of light a block casts from the block id Iris writes into
 * every vertex of the block. For a shape that id was gtnh_arch:shape, which no pack lists, so a glowing shape or detail
 * block cast plain warm light while the full lamp next to it cast its own colour. Sodium's BlockRenderer handles one
 * face at a time (processQuad); before each face of a shape this sets the id Iris will write:
 * <ul>
 * <li>glow on, a glowing face: the light material (the closest listed lamp when the pack has no id for it),
 * with its light value;</li>
 * <li>glow on, a plain face: no id at all (-1). One block keeps one entry in the pack's light map and every face writes
 * it in no fixed order, so plain faces that said "ordinary block" would make the light flicker;</li>
 * <li>glow off: the plain material with light 0, so the shape is shaded like full blocks of that material.</li>
 * </ul>
 * After the face Iris's own values come back. Same rules as 1.20.1's OculusCompat. Without Iris and Sodium nothing
 * happens; when Iris changes its fields this gives up once and logs it.
 */
public final class IrisIds {
   private static final class Saved {
      boolean set;
      int blockId;
      byte light;
   }

   private static final ThreadLocal<Saved> SAVED = ThreadLocal.withInitial(Saved::new);
   private static volatile boolean broken;
   private static volatile Class<?> rendererClass;
   private static volatile Field state, pos, level, blockId, light, buffers;
   /** older Iris (1.8.8, the last stable one on Fabric 1.21.1) keeps the block's id in the chunk buffers: id only */
   private static volatile Method override, restore;
   private static volatile MethodHandle lightmap, emissive;
   private static volatile Object settings;
   private static volatile Method ids;
   private static volatile boolean announced;

   private IrisIds() {
   }

   /** before Sodium writes one face of a block */
   public static void before(Object renderer, Object quad) {
      if (broken || quad == null) {
         return;
      }
      try {
         if (rendererClass != renderer.getClass() && !find(renderer.getClass(), quad)) {
            return;
         }
         if (!(state.get(renderer) instanceof BlockState st) || !(st.getBlock() instanceof ShapeBlock)) {
            return;
         }
         Map<?, ?> map = packIds();
         if (map == null) {
            return;
         }
         if (!(level.get(renderer) instanceof BlockAndTintGetter lv) || !(pos.get(renderer) instanceof BlockPos p)
               || !(lv.getBlockEntity(p) instanceof ShapeBE be)) {
            return;
         }
         ShapeData d = be.data();
         if (d == null) {
            return;
         }
         int id;
         int lit;
         if (st.getValue(ShapeBlock.GLOW)) {
            BlockState glow = glowMaterial(d);
            boolean bright = glow != null && glow.getLightEmission() > 0;
            boolean glowingFace = bright && (emissive != null && (boolean) emissive.invokeExact(quad) || (int) lightmap.invokeExact(quad, 0) != 0);
            if (glowingFace && ArchConfig.SHADER_LIGHT.get()) {
               BlockState known = UnlistedLights.known(map, glow);
               id = idOf(map, known);
               lit = glow.getLightEmission();
            } else if (bright) {
               id = -1;
               lit = 0;
            } else {
               id = idOf(map, ShapeBlock.plainMaterial(d.base(), d.sec()));
               lit = 0;
            }
         } else {
            BlockState plain = ShapeBlock.plainMaterial(d.base(), d.sec());
            if (plain == null || plain.getLightEmission() > 0) {
               return;
            }
            id = idOf(map, plain);
            lit = 0;
         }
         Saved s = SAVED.get();
         if (blockId != null) {
            s.blockId = blockId.getInt(renderer);
            s.light = light.getByte(renderer);
            blockId.setInt(renderer, id);
            light.setByte(renderer, (byte) Math.max(0, Math.min(15, lit)));
         } else {
            Object b = buffers.get(renderer);
            if (!override.getDeclaringClass().isInstance(b)) {
               return;
            }
            override.invoke(b, id);
         }
         s.set = true;
         if (!announced) {
            announced = true;
            LoggerFactory.getLogger("gtnh_arch").info("Shapes pass their materials to Iris (light pieces cast their lamp's light in shader packs)");
         }
      } catch (Throwable t) {
         giveUp(t);
      }
   }

   /** after the face: Iris's own values for the block come back */
   public static void after(Object renderer) {
      Saved s = SAVED.get();
      if (!s.set) {
         return;
      }
      s.set = false;
      try {
         if (blockId != null) {
            blockId.setInt(renderer, s.blockId);
            light.setByte(renderer, s.light);
         } else {
            restore.invoke(buffers.get(renderer));
         }
      } catch (Throwable t) {
         giveUp(t);
      }
   }

   /** the material that gives the light: base or secondary, else a light face panel */
   static BlockState glowMaterial(ShapeData d) {
      BlockState glow = ShapeBlock.glowMaterial(d.base(), d.sec());
      if ((glow == null || glow.getLightEmission() == 0) && d.panels() != null && d.panels().light() != null) {
         glow = d.panels().light();
      }
      return glow;
   }

   private static int idOf(Map<?, ?> map, BlockState s) {
      return s != null && map.get(s) instanceof Integer i ? i : -1;
   }

   /** the loaded pack's block state ids, or null without a pack */
   private static Map<?, ?> packIds() throws ReflectiveOperationException {
      if (ids == null) {
         Class<?> c = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
         settings = c.getField("INSTANCE").get(null);
         ids = c.getMethod("getBlockStateIds");
      }
      return ids.invoke(settings) instanceof Map<?, ?> m && !m.isEmpty() ? m : null;
   }

   private static boolean find(Class<?> c, Object quad) throws ReflectiveOperationException {
      Field st = null, ps = null, lv = null, id = null, li = null, bf = null;
      for (Class<?> k = c; k != null; k = k.getSuperclass()) {
         for (Field f : k.getDeclaredFields()) {
            String n = f.getName();
            if (st == null && f.getType() == BlockState.class && n.equals("state")) {
               st = f;
            } else if (ps == null && f.getType() == BlockPos.class && n.equals("pos")) {
               ps = f;
            } else if (lv == null && f.getType() == BlockAndTintGetter.class && n.equals("level")) {
               lv = f;
            } else if (id == null && f.getType() == int.class && n.endsWith("blockId")) {
               id = f;
            } else if (li == null && f.getType() == byte.class && n.endsWith("lightEmission")) {
               li = f;
            } else if (bf == null && n.equals("buffers")) {
               bf = f;
            }
         }
      }
      if (st == null || ps == null || lv == null) {
         throw new NoSuchFieldException("Sodium's block state, position or level");
      }
      Method ov = null, re = null;
      if (id == null || li == null) {
         id = li = null;
         try {
            Class<?> old = Class.forName("net.irisshaders.iris.vertices.BlockSensitiveBufferBuilder");
            ov = old.getMethod("overrideBlock", int.class);
            re = old.getMethod("restoreBlock");
         } catch (ClassNotFoundException | NoSuchMethodException e) {
            ov = null;
         }
         if (ov == null || bf == null) {
            // Sodium without Iris (or an Iris that keeps these elsewhere): nothing to tag
            broken = true;
            return false;
         }
         bf.setAccessible(true);
      }
      for (Field f : new Field[]{st, ps, lv, id, li}) {
         if (f != null) {
            f.setAccessible(true);
         }
      }
      MethodHandle lm = null, em = null;
      for (Class<?> k = quad.getClass(); k != null; k = k.getSuperclass()) {
         for (Method m : k.getDeclaredMethods()) {
            if (em == null && m.getName().equals("emissive") && m.getReturnType() == boolean.class && m.getParameterCount() == 0) {
               // Sodium 0.9: faces of a block that gives off light carry this flag
               m.setAccessible(true);
               em = MethodHandles.lookup().unreflect(m).asType(MethodType.methodType(boolean.class, Object.class));
            }
            if (lm != null) {
               continue;
            }
            if ((m.getName().equals("lightmap") || m.getName().equals("getLight") || m.getName().equals("sodium$getLight")) && m.getReturnType() == int.class && m.getParameterCount() == 1 && m.getParameterTypes()[0] == int.class) {
               m.setAccessible(true);
               lm = MethodHandles.lookup().unreflect(m).asType(MethodType.methodType(int.class, Object.class, int.class));
            }
         }
      }
      if (lm == null) {
         throw new NoSuchMethodException("the light of Sodium's face");
      }
      state = st;
      pos = ps;
      level = lv;
      blockId = id;
      light = li;
      buffers = bf;
      override = ov;
      restore = re;
      lightmap = lm;
      emissive = em;
      rendererClass = c;
      return true;
   }

   private static void giveUp(Throwable t) {
      if (!broken) {
         broken = true;
         LoggerFactory.getLogger("gtnh_arch").warn("Could not pass shape materials to Iris; shapes cast plain light in shader packs", t);
      }
   }
}
