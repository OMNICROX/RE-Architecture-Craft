package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.util.GadgetNBT;
import com.direwolf20.buildinggadgets2.util.VectorHelper;
import com.direwolf20.buildinggadgets2.util.modes.BaseMode;
import gtnharch.neoforge.bg2.Bg2Shapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** exchanging "all blocks like this one" means shapes like this one, not every shape of the roof */
@Mixin(value = BaseMode.class, remap = false)
public abstract class BaseModeMixin {
   @Shadow
   public boolean isExchanging;

   @Inject(method = "isExchangingValid", at = @At("RETURN"), cancellable = true)
   private void gtnharch$sameShape(Level level, Player player, BlockPos pos, ItemStack gadget, CallbackInfoReturnable<Boolean> cir) {
      if (this.isExchanging && cir.getReturnValueZ() && Bg2Shapes.isShape(level.getBlockState(pos))
         && !GadgetNBT.getSetting(gadget, GadgetNBT.ToggleableSettings.FUZZY.getName())
         && !Bg2Shapes.sameShape(level, pos, VectorHelper.getLookingAt(player, gadget).getBlockPos())) {
         cir.setReturnValue(false);
      }
   }
}
