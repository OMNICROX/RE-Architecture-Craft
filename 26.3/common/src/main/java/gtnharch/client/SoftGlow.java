package gtnharch.client;

import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A shape of stone with its glow brushed on is a light for everything around it, but it is still stone: lit by its own light
 * at full strength it looked like a lamp itself. Its own faces therefore take that light as if it came from a lamp a few
 * blocks away. Other lights near it light it like any other block.
 */
public final class SoftGlow {
   /** no limit: the highest block light a vertex can have */
   public static final int NONE = 240;
   private static final int OWN = 12;

   private SoftGlow() {
   }

   /** whether this is a shape that gives light without being made of a light material */
   public static boolean soft(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      return state.getBlock() instanceof ShapeBlock && state.getValue(ShapeBlock.GLOW)
         && level.getBlockEntity(pos) instanceof ShapeBE be && be.data() != null && !ShapeBlock.hasLight(be.data());
   }

   /**
    * The highest block light (in 1/16) the faces of the block at pos may show. Its own light is 15 - distance around it, so
    * wherever it is brighter than that another light is near, and what that one gives the block is known too.
    */
   public static int limit(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      if (!soft(level, pos, state)) {
         return NONE;
      }
      int best = OWN;
      BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
      for (int x = -2; x <= 2; x++) {
         for (int y = -2; y <= 2; y++) {
            for (int z = -2; z <= 2; z++) {
               int d = Math.abs(x) + Math.abs(y) + Math.abs(z);
               if (d == 0 || d > 2) {
                  continue;
               }
               int light = level.getBrightness(LightLayer.BLOCK, p.setWithOffset(pos, x, y, z));
               if (light > 15 - d && light - d > best && !soft(level, p, level.getBlockState(p))) {
                  best = light - d;
               }
            }
         }
      }
      return best << 4;
   }

   private static final ThreadLocal<int[]> CURRENT = ThreadLocal.withInitial(() -> new int[]{NONE});

   /** the limit for the faces this thread draws next; the mixins in mixin/glow hold the renderer's light to it */
   public static void begin(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      CURRENT.get()[0] = limit(level, pos, state);
   }

   public static void end() {
      CURRENT.get()[0] = NONE;
   }

   public static int current() {
      return CURRENT.get()[0];
   }

   private static final ThreadLocal<Object[]> LAST = ThreadLocal.withInitial(() -> new Object[3]);

   /** the limit of a block that is drawn face by face */
   public static int at(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      if (!(state.getBlock() instanceof ShapeBlock)) {
         return NONE;
      }
      if (level instanceof net.minecraft.world.level.LevelReader) {
         return limit(level, pos, state);
      }
      // a copy of the world made for building one piece of terrain: nothing in it changes
      Object[] last = LAST.get();
      if (!(last[0] instanceof java.lang.ref.WeakReference<?> r) || r.get() != level || !pos.equals(last[1])) {
         last[2] = limit(level, pos, state);
         last[1] = pos.immutable();
         last[0] = new java.lang.ref.WeakReference<>(level);
      }
      return (Integer) last[2];
   }

   private static volatile java.lang.reflect.Field lightData, lightmap;

   /** Sodium has just lit a face: the four light values are in its quadLightData.lm */
   public static void sodium(Object context) {
      int limit = current();
      if (limit >= NONE) {
         return;
      }
      try {
         if (lightmap == null) {
            Class<?> c = context.getClass();
            while (lightData == null && c != null) {
               for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                  if (f.getName().equals("quadLightData")) {
                     f.setAccessible(true);
                     lightData = f;
                  }
               }
               c = c.getSuperclass();
            }
            java.lang.reflect.Field lm = lightData.getType().getDeclaredField("lm");
            lm.setAccessible(true);
            lightmap = lm;
         }
         int[] light = (int[]) lightmap.get(lightData.get(context));
         for (int i = 0; i < light.length; i++) {
            light[i] = apply(light[i], limit);
         }
      } catch (ReflectiveOperationException | RuntimeException e) {
         // another Sodium: the shape is only brighter than it should be
      }
   }

   /** a packed light value with its block light at most the limit */
   public static int apply(int light, int limit) {
      return (light & 0xFFFF) > limit ? light & 0xFFFF0000 | limit : light;
   }
}
