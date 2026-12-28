package gtnharch.client;

import com.mojang.blaze3d.platform.NativeImage;
import gtnharch.ArchConfig;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shader packs give coloured light only to the blocks on their own list; a lamp from a mod that is not on it lights
 * up in the pack's plain default colour. When a pack's list is put in place, every full-block lamp that is missing
 * from it (a full block that gives light as it comes) is added with the id of a listed lamp of the same kind whose
 * texture colour is closest to its own (by default only a lamp of the same mod), so it casts about its own colour. A
 * lamp whose texture runs through many colours comes out near white, since a pack knows one fixed colour per block.
 * A lamp that is still missing after that and sits in a shape is passed as the closest listed lamp of any mod, see
 * {@link #known}.
 * <p>The same file in every version; only NativeImage's pixel getter has two names.
 */
public final class UnlistedLights {
   private static final Logger LOG = LoggerFactory.getLogger("gtnh_arch");
   private static final boolean TEST = System.getenv("GTNH_ARCH_LIGHTTEST") != null;
   /** the lamps the loaded pack lists itself */
   private static volatile List<Known> listed = List.of();
   private static final Map<BlockState, BlockState> TWINS = new ConcurrentHashMap<>();

   private UnlistedLights() {
   }

   private record Known(int id, float[] colour, BlockState state, String namespace) {
   }

   /** the pack's list is about to be used: adds the lamps it misses */
   public static void fill(Object2IntMap<BlockState> ids) {
      listed = List.of();
      TWINS.clear();
      try {
         ArchConfig.refresh();
         if (ids == null || ids.isEmpty()) {
            return;
         }
         forget(ids);
         String mode = ArchConfig.MATCH_LIGHTS.get();
         if (!"same_mod".equals(mode) && !"any".equals(mode)) {
            return;
         }
         Map<Block, Known> known = new HashMap<>();
         for (Object2IntMap.Entry<BlockState> e : ids.object2IntEntrySet()) {
            BlockState state = e.getKey();
            if (state.getLightEmission() >= 8 && !known.containsKey(state.getBlock()) && lamp(state.getBlock(), null)) {
               float[] c = colour(state);
               if (c != null) {
                  known.put(state.getBlock(), new Known(e.getIntValue(), c, state, namespace(state.getBlock())));
               }
            }
         }
         listed = List.copyOf(known.values());
         if (known.isEmpty()) {
            return;
         }
         List<? extends String> skip = ArchConfig.EMISSION_SKIP.get();
         Map<BlockState, Integer> add = new HashMap<>();
         int blocks = 0;
         for (Block block : BuiltInRegistries.BLOCK) {
            String namespace = namespace(block);
            if (skip.contains(namespace) || "gtnh_arch".equals(namespace) || !lamp(block, ids)) {
               continue;
            }
            float[] c = colour(block.defaultBlockState());
            Known best = c == null ? null : closest(c, namespace, "any".equals(mode));
            if (best != null) {
               blocks++;
               test(block.defaultBlockState(), c, best);
               for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                  if (state.getLightEmission() >= 8) {
                     add.put(state, best.id);
                  }
               }
            }
         }
         for (Map.Entry<BlockState, Integer> e : add.entrySet()) {
            ids.put(e.getKey(), e.getValue().intValue());
         }
         if (blocks > 0) {
            LOG.info("Shader pack lists {} lights; {} lamps it does not list now cast the colour of their closest listed twin", known.size(), blocks);
         }
      } catch (Throwable t) {
         LOG.warn("Unlisted lights: left as they are ({})", t.toString());
      }
   }

   /**
    * The block a shape's light is passed to the pack as: the lamp itself when the pack has an id for it, else the listed
    * lamp of any mod whose colour is closest (with matching switched off: a sea lantern, which every pack knows).
    */
   public static BlockState known(Map<?, ?> ids, BlockState lamp) {
      if (lamp == null || ids.containsKey(lamp)) {
         return lamp;
      }
      BlockState twin = TWINS.get(lamp);
      if (twin == null) {
         float[] c = listed.isEmpty() ? null : colour(lamp);
         Known best = c == null ? null : closest(c, namespace(lamp.getBlock()), true);
         BlockState lantern = Blocks.SEA_LANTERN.defaultBlockState();
         twin = best != null ? best.state : ids.containsKey(lantern) ? lantern : lamp;
         if (TWINS.putIfAbsent(lamp, twin) == null && best != null) {
            test(lamp, c, best);
         }
      }
      return ids.containsKey(twin) ? twin : lamp;
   }

   private static Known closest(float[] c, String namespace, boolean any) {
      Known best = null;
      double bestD = Double.MAX_VALUE;
      for (Known k : listed) {
         double d = Math.sqrt(sq(c[0] - k.colour[0]) + sq(c[1] - k.colour[1]) + sq(c[2] - k.colour[2]));
         // a light of the same mod is the likelier twin (the listed cyberlights for an unlisted one)
         if (!k.namespace.equals(namespace)) {
            if (!any) {
               continue;
            }
            d += 0.12;
         }
         if (d < bestD) {
            bestD = d;
            best = k;
         }
      }
      return best;
   }

   /** dev only: GTNH_ARCH_UNLIST takes blocks off the pack's list, so vanilla lamps can stand for unlisted ones */
   private static void forget(Object2IntMap<BlockState> ids) {
      String env = System.getenv("GTNH_ARCH_UNLIST");
      if (env != null) {
         List<String> names = List.of(env.split(","));
         for (BlockState s : new ArrayList<>(ids.keySet())) {
            if (names.contains(BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString())) {
               ids.removeInt(s);
            }
         }
      }
   }

   private static void test(BlockState lamp, float[] c, Known best) {
      if (TEST) {
         LOG.info("[lighttest] {} ({},{},{}) -> {} id {}", lamp, c[0], c[1], c[2], best.state, best.id);
      }
   }

   private static String namespace(Block block) {
      return BuiltInRegistries.BLOCK.getKey(block).getNamespace();
   }

   /** a full block that gives light of 8 or more as it comes; with ids: and none of whose states the pack lists */
   private static boolean lamp(Block block, Object2IntMap<BlockState> ids) {
      List<BlockState> states = block.getStateDefinition().getPossibleStates();
      if (states.isEmpty() || states.size() > 256) {
         return false;
      }
      // a lamp is lit as it comes (its default state); a block that only lights up when working is not one
      if (block.defaultBlockState().getLightEmission() < 8) {
         return false;
      }
      if (ids != null) {
         for (BlockState state : states) {
            if (ids.containsKey(state)) {
               return false;
            }
         }
      }
      return Block.isShapeFullBlock(block.defaultBlockState().getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
   }

   private static double sq(double v) {
      return v * v;
   }

   /** the colour of a block's texture, brightness taken out (largest channel = 1): mean of its lit pixels over all frames */
   private static float[] colour(BlockState state) {
      try {
         SpriteContents contents = ShapeModels.mat(state).sprite().contents();
         var name = contents.name();
         var file = Minecraft.getInstance().getResourceManager().getResource(name.withPath("textures/" + name.getPath() + ".png"));
         if (file.isEmpty()) {
            return null;
         }
         try (InputStream in = file.get().open(); NativeImage image = NativeImage.read(in)) {
            int w = image.getWidth(), h = Math.min(contents.height(), image.getHeight());
            int frames = Math.max(1, Math.min(32, image.getHeight() / h));
            double r = 0.0, g = 0.0, b = 0.0;
            for (int frame = 0; frame < frames; frame++) {
               double fr = 0.0, fg = 0.0, fb = 0.0, ar = 0.0, ag = 0.0, ab = 0.0;
               int n = 0, all = 0;
               for (int y = frame * h; y < (frame + 1) * h; y++) {
                  for (int x = 0; x < w; x++) {
                     int c = image.getPixelRGBA(x, y); // ABGR
                     if ((c >>> 24) == 0) {
                        continue;
                     }
                     int pr = c & 255, pg = c >> 8 & 255, pb = c >> 16 & 255;
                     ar += pr;
                     ag += pg;
                     ab += pb;
                     all++;
                     if (Math.max(pr, Math.max(pg, pb)) >= 70) {
                        fr += pr;
                        fg += pg;
                        fb += pb;
                        n++;
                     }
                  }
               }
               if (n == 0) {
                  fr = ar;
                  fg = ag;
                  fb = ab;
                  n = all;
               }
               if (n > 0) {
                  r += fr / n;
                  g += fg / n;
                  b += fb / n;
               }
            }
            double max = Math.max(r, Math.max(g, b));
            return max <= 0.0 ? null : new float[]{(float) (r / max), (float) (g / max), (float) (b / max)};
         }
      } catch (Throwable t) {
         return null;
      }
   }
}
