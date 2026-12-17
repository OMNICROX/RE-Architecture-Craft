package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.util.WorldUtils;
import gtnharch.client.Schematics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/** easy place: which shape it is about, and where to click to have it stand right */
@Mixin(value = WorldUtils.class, remap = false)
public abstract class WorldUtilsMixin {
   @Redirect(method = {"doEasyPlaceAction", "placementRestrictionInEffect"}, at = @At(value = "INVOKE", remap = true,
      target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
   private static BlockState gtnharch$look(Level schematic, BlockPos pos) {
      return Schematics.look(schematic, pos);
   }

   @ModifyArg(method = "doEasyPlaceAction", index = 2, at = @At(value = "INVOKE", remap = true,
      target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
   private static BlockHitResult gtnharch$aim(LocalPlayer player, InteractionHand hand, BlockHitResult hit) {
      return Schematics.aim(player, hand, hit);
   }
}
