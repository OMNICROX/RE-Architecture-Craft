package gtnharch.neoforge.mixin.wands;

import gtnharch.WandShapes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the Exchange Core asks for the chosen block before it looks for items */
@Pseudo
@Mixin(targets = "nadiendev.constructionwand.wand.undo.UndoHistory", remap = false)
public abstract class ExchangeJobMixin {
   @Inject(method = "getExchangeSelection", at = @At("HEAD"))
   private void gtnharch$exchange(Player player, CallbackInfoReturnable<?> cir) {
      WandShapes.exchange(player);
   }
}
