package gtnharch.neoforge.mixin.wands;

import gtnharch.ShapeBlock;
import gtnharch.WandShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** undoing an exchange puts the old block where the shape is, so only while it still is there */
@Pseudo
@Mixin(targets = "nadiendev.constructionwand.wand.undo.ExchangeSnapshot", remap = false)
public abstract class ExchangeSnapshotMixin {
   @Shadow
   private BlockState resultState;
   @Shadow
   @Final
   private BlockPos pos;
   @Unique
   private WandShapes.Copy gtnharch$copy;

   @Inject(method = "execute", at = @At("RETURN"))
   private void gtnharch$remember(Level level, Player player, BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
      this.gtnharch$copy = cir.getReturnValue() && this.resultState.getBlock() instanceof ShapeBlock ? WandShapes.current() : null;
   }

   @Inject(method = "restore", at = @At("HEAD"), cancellable = true)
   private void gtnharch$undo(Level level, Player player, CallbackInfoReturnable<Boolean> cir) {
      if (this.gtnharch$copy != null && !WandShapes.unchanged(level, this.pos, this.gtnharch$copy)) {
         cir.setReturnValue(false);
      }
   }
}
