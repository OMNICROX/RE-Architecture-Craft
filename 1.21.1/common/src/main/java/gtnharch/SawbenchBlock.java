package gtnharch;

import gtnharch.geom.ObjModel;
import gtnharch.geom.T3;
import gtnharch.geom.V3;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SawbenchBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
   private static final Map<Direction, VoxelShape> SHAPES = new ConcurrentHashMap<>();

   public static final com.mojang.serialization.MapCodec<SawbenchBlock> CODEC = simpleCodec(SawbenchBlock::new);

   @Override
   protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
      return CODEC;
   }

   public SawbenchBlock(Properties var1) {
      super(var1);
      this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(FACING);
   }

   @Override
   public RenderShape getRenderShape(BlockState var1) {
      return RenderShape.MODEL;
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return new SawbenchBE(var1, var2);
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      return this.defaultBlockState().setValue(FACING, var1.getHorizontalDirection().getOpposite());
   }

   public static int turn(Direction var0) {
      return switch (var0) {
         case WEST -> 1;
         case SOUTH -> 2;
         case EAST -> 3;
         default -> 0;
      };
   }

   @Override
   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return SHAPES.computeIfAbsent(
         var1.getValue(FACING),
         var0 -> {
            T3 var1x = T3.of(0, turn(var0), 0.0);
            VoxelShape var2x = Shapes.empty();

            for (double[] var6 : ObjModel.get("sawbench").boxesOrBounds()) {
               V3 var7 = var1x.p(var6[0], var6[1], var6[2]);
               V3 var8 = var1x.p(var6[3], var6[4], var6[5]);
               var2x = Shapes.or(
                  var2x,
                  Shapes.box(
                     cl(Math.min(var7.x, var8.x)),
                     cl(Math.min(var7.y, var8.y)),
                     cl(Math.min(var7.z, var8.z)),
                     cl(Math.max(var7.x, var8.x)),
                     cl(Math.max(var7.y, var8.y)),
                     cl(Math.max(var7.z, var8.z))
                  )
               );
            }

            return var2x.isEmpty() ? Shapes.block() : var2x.optimize();
         }
      );
   }

   static double cl(double var0) {
      return Math.max(0.0, Math.min(1.0, var0));
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState var1, Level var2, BlockPos var3, Player var4, BlockHitResult var6) {
      if (!var2.isClientSide && var2.getBlockEntity(var3) instanceof SawbenchBE var7 && var4 instanceof ServerPlayer var8) {
         gtnharch.platform.Platform.get().openMenu(var8, var7, var3);
      }

      return InteractionResult.sidedSuccess(var2.isClientSide);
   }

   /** asked for a spectator only, whose screen could not be opened without knowing where the bench is: there is nothing to see in it */
   @Override
   protected net.minecraft.world.MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
      return null;
   }

   @Override
   public void onRemove(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
      if (!var1.is(var4.getBlock()) && var2.getBlockEntity(var3) instanceof SawbenchBE var6) {
         Containers.dropContents(var2, var3, var6.material);
      }

      super.onRemove(var1, var2, var3, var4, var5);
   }
}
