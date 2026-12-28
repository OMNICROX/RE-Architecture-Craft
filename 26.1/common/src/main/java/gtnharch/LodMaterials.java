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
   private static final Map<Level, Map<Long, BlockState>> BY_LEVEL = Collections.synchronizedMap(new WeakHashMap<>());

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
      BY_LEVEL.computeIfAbsent(level, l -> new ConcurrentHashMap<>()).put(be.getBlockPos().asLong(), d.base());
   }

   public static void remove(ShapeBE be) {
      Level level = be.getLevel();
      if (level != null) {
         Map<Long, BlockState> m = BY_LEVEL.get(level);
         BlockState was = m == null ? null : m.remove(be.getBlockPos().asLong());
         if (was != null) {
            gone(level, be.getBlockPos().asLong(), was);
         }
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
      Map<Long, BlockState> m = BY_LEVEL.get(level);
      if (m == null || m.isEmpty()) {
         return;
      }
      java.util.HashMap<Long, Boolean> chunks = new java.util.HashMap<>();
      for (java.util.Iterator<Map.Entry<Long, BlockState>> it = m.entrySet().iterator(); it.hasNext(); ) {
         Map.Entry<Long, BlockState> e = it.next();
         int cx = BlockPos.getX(e.getKey()) >> 4, cz = BlockPos.getZ(e.getKey()) >> 4;
         if (!chunks.computeIfAbsent(((long) cx << 32 | cz & 0xFFFFFFFFL), k -> level.getChunkSource().getChunk(cx, cz, false) != null)) {
            it.remove();
            gone(level, e.getKey(), e.getValue());
         }
      }
   }

   /** the material a shape at this position shows, or null; level is the Minecraft level object */
   public static BlockState get(Object level, int x, int y, int z) {
      Map<Long, BlockState> m = BY_LEVEL.get(level);
      long pos = BlockPos.asLong(x, y, z);
      BlockState now = m == null ? null : m.get(pos);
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
