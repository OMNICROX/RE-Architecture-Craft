package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.util.EntityUtils;
import gtnharch.ShapeItem;
import gtnharch.client.Schematics;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** easy place: the right item in hand is the right shape, not just any */
@Mixin(value = EntityUtils.class, remap = false)
public abstract class EntityUtilsMixin {
   @Inject(method = "getUsedHandForItem", at = @At("HEAD"), cancellable = true)
   private static void gtnharch$shape(Player player, ItemStack wanted, CallbackInfoReturnable<InteractionHand> cir) {
      if (wanted.getItem() instanceof ShapeItem) {
         cir.setReturnValue(Schematics.hand(player, wanted));
      }
   }
}
