package gtnharch.forge.mixin.wands;

import gtnharch.ShapeItem;
import gtnharch.WandShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** what the player can pay with, and undoing a placed shape */
@Pseudo
@Mixin(targets = {"nadiendev.constructionwand.basics.WandUtil", "thetadev.constructionwand.basics.WandUtil", "mrbysco.constructionstick.basics.StickUtil"}, remap = false)
public abstract class UtilMixin {
   @Inject(method = "countItem", at = @At("HEAD"), cancellable = true)
   private static void gtnharch$countShape(Player player, Item item, CallbackInfoReturnable<Integer> cir) {
      if (item instanceof ShapeItem) {
         cir.setReturnValue(WandShapes.count(player));
      }
   }

   @Redirect(method = "removeBlock",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;", remap = true))
   private static BlockEntity gtnharch$undoShape(Level level, BlockPos pos) {
      return WandShapes.isUndoing(pos) ? null : level.getBlockEntity(pos);
   }
}
