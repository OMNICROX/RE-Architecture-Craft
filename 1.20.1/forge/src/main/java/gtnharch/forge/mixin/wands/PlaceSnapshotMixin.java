package gtnharch.forge.mixin.wands;

import gtnharch.ShapeBlock;
import gtnharch.WandShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** one placed shape: which one, what it cost, and taking it back */
@Pseudo
@Mixin(targets = {"nadiendev.constructionwand.wand.undo.PlaceSnapshot", "thetadev.constructionwand.wand.undo.PlaceSnapshot", "mrbysco.constructionstick.stick.undo.PlaceSnapshot"}, remap = false)
public abstract class PlaceSnapshotMixin {
   @Shadow
   private BlockState block;
   @Shadow
   @Final
   private BlockPos pos;
   @Unique
   private WandShapes.Copy gtnharch$copy;
   /** placed in creative mode: undoing it gives nothing back */
   @Unique
   private boolean gtnharch$free;

   @Inject(method = "<init>", at = @At("RETURN"))
   private void gtnharch$remember(CallbackInfo ci) {
      this.gtnharch$copy = this.block.getBlock() instanceof ShapeBlock ? WandShapes.current() : null;
   }

   @Redirect(method = "getPlaceBlockstate",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getStateForPlacement(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/level/block/state/BlockState;", remap = true))
   private static BlockState gtnharch$shapeState(Block block, BlockPlaceContext context) {
      return block instanceof ShapeBlock ? WandShapes.state(context.getLevel(), context.getClickedPos()) : block.getStateForPlacement(context);
   }

   @Inject(method = "execute", at = @At("RETURN"))
   private void gtnharch$copyShape(Level level, Player player, BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
      if (this.gtnharch$copy != null && cir.getReturnValue()) {
         WandShapes.finish(level, this.pos, this.gtnharch$copy);
         this.gtnharch$free = player.isCreative();
      }
   }

   @Inject(method = "getRequiredItems", at = @At("HEAD"), cancellable = true)
   private void gtnharch$exactItem(CallbackInfoReturnable<ItemStack> cir) {
      if (this.gtnharch$copy != null) {
         cir.setReturnValue(this.gtnharch$free ? ItemStack.EMPTY : this.gtnharch$copy.item().copy());
      }
   }

   @Inject(method = "restore", at = @At("HEAD"), cancellable = true)
   private void gtnharch$undo(Level level, Player player, CallbackInfoReturnable<Boolean> cir) {
      if (this.gtnharch$copy != null) {
         if (WandShapes.unchanged(level, this.pos, this.gtnharch$copy)) {
            WandShapes.undoing(this.pos);
         } else {
            cir.setReturnValue(false);
         }
      }
   }

   @Inject(method = "restore", at = @At("RETURN"))
   private void gtnharch$undone(Level level, Player player, CallbackInfoReturnable<Boolean> cir) {
      WandShapes.undoing(null);
   }
}
