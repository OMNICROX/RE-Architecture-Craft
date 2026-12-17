package gtnharch.neoforge.mixin.wands;

import gtnharch.ShapeBlock;
import gtnharch.WandShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the stick's Replacement upgrade puts the held block in place of the clicked ones (it has no undo) */
@Pseudo
@Mixin(targets = "mrbysco.constructionstick.stick.undo.ReplaceSnapshot", remap = false)
public abstract class ReplaceSnapshotMixin {
   @Shadow
   @Final
   private BlockState newBlock;
   @Shadow
   @Final
   private BlockPos pos;
   @Unique
   private WandShapes.Copy gtnharch$copy;

   @Inject(method = "<init>", at = @At("RETURN"))
   private void gtnharch$remember(CallbackInfo ci) {
      this.gtnharch$copy = this.newBlock.getBlock() instanceof ShapeBlock ? WandShapes.current() : null;
   }

   @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
   private void gtnharch$refuse(Level level, Player player, BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
      if (this.gtnharch$copy == null && this.newBlock.getBlock() instanceof ShapeBlock) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "execute", at = @At("RETURN"))
   private void gtnharch$copyShape(Level level, Player player, BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
      if (this.gtnharch$copy != null && cir.getReturnValue()) {
         WandShapes.finish(level, this.pos, this.gtnharch$copy);
      }
   }

   @Inject(method = "getRequiredItems", at = @At("HEAD"), cancellable = true)
   private void gtnharch$exactItem(CallbackInfoReturnable<ItemStack> cir) {
      if (this.gtnharch$copy != null) {
         cir.setReturnValue(this.gtnharch$copy.item().copy());
      }
   }
}
