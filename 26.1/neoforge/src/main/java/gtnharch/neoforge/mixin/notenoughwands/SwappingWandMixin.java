package gtnharch.neoforge.mixin.notenoughwands;

import gtnharch.ShapeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the Swapping Wand gives back the block in the middle for every block it takes: a diamond shape among cheap ones came back nine times */
@Pseudo
@Mixin(targets = "romelo333.notenoughwands.modules.buildingwands.items.SwappingWand", remap = false)
public abstract class SwappingWandMixin {
   @Inject(method = "getSwapError", at = @At("HEAD"), cancellable = true)
   private void gtnharch$noShapes(ItemStack wand, Player player, Level level, BlockPos pos, BlockState old, BlockState replacement, CallbackInfoReturnable<String> cir) {
      if (old.getBlock() instanceof ShapeBlock || replacement.getBlock() instanceof ShapeBlock) {
         cir.setReturnValue("This wand cannot swap shapes!");
      }
   }
}
