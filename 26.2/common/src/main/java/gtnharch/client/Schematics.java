package gtnharch.client;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import gtnharch.ShapeItem;
import gtnharch.ShapeItems;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What Litematica and its ports have to know about the shapes in a schematic. They go by the block state, which all shapes
 * share: here they get the model, the item and the count of the very shape at a position (see gtnharch.mixin.litematica).
 */
public final class Schematics {
   /** where the mod last looked in its schematic, as it then asks for the item by the block state alone; client thread */
   private static Level lookedIn;
   private static BlockPos lookedAt;
   private static final Map<List<Object>, Counted> COUNTED = new HashMap<>();

   private Schematics() {
   }

   public static boolean isShape(BlockState state) {
      return state.getBlock() == GtnhArch.SHAPE.get();
   }

   // ---- the see-through preview

   /** the model of the shape at a position, for a renderer that asks a model for its parts without saying where it stands */
   public static BlockStateModel model(BlockAndTintGetter level, BlockPos pos, BlockState state, BlockStateModel model) {
      ShapeModels.RenderKey key = isShape(state) ? ShapeModels.key(level, pos, null) : null;
      return key == null ? model : new Placed(ShapeModels.quads(key), new Material.Baked(ShapeModels.mat(key.base()).sprite(), false));
   }

   /** a shape's model as one part, whoever asks for it */
   private record Placed(ShapeModels.Baked baked, Material.Baked particleMaterial) implements BlockStateModel, BlockStateModelPart {
      @Override
      public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
         output.add(this);
      }

      @Override
      public List<BakedQuad> getQuads(Direction side) {
         return side == null ? this.baked.quads() : List.of();
      }

      @Override
      public boolean useAmbientOcclusion() {
         return true;
      }

      @Override
      public int materialFlags() {
         return this.baked.flags();
      }
   }

   // ---- pick block and easy place

   /** the mod reads a block of its schematic, before it asks for the item of that block */
   public static BlockState look(Level level, BlockPos pos) {
      lookedIn = level;
      lookedAt = pos.immutable();
      return level.getBlockState(pos);
   }

   /** the item the mod wants for a block, or null when it is no shape. Without a position it is the block it last looked at */
   public static ItemStack item(Level level, BlockPos pos, BlockState state, Player player) {
      if (state instanceof Counted c) {
         return c.item.copy();
      }
      if (!isShape(state)) {
         return null;
      }
      if (level != null && level.getBlockEntity(pos) instanceof ShapeBE) {
         look(level, pos);
      } else if (lookedIn == null || lookedIn.getBlockState(lookedAt) != state) {
         return ItemStack.EMPTY;
      }
      if (!(lookedIn.getBlockEntity(lookedAt) instanceof ShapeBE be)) {
         return ItemStack.EMPTY;
      }
      ItemStack item = ShapeItems.fromData(be.data(), state.getValue(ShapeBlock.GLOW));
      // the mod looks for this very item; one that only differs in its glow or the way round it was cut will do
      Inventory bag = player == null ? null : player.getInventory();
      if (bag != null && bag.findSlotMatchingItem(item) == -1) {
         for (ItemStack own : bag.getNonEquipmentItems()) {
            if (ShapeItems.sameShape(item, own)) {
               return own.copyWithCount(1);
            }
         }
      }
      return item;
   }

   /** the hand that holds the wanted shape, or null; the mod would take any shape for it */
   public static InteractionHand hand(Player player, ItemStack wanted) {
      if (ShapeItems.sameShape(player.getMainHandItem(), wanted)) {
         return InteractionHand.MAIN_HAND;
      }
      return player.getMainHandItem().isEmpty() && ShapeItems.sameShape(player.getOffhandItem(), wanted) ? InteractionHand.OFF_HAND : null;
   }

   /** easy place is about to click: for a shape, where it has to click so that the shape stands as in the schematic */
   public static BlockHitResult aim(Player player, InteractionHand hand, BlockHitResult hit) {
      if (lookedIn == null || !hit.getBlockPos().equals(lookedAt) || !(lookedIn.getBlockEntity(lookedAt) instanceof ShapeBE be)) {
         return hit;
      }
      // the mod hides a block state in the x of its click (blocks further than 2 off); a server that reads it would turn the shape
      Vec3 at = hit.getLocation();
      double x = at.x - lookedAt.getX();
      BlockHitResult plain = x < 2.0 ? hit : new BlockHitResult(new Vec3(lookedAt.getX() + x % 2.0, at.y, at.z), hit.getDirection(), lookedAt, hit.isInside());
      BlockHitResult better = ShapeItem.aim(player, hand, be.data(), plain);
      return better == null ? plain : better;
   }

   // ---- material lists

   /** a block as the mod should count it: every kind of shape by itself. The same kind gives the same object. */
   public static BlockState count(Level level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return isShape(state) && level.getBlockEntity(pos) instanceof ShapeBE be ? count(be.data(), state) : state;
   }

   public static BlockState count(ShapeData placed, BlockState built) {
      BlockState state = ShapeBlock.unturned(built);
      // a detail block is the same item whichever way round it stands
      ShapeData data = placed.upright(), next = data;
      for (int i = 0; i < 3 && data.shape() == 202; i++) {
         next = next.clockwise();
         data = next.extra().compareTo(data.extra()) < 0 ? next : data;
      }
      ShapeData kind = data;
      if (COUNTED.size() > 4000) {
         COUNTED.clear();
      }
      return COUNTED.computeIfAbsent(List.of(kind, state), k -> new Counted(state, ShapeItems.fromData(kind, state.getValue(ShapeBlock.GLOW))));
   }

   /** stands for one kind of shape in the mod's tables, never in a world */
   private static final class Counted extends BlockState {
      private final ItemStack item;

      Counted(BlockState state, ItemStack item) {
         super(state.getBlock(), state.getValues().map(Property.Value::property).toArray(Property<?>[]::new), state.getValues().map(Property.Value::value).toArray(Comparable<?>[]::new));
         this.item = item;
      }

      @Override
      public <T extends Comparable<T>, V extends T> BlockState setValue(Property<T> property, V value) {
         return this;
      }
   }
}
