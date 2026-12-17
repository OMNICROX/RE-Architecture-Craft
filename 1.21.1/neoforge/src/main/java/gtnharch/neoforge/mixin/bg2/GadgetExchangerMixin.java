package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.common.items.GadgetExchanger;
import gtnharch.neoforge.bg2.Bg2Shapes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GadgetExchanger.class, remap = false)
public abstract class GadgetExchangerMixin {
   @Inject(method = "undo", at = @At("HEAD"))
   private void gtnharch$beginUndo(Level level, Player player, ItemStack gadget, CallbackInfo ci) {
      Bg2Shapes.beginUndo();
   }

   @Inject(method = "undo", at = @At("RETURN"))
   private void gtnharch$endUndo(Level level, Player player, ItemStack gadget, CallbackInfo ci) {
      Bg2Shapes.endUndo();
   }
}
