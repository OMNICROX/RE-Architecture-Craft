package gtnharch;

import gtnharch.geom.Geometry;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ShapeBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
   public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
   public static final BooleanProperty GLOW = BooleanProperty.create("glow");
   /**
    * Where the north and the east of the building went since the shape was placed. A shape's direction is in its block
    * entity, which whoever turns or mirrors a building knows nothing about, but they do turn these. Two, because one
    * direction cannot tell a mirrored building from a turned one. See {@link ShapeBE#data}.
    */
   public static final net.minecraft.world.level.block.state.properties.DirectionProperty FRONT = net.minecraft.world.level.block.state.properties.DirectionProperty.create("front", Direction.Plane.HORIZONTAL);
   public static final net.minecraft.world.level.block.state.properties.DirectionProperty RIGHT = net.minecraft.world.level.block.state.properties.DirectionProperty.create("right", Direction.Plane.HORIZONTAL);
   private static final Map<String, VoxelShape> SHAPES = new ConcurrentHashMap<>();

   public ShapeBlock(Properties var1) {
      super(var1);
      this.registerDefaultState(this.stateDefinition.any().setValue(WATERLOGGED, Boolean.valueOf(false)).setValue(GLOW, Boolean.valueOf(false))
         .setValue(FRONT, Direction.NORTH).setValue(RIGHT, Direction.EAST));
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> var1) {
      var1.add(WATERLOGGED, GLOW, FRONT, RIGHT);
   }

   @Override
   public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
      return state.setValue(FRONT, rotation.rotate(state.getValue(FRONT))).setValue(RIGHT, rotation.rotate(state.getValue(RIGHT)));
   }

   @Override
   public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
      return state.setValue(FRONT, mirror.mirror(state.getValue(FRONT))).setValue(RIGHT, mirror.mirror(state.getValue(RIGHT)));
   }

   /** how often a state was turned clockwise by a quarter, plus 4 when east and west changed places before that */
   public static int turnOf(BlockState state) {
      if (!(state.getBlock() instanceof ShapeBlock)) {
         return 0;
      }
      Direction front = state.getValue(FRONT);
      return (front.get2DDataValue() + 2 & 3) + (state.getValue(RIGHT) == front.getCounterClockWise() ? 4 : 0);
   }

   /** the state with this {@link #turnOf turn} */
   static BlockState turned(BlockState state, int turn) {
      BlockState out = unturned(state);
      out = turn > 3 ? out.mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK) : out;
      return out.rotate(net.minecraft.world.level.block.Rotation.values()[turn & 3]);
   }

   /** the state without its turn, for whoever compares blocks */
   public static BlockState unturned(BlockState state) {
      return state.getBlock() instanceof ShapeBlock ? state.setValue(FRONT, Direction.NORTH).setValue(RIGHT, Direction.EAST) : state;
   }

   @Override
   public RenderShape getRenderShape(BlockState var1) {
      return RenderShape.MODEL;
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
      return GtnhArch.SHAPE_BE.get().create(var1, var2);
   }

   private static java.lang.reflect.Constructor<?> cubeShape;
   private static boolean cubeShapeTried;

   private static synchronized java.lang.reflect.Constructor<?> cubeShape() {
      if (cubeShapeTried) {
         return cubeShape;
      }
      cubeShapeTried = true;
      Throwable why = null;
      // the second name is the one this class has in the real game on Fabric (the first only exists in development there)
      for (String name : new String[]{"net.minecraft.world.phys.shapes.CubeVoxelShape", "net.minecraft.class_249"}) {
         try {
            java.lang.reflect.Constructor<?> c = Class.forName(name).getDeclaredConstructor(net.minecraft.world.phys.shapes.DiscreteVoxelShape.class);
            c.setAccessible(true);
            cubeShape = c;
            org.slf4j.LoggerFactory.getLogger("gtnh_arch").info("Shape outlines and collision follow the mesh in 1/16 cells");
            return c;
         } catch (Throwable t) {
            why = t;
         }
      }
      org.slf4j.LoggerFactory.getLogger("gtnh_arch").warn("Shapes are built from joined boxes (slower): {}", String.valueOf(why));
      return null;
   }

   /**
    * A shape straight from its 16 x 16 x 16 cells, the way vanilla keeps joined shapes. Joining a hundred small boxes
    * instead takes several milliseconds per shape. Null when that is not possible (the caller joins boxes then).
    */
   private static VoxelShape fromCells(gtnharch.geom.Voxels.Result r) {
      if (r == null || r.count == 0) {
         return null;
      }
      try {
         java.lang.reflect.Constructor<?> cubeShape = cubeShape();
         if (cubeShape == null) {
            return null;
         }
         int n = gtnharch.geom.Voxels.N;
         net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape bits = new net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape(n, n, n);
         for (int x = 0; x < n; x++) {
            for (int y = 0; y < n; y++) {
               for (int z = 0; z < n; z++) {
                  if (r.at(x, y, z)) {
                     bits.fill(x, y, z);
                  }
               }
            }
         }
         return (VoxelShape)cubeShape.newInstance(bits);
      } catch (Throwable t) {
         org.slf4j.LoggerFactory.getLogger("gtnh_arch").warn("Shape is built from joined boxes (slower): {}", t.toString());
         return null;
      }
   }

   /** whether two shapes fill the same part of the block, however they were turned to get there */
   static boolean sameForm(ShapeData a, ShapeData b) {
      return !Shapes.joinIsNotEmpty(shapeFor(a), shapeFor(b), BooleanOp.NOT_SAME);
   }

   public static VoxelShape shapeFor(ShapeData var0) {
      String var1 = var0.shape() + "/" + var0.side() + "/" + var0.turn() + "/" + var0.offX() + "/" + var0.extra();
      if (SHAPES.size() > 20000) {
         SHAPES.clear();
      }

      return SHAPES.computeIfAbsent(var1, var1x -> {
         VoxelShape cells = fromCells(gtnharch.geom.Geometry.cells(var0.shape(), var0.side(), var0.turn(), var0.offX(), var0.extra()));
         if (cells != null) {
            return cells;
         }

         VoxelShape var2 = Shapes.empty();

         for (double[] var6 : Geometry.boxes(var0.shape(), var0.side(), var0.turn(), var0.offX(), var0.extra())) {
            if (!(var6[3] - var6[0] < 1.0E-6) && !(var6[4] - var6[1] < 1.0E-6) && !(var6[5] - var6[2] < 1.0E-6)) {
               var2 = Shapes.or(var2, Shapes.box(var6[0], var6[1], var6[2], var6[3], var6[4], var6[5]));
            }
         }

         return var2.isEmpty() ? Shapes.block() : var2.optimize();
      });
   }

   /** finds the data of shapes in other mods' levels that have no block entities to ask (Create's contraptions); may return null */
   public static volatile java.util.function.BiFunction<BlockGetter, BlockPos, ShapeData> ELSEWHERE = (level, pos) -> null;

   @Override
   public VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      if (var2.getBlockEntity(var3) instanceof ShapeBE var6) {
         return shapeFor(var6.data());
      }
      ShapeData data = ELSEWHERE.apply(var2, var3);
      return data != null ? shapeFor(data) : Shapes.block();
   }

   /** the block a shape looks like to other mods' connected textures (Forge getAppearance, Fabric FabricBlock) */
   public static BlockState appearance(BlockState var1, BlockAndTintGetter var2, BlockPos var3) {
      try {
         if (var2.getBlockEntity(var3) instanceof ShapeBE var7) {
            return var7.data().base();
         }
      } catch (RuntimeException var9) {
      }

      return var1;
   }

   /** the colour on maps, that of its material; the loaders call it. The other one when there is no data here */
   public static net.minecraft.world.level.material.MapColor mapColorOf(BlockGetter level, BlockPos pos, net.minecraft.world.level.material.MapColor otherwise) {
      try {
         if (level.getBlockEntity(pos) instanceof ShapeBE be && !(be.data().base().getBlock() instanceof ShapeBlock)) {
            return be.data().base().getMapColor(level, pos);
         }
      } catch (RuntimeException e) {
         // a block that looks for itself at the position, or a level that has no block entities
      }
      return otherwise;
   }

   @Override
   public VoxelShape getOcclusionShape(BlockState var1, BlockGetter var2, BlockPos var3) {
      return Shapes.empty();
   }

   @Override
   public boolean propagatesSkylightDown(BlockState var1, BlockGetter var2, BlockPos var3) {
      return !var1.getValue(WATERLOGGED);
   }

   @Override
   public int getLightBlock(BlockState var1, BlockGetter var2, BlockPos var3) {
      return 0;
   }

   @Override
   public boolean useShapeForLightOcclusion(BlockState var1) {
      return false;
   }

   @Override
   public float getShadeBrightness(BlockState var1, BlockGetter var2, BlockPos var3) {
      return 1.0F;
   }

   @Override
   public FluidState getFluidState(BlockState var1) {
      return var1.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(var1);
   }

   @Override
   public BlockState updateShape(BlockState var1, Direction var2, BlockState var3, LevelAccessor var4, BlockPos var5, BlockPos var6) {
      if (var1.getValue(WATERLOGGED)) {
         var4.scheduleTick(var5, Fluids.WATER, Fluids.WATER.getTickDelay(var4));
      }

      return super.updateShape(var1, var2, var3, var4, var5, var6);
   }

   /** whether any of a shape's materials (base, secondary, face panels) gives off light */
   public static boolean hasLight(ShapeData d) {
      return hasLight(d.base(), d.sec(), d.panels());
   }

   public static boolean hasLight(BlockState base, BlockState sec, Panels panels) {
      return base != null && base.getLightEmission() > 0 || sec != null && sec.getLightEmission() > 0 || panels != null && panels.light() != null;
   }

   /** after a light material left a shape: its light goes out when no light material is left on it */
   public static void lightGone(net.minecraft.world.level.Level level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (level.getBlockEntity(pos) instanceof ShapeBE be && state.hasProperty(GLOW) && state.getValue(GLOW) && !hasLight(be.data())) {
         level.setBlock(pos, state.setValue(GLOW, Boolean.valueOf(false)), 3);
      }
   }

   /** the material that glows, for shaders: the base, or the secondary when only that one gives off light */
   public static BlockState glowMaterial(BlockState base, BlockState sec) {
      return sec != null && (base == null || base.getLightEmission() == 0) && sec.getLightEmission() > 0 ? sec : base;
   }

   /** the material of the parts that do not glow: the base, or the secondary when the base is the light */
   public static BlockState plainMaterial(BlockState base, BlockState sec) {
      return sec != null && base != null && base.getLightEmission() > 0 && sec.getLightEmission() == 0 ? sec : base;
   }

   static boolean emitsAny(ItemStack var0) {
      if (SawbenchMenu.emitsLight(ShapeItems.baseOf(var0))) {
         return true;
      } else {
         CompoundTag var1 = var0.getTag();
         BlockState var2 = var1 == null ? null : ShapeBE.readState(var1.getCompound("BlockEntityTag"), "Secondary");
         return var2 != null && SawbenchMenu.emitsLight(var2);
      }
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext var1) {
      ItemStack var2 = var1.getItemInHand();
      if (var1.getClass().getName().equals("nl.requios.effortlessbuilding.utilities.MyPlaceContext")) {
         // Effortless Building 3 would place blank shapes and wipe the rest of the stack. It takes no "cannot be placed" for an answer, but leaves this block out
         return net.minecraft.world.level.block.Blocks.STRUCTURE_VOID.defaultBlockState();
      }
      if (ShapeItems.dataOf(var2) == null) {
         // a mod that only knows "a shape" (wands, Botania's Astrolabe): it would put a stone roof tile there and take any shape for it
         return null;
      }
      boolean var3 = ShapeItems.glowOf(var2) && emitsAny(var2);
      return this.defaultBlockState()
         .setValue(WATERLOGGED, Boolean.valueOf(var1.getLevel().getFluidState(var1.getClickedPos()).getType() == Fluids.WATER))
         .setValue(GLOW, Boolean.valueOf(var3));
   }

   /** for mods that mine a whole vein: false when one is a shape and the other is not one of the same material */
   public static boolean sameMaterial(BlockGetter level, BlockPos one, BlockPos other) {
      ShapeBE a = level.getBlockEntity(one) instanceof ShapeBE be ? be : null, b = level.getBlockEntity(other) instanceof ShapeBE be ? be : null;
      return a == null || b == null ? a == b : a.data().base().getBlock() == b.data().base().getBlock();
   }

   /** the sound of the shape's material (the loaders call it from their own sound hook), or null */
   public static SoundType soundOf(LevelReader var2, BlockPos var3) {
      return var2.getBlockEntity(var3) instanceof ShapeBE var6 ? var6.data().base().getSoundType() : null;
   }

   private ItemStack stackFor(ShapeBE var1) {
      return ShapeItems.fromData(var1.data(), var1.getBlockState().getValue(GLOW));
   }

   @Override
   public ItemStack getCloneItemStack(BlockGetter var3, BlockPos var4, BlockState var1) {
      return var3.getBlockEntity(var4) instanceof ShapeBE var7 ? this.stackFor(var7) : super.getCloneItemStack(var3, var4, var1);
   }

   /** other mods place a shape without its item's own placing code: its data comes along all the same */
   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      ShapeData data = stack.getItem() instanceof ShapeItem ? ShapeItems.dataOf(stack) : null;
      if (data != null && level.getBlockEntity(pos) instanceof ShapeBE be) {
         be.setData(data);
         sendAgain(level, pos);
      }
   }

   /**
    * The client gets this shape once more a moment later. A player who breaks a shape and places another one right away has
    * NeoForge put back the old one's data on their screen, when the server has confirmed both; by then the new data was there already.
    */
   public static void sendAgain(Level level, BlockPos pos) {
      if (level instanceof net.minecraft.server.level.ServerLevel) {
         // (a click is worked on between two ticks, and confirmed at the end of the next one)
         level.scheduleTick(pos, GtnhArch.SHAPE.get(), 2);
      }
   }

   @Override
   public void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
      level.sendBlockUpdated(pos, state, state, 2);
   }

   /** the block a player mines when they hit a shape: its material; on a detail block that of the piece they look at */
   public static BlockState minedAs(BlockGetter level, BlockPos pos, Player player) {
      return level.getBlockEntity(pos) instanceof ShapeBE be ? minedAs(be.data(), pos, player) : null;
   }

   private static BlockState minedAs(ShapeData d, BlockPos pos, Player player) {
      if (d.shape() == 202 && d.sec() != null) {
         int[] boxes = gtnharch.geom.CarpGen.parse(d.extra());
         int piece = Detail.lookedAt(player, pos, boxes);
         if (piece >= 0 && boxes[piece * 7 + 6] == 1) {
            return d.sec();
         }
      }
      return d.base();
   }

   private record Mined(java.util.UUID player, BlockPos pos, long time) {
   }

   /** what the server asked the mining progress of last, which it does right before a player's own block breaks */
   private static Mined lastMined;

   /**
    * Whether the player mined this very shape. Area tools (FTB Ultimine, Tinkers' hammers) break the blocks around it too;
    * they cannot tell shapes of different materials apart, so those drop in any case instead of getting lost.
    */
   public static boolean minedByHand(Level level, BlockPos pos, Player player) {
      Mined last = lastMined;
      return last != null && last.pos.equals(pos) && last.time == level.getGameTime() && last.player.equals(player.getUUID());
   }

   /** a shape takes as long to mine as the block it is made of, with the same tools */
   @Override
   public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
      if (level instanceof Level world && !world.isClientSide) {
         lastMined = new Mined(player.getUUID(), pos.immutable(), world.getGameTime());
      }
      BlockState material = minedAs(level, pos, player);
      if (material != null && !(material.getBlock() instanceof ShapeBlock)) {
         try {
            return material.getDestroyProgress(player, level, pos);
         } catch (RuntimeException e) {
            // a block that looks for itself at the position
         }
      }
      return super.getDestroyProgress(state, player, level, pos);
   }

   /**
    * A player breaks a detail block: takes off the piece they look at instead of the whole block. Returns true when it
    * did (the block stays); the loaders call it from their break hook before the block is removed.
    * @param harvest whether the tool is good enough for the piece to drop
    */
   public static boolean breakDetailPiece(BlockState var1, Level var2, BlockPos var3, Player var4, boolean harvest) {
      if (var2.getBlockEntity(var3) instanceof ShapeBE var7 && var7.data().shape() == 202) {
         ItemStack var9 = Detail.breakPiece(var2, var3, var7, var4);
         if (var9 == null && var2.isClientSide && gtnharch.geom.CarpGen.parse(var7.data().extra()).length > 7) {
            // not clear which piece: the server knows, and may leave the others
            return true;
         }
         if (var9 != null) {
            if (!var2.isClientSide) {
               if (harvest && !var4.getAbilities().instabuild) {
                  Block.popResource(var2, var3, var9);
               }

               var2.levelEvent(2001, var3, Block.getId(var9.isEmpty() ? var1 : ShapeItems.baseOf(var9)));
               var2.getChunkSource().getLightEngine().checkBlock(var3);
            }

            return true;
         }
      }

      return false;
   }

   @Override
   public List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
      BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
      if (be == null && params.getOptionalParameter(LootContextParams.ORIGIN) != null) {
         // block breakers that do not hand the block entity over (GregTech's) ask while the block still stands
         be = params.getLevel().getBlockEntity(BlockPos.containing(params.getOptionalParameter(LootContextParams.ORIGIN)));
      }
      return be instanceof ShapeBE shape ? new java.util.ArrayList<>(List.of(this.stackFor(shape))) : new java.util.ArrayList<>();
   }
}
