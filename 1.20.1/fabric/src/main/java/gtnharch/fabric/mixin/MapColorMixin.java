package gtnharch.fabric.mixin;

import gtnharch.ShapeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** On maps a shape has the colour of its material (Forge asks the block). Without this it has the colour of stone. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class MapColorMixin {
   @Shadow
   public abstract Block getBlock();

   @Inject(method = "getMapColor", at = @At("RETURN"), cancellable = true, require = 0)
   private void gtnh_arch$materialColor(BlockGetter level, BlockPos pos, CallbackInfoReturnable<MapColor> cir) {
      if (this.getBlock() instanceof ShapeBlock) {
         cir.setReturnValue(ShapeBlock.mapColorOf(level, pos, cir.getReturnValue()));
      }
   }
}
