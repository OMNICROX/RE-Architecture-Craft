package gtnharch.fabric.mixin;

import gtnharch.ShapeBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Breaking one piece of a detail block leaves the block standing. The client would take the whole block away at once and
 * get it back from the server without its data: a stone roof tile.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class BreakPieceMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(method = "destroyBlock", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;playerWillDestroy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/level/block/state/BlockState;"))
   private void gtnharch$onePiece(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      BlockState state = this.minecraft.level.getBlockState(pos);
      if (state.getBlock() instanceof ShapeBlock && ShapeBlock.breakDetailPiece(state, this.minecraft.level, pos, this.minecraft.player, true)) {
         cir.setReturnValue(false);
      }
   }
}
