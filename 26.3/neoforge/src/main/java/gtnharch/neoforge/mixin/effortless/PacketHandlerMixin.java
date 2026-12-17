package gtnharch.neoforge.mixin.effortless;

import gtnharch.ShapeBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Effortless Building hands out "one of that item" for every drop, which would be a blank shape: the player gets the real one here */
@Pseudo
@Mixin(targets = "nl.requios.effortlessbuilding.network.PacketHandler", remap = false)
public abstract class PacketHandlerMixin {
   @Redirect(method = {"handlePlaceBuildMode", "handleBreakBuildMode"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemInstance;)Ljava/util/List;"))
   private static List<ItemStack> gtnharch$realShapes(BlockState state, ServerLevel level, BlockPos pos, BlockEntity be, Entity breaker, ItemInstance tool) {
      List<ItemStack> drops = Block.getDrops(state, level, pos, be, breaker, tool);
      if (state.getBlock() instanceof ShapeBlock && breaker instanceof Player player) {
         drops.forEach(s -> player.getInventory().placeItemBackInInventory(s, net.minecraft.util.Prediction.SERVER_ONLY));
         return List.of();
      }
      return drops;
   }
}
