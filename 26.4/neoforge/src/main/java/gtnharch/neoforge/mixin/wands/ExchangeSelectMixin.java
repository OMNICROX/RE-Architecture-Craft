package gtnharch.neoforge.mixin.wands;

import gtnharch.WandShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the Exchange Core: choosing a shape */
@Pseudo
@Mixin(targets = "nadiendev.constructionwand.wand.action.ActionExchange", remap = false)
public abstract class ExchangeSelectMixin {
   @Inject(method = "selectReplacementBlock", at = @At("HEAD"))
   private static void gtnharch$select(Level level, Player player, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      WandShapes.select(level, player, pos);
   }
}
