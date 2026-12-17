package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.util.EasyPlaceUtils;
import gtnharch.client.Schematics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** the mod's newer easy place, which can be turned on in its settings */
@Mixin(EasyPlaceUtils.class)
public abstract class EasyPlaceUtilsMixin {
   @ModifyArg(method = "handleEasyPlace", index = 2, at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
   private static BlockHitResult gtnharch$aim(LocalPlayer player, InteractionHand hand, BlockHitResult hit) {
      return Schematics.aim(player, hand, hit);
   }
}
