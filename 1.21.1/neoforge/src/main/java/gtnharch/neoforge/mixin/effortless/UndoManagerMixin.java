package gtnharch.neoforge.mixin.effortless;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** its undo only knows block states: it would take any shape, or give back blank ones. It leaves shapes alone instead */
@Pseudo
@Mixin(targets = "neoforge.nl.requios.effortlessbuilding.utilities.UndoManager", remap = false)
public abstract class UndoManagerMixin {
   @ModifyVariable(method = "recordOperation", at = @At("HEAD"), argsOnly = true)
   private static Map<BlockPos, Object> gtnharch$withoutShapes(Map<BlockPos, Object> changes) {
      Map<BlockPos, Object> out = new LinkedHashMap<>(changes);
      // a record of the block states before and after, which print the blocks they are of
      out.values().removeIf(c -> c.toString().contains("gtnh_arch:shape"));
      return out;
   }
}
