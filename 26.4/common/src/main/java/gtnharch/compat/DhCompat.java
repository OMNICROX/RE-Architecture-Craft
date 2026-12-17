package gtnharch.compat;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.interfaces.block.IDhApiBlockStateWrapper;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiChunkProcessingEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiEventParam;
import gtnharch.GtnhArch;
import gtnharch.LodMaterials;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Distant Horizons: its LODs are built from block states alone, so a shape would show as the shape block's stand-in
 * model (stone). While DH turns a chunk into LOD data, each shape is swapped for its material, drawn as a full block.
 * Only loaded when Distant Horizons is present.
 */
public final class DhCompat {
   /** shapes swapped for their material so far (dev checks) */
   public static final java.util.concurrent.atomic.AtomicInteger SWAPPED = new java.util.concurrent.atomic.AtomicInteger();

   private DhCompat() {
   }

   /** call when Distant Horizons is installed; a version with another API (before 2.3.5, or a future one) only loses the far view */
   public static void tryInit() {
      try {
         init();
      } catch (LinkageError | RuntimeException e) {
         org.slf4j.LoggerFactory.getLogger("gtnh_arch").warn("This version of Distant Horizons is not supported, shapes show as stone in the distance: {}", e.toString());
      }
   }

   private static void init() {
      if (System.getenv("GTNH_ARCH_NO_LODCOMPAT") != null) {
         return; // dev comparison runs
      }
      DhApi.events.bind(DhApiChunkProcessingEvent.class, new DhApiChunkProcessingEvent() {
         @Override
         public void blockOrBiomeChangedDuringChunkProcessing(DhApiEventParam<DhApiChunkProcessingEvent.EventParam> event) {
            DhApiChunkProcessingEvent.EventParam p = event.value;
            IDhApiBlockStateWrapper current = p.currentBlock;
            if (current == null || !(current.getWrappedMcObject() instanceof BlockState state) || !state.is(GtnhArch.SHAPE.get())) {
               return;
            }
            BlockState material = LodMaterials.get(p.levelWrapper.getWrappedMcObject(),
               p.chunkX * 16 + p.relativeBlockPosX, p.blockPosY, p.chunkZ * 16 + p.relativeBlockPosZ);
            if (material == null) {
               return;
            }
            try {
               p.setBlockOverride(DhApi.Delayed.wrapperFactory.getBlockStateWrapper(new Object[]{material}, p.levelWrapper));
               SWAPPED.incrementAndGet();
            } catch (RuntimeException e) {
               // leave the block as it is
            }
         }
      });
      org.slf4j.LoggerFactory.getLogger("gtnh_arch").info("Distant Horizons found: shapes show their material in LODs");
   }
}
