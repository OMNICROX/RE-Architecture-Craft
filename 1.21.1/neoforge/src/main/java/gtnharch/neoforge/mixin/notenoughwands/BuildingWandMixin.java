package gtnharch.neoforge.mixin.notenoughwands;

import gtnharch.ShapeBlock;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** the Building Wand places the right shapes, but its undo only knows "a shape" and would give blank ones back */
@Pseudo
@Mixin(targets = "romelo333.notenoughwands.modules.buildingwands.items.BuildingWand", remap = false)
public abstract class BuildingWandMixin {
   @Inject(method = "registerUndo", at = @At("HEAD"), cancellable = true)
   private void gtnharch$noBlankShapes(ItemStack wand, BlockState state, Level level, Set<BlockPos> placed, CallbackInfo ci) {
      if (state.getBlock() instanceof ShapeBlock) {
         ci.cancel();
      }
   }
}
