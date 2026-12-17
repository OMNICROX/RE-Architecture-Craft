package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.common.network.handler.PacketUpdateTemplateManager;
import com.direwolf20.buildinggadgets2.util.GadgetNBT;
import gtnharch.neoforge.bg2.Bg2Shapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketUpdateTemplateManager.class, remap = false)
public abstract class TemplateManagerMixin {
   @Inject(method = "copyData", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
      target = "Lcom/direwolf20/buildinggadgets2/common/worlddata/BG2Data;addToCopyPaste(Ljava/util/UUID;Ljava/util/ArrayList;)V"))
   private static void gtnharch$copy(ServerPlayer player, ItemStack from, ItemStack to, String name, CallbackInfo ci) {
      if (player.level() instanceof ServerLevel level) {
         Bg2Shapes.templateCopied(GadgetNBT.getUUID(from), GadgetNBT.getUUID(to), level);
      }
   }
}
