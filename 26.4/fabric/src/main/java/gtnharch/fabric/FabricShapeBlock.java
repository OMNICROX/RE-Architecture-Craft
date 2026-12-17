package gtnharch.fabric;

import gtnharch.ShapeBlock;
import net.fabricmc.fabric.api.block.v1.FabricBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;

/** The shape block with Fabric's appearance hook (other mods' connected textures see the shape's material). */
public class FabricShapeBlock extends ShapeBlock implements FabricBlock {
   public FabricShapeBlock(Properties properties) {
      super(properties);
   }

   @Override
   public BlockState getAppearance(BlockState state, BlockAndLightGetter level, BlockPos pos, Direction side, BlockState sourceState, BlockPos sourcePos) {
      return ShapeBlock.appearance(state, level, pos);
   }

   /** drops with the tools its material drops with (the game has only asked the shape block itself, which needs none) */
   @Override
   public void playerDestroy(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player, BlockPos pos, BlockState state,
         net.minecraft.world.level.block.entity.BlockEntity be, net.minecraft.world.item.ItemStack tool) {
      if (!(be instanceof gtnharch.ShapeBE shape) || harvests(shape.data().base(), tool) || !minedByHand(level, pos, player)) {
         super.playerDestroy(level, player, pos, state, be, tool);
      }
   }

   static boolean harvests(BlockState material, net.minecraft.world.item.ItemStack tool) {
      return material == null || !material.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(material);
   }
}
