package gtnharch.mixin.worlds;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.datafix.schemas.V99;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Worlds from 1.20.1: the block data an item carries needs the name of its block entity since 1.20.5, and the game only
 * adds it to its own items. Ours lost everything they were on the way: chests full of shapes turned into oak roof tiles
 * that could not be placed.
 */
@Mixin(V99.class)
public abstract class OldItemsMixin {
   @ModifyVariable(method = "addNames", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private static Map<String, String> gtnh_arch$shapes(Map<String, String> blockEntities) {
      Map<String, String> all = new HashMap<>(blockEntities);
      all.put("gtnh_arch:shape", "gtnh_arch:shape");
      return all;
   }
}
