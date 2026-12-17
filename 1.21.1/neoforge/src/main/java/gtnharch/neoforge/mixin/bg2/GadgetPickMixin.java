package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.common.items.GadgetBuilding;
import com.direwolf20.buildinggadgets2.common.items.GadgetExchanger;
import com.direwolf20.buildinggadgets2.util.context.ItemActionContext;
import gtnharch.neoforge.bg2.Bg2Shapes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** sneak + click picks a block: a shape comes with its form, material and direction */
@Mixin(value = {GadgetBuilding.class, GadgetExchanger.class}, remap = false)
public abstract class GadgetPickMixin {
   @Inject(method = "onShiftAction", at = @At("RETURN"))
   private void gtnharch$pick(ItemActionContext context, CallbackInfoReturnable<?> cir) {
      if (!context.level().isClientSide()) {
         Bg2Shapes.pick(context.stack(), context.level(), context.pos());
      }
   }
}
