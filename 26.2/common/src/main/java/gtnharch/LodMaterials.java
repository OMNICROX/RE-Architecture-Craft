package gtnharch;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The material of every loaded shape, by level and position, readable from any thread. Far-distance renderers
 * (Distant Horizons, Voxy...) only see the shape block itself; they ask here what to draw in its place.
 */
public final class LodMaterials {
   /** level, chunk ({@link #chunk}), position: by chunk, because a city has hundreds of thousands of shapes */
   private static final Map<Level, Map<Long, Map<Long, BlockState>>> BY_LEVEL = Collections.synchronizedMap(new WeakHashMap<>());

   /**
    * Shapes that were just unloaded. A far-distance renderer works on a chunk a moment after the game has saved it, when
    * its block entities may be gone already. Kept for a while, the oldest half goes first.
    */
   private static final Map<Level, Gone[]> GONE = Collections.synchronizedMap(new WeakHashMap<>());
   private static final long KEEP_MS = 30000L;

   /** two generations of them, so that nothing has to be searched for what is out of date */
   private static final class Gone {
      final long since = System.currentTimeMillis();
      final Map<Long, BlockState> at = new ConcurrentHashMap<>();
   }

   private LodMaterials() {
   }

   /** call when a shape block entity is placed in a level, loaded or its data changes */
   public static void update(ShapeBE be) {
      Level level = be.getLevel();
      if (level == null) {
         return;
      }
      ShapeData d = be.data();
      if (d == null || d.base() == null) {
         remove(be);
         return;
      }
      long pos = be.getBlockPos().asLong();
      BY_LEVEL.computeIfAbsent(level, l -> new ConcurrentHashMap<>()).compute(chunk(pos), (k, m) -> {
         Map<Long, BlockState> in = m == null ? new ConcurrentHashMap<>() : m;
         in.put(pos, d.base());
         return in;
      });
   }

   private static long chunk(long pos) {
      return (long) (BlockPos.getX(pos) >> 4) << 32 | (BlockPos.getZ(pos) >> 4) & 0xFFFFFFFFL;
   }

   public static void remove(ShapeBE be) {
      Level level = be.getLevel();
      if (level != null) {
         Map<Long, Map<Long, BlockState>> m = BY_LEVEL.get(level);
         if (m == null) {
            return;
         }
         long pos = be.getBlockPos().asLong();
         m.computeIfPresent(chunk(pos), (k, in) -> {
            BlockState was = in.remove(pos);
            if (was != null) {
               gone(level, pos, was);
            }
            return in.isEmpty() ? null : in;
         });
      }
   }

   private static void gone(Level level, long pos, BlockState was) {
      synchronized (GONE) {
         Gone[] g = GONE.computeIfAbsent(level, l -> new Gone[]{new Gone(), new Gone()});
         if (System.currentTimeMillis() - g[0].since > KEEP_MS) {
            g[1] = g[0];
            g[0] = new Gone();
         }
         g[0].at.put(pos, was);
      }
   }

   private static long pruned;

   /**
    * The client forgets chunks it moves away from without telling their block entities (a teleport, an ender pearl, a fast
    * flight), so their shapes would stay here for good. Once every two seconds the shapes of chunks the client no longer
    * has go to the recently-gone list. Call on the client thread.
    */
   public static void pruneClient(Level level) {
      long now = System.currentTimeMillis();
      if (level == null || !level.isClientSide() || now - pruned < 2000L) {
         return;
      }
      pruned = now;
      synchronized (GONE) {
         // nothing else may remove shapes for a long while: the list must age without them
         Gone[] g = GONE.get(level);
         if (g != null && now - g[0].since > KEEP_MS) {
            g[1] = g[0];
            g[0] = new Gone();
         }
      }
      Map<Long, Map<Long, BlockState>> m = BY_LEVEL.get(level);
      if (m == null) {
         return;
      }
      for (Long chunk : m.keySet()) {
         int cx = (int) (chunk >> 32), cz = (int) (long) chunk;
         if (level.getChunkSource().getChunk(cx, cz, false) == null) {
            Map<Long, BlockState> in = m.remove(chunk);
            if (in != null) {
               in.forEach((pos, was) -> gone(level, pos, was));
            }
         }
      }
   }

   /** the material a shape at this position shows, or null; level is the Minecraft level object */
   public static BlockState get(Object level, int x, int y, int z) {
      Map<Long, Map<Long, BlockState>> m = BY_LEVEL.get(level);
      long pos = BlockPos.asLong(x, y, z);
      Map<Long, BlockState> in = m == null ? null : m.get(chunk(pos));
      BlockState now = in == null ? null : in.get(pos);
      if (now != null) {
         return now;
      }
      Gone[] g = GONE.get(level);
      if (g != null) {
         for (Gone gone : new Gone[]{g[0], g[1]}) {
            BlockState was = gone.at.get(pos);
            if (was != null) {
               return was;
            }
         }
      }
      return null;
   }
}
