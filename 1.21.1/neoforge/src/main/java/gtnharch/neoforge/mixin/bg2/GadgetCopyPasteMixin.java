package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.common.items.GadgetCopyPaste;
import com.direwolf20.buildinggadgets2.util.context.ItemActionContext;
import gtnharch.neoforge.bg2.Bg2Shapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GadgetCopyPaste.class, remap = false)
public abstract class GadgetCopyPasteMixin {
   @Inject(method = "buildAndStore", at = @At("RETURN"))
   private void gtnharch$copy(ItemActionContext context, ItemStack gadget, CallbackInfo ci) {
      if (context.level() instanceof ServerLevel level) {
         Bg2Shapes.copied(gadget, level);
      }
   }
}
