package gtnharch.neoforge;

import gtnharch.ShapeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** The shape block with Forge's position-aware hooks. */
public class NeoShapeBlock extends ShapeBlock {
   public NeoShapeBlock(Properties properties) {
      super(properties);
   }

   @Override
   public BlockState getAppearance(BlockState state, BlockAndLightGetter level, BlockPos pos, Direction side, BlockState queryState, BlockPos queryPos) {
      return ShapeBlock.appearance(state, level, pos);
   }

   @Override
   public java.util.Optional<net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet>> getSounds(BlockState state, LevelReader level, BlockPos pos, Entity entity) {
      var sound = ShapeBlock.soundOf(level, pos);
      return sound != null ? sound : super.getSounds(state, level, pos, entity);
   }

   @Override
   public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.item.ItemStack toolStack, boolean willHarvest, FluidState fluid) {
      return !ShapeBlock.breakDetailPiece(state, level, pos, player, willHarvest) && super.onDestroyedByPlayer(state, level, pos, player, toolStack, willHarvest, fluid);
   }

   /** drops with the tools its material drops with */
   @Override
   public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
      BlockState material = ShapeBlock.minedAs(level, pos, player);
      if (material == null || material.getBlock() instanceof ShapeBlock) {
         return super.canHarvestBlock(state, level, pos, player);
      }
      return material.canHarvestBlock(level, pos, player) || level instanceof Level world && !world.isClientSide() && !ShapeBlock.minedByHand(world, pos, player);
   }

   /**
    * A block that gives light gets no soft shadows in its corners. Those who draw it are told it gives none, its light
    * materials shine by themselves; the world and everybody else get its real light.
    */
   @Override
   public int getLightEmission(BlockState state, net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
      return level instanceof net.minecraft.world.level.BlockAndLightGetter && !(level instanceof net.minecraft.world.level.LevelReader) ? 0 : super.getLightEmission(state, level, pos);
   }

   @Override
   public net.minecraft.world.level.material.MapColor getMapColor(BlockState state, net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.material.MapColor otherwise) {
      return ShapeBlock.mapColorOf(level, pos, otherwise);
   }
}
