package gtnharch;

import gtnharch.geom.Placement;
import gtnharch.geom.V3;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class ShapeItem extends BlockItem {
   public ShapeItem(Properties var1) {
      super(GtnhArch.SHAPE.get(), var1);
   }

   @Override
   public InteractionResult useOn(UseOnContext var1) {
      int var2 = Detail.codeOf(var1.getItemInHand());
      return var2 >= 0 && exact(var1) == null ? Detail.use(var1, var2) : super.useOn(var1);
   }

   /**
    * The data of a stack that says itself how its shape stands, or null. No shape item of ours does: these are made of a whole
    * block entity, by a creative player (pick block with Ctrl) or a tool of theirs that pastes a building block by block.
    */
   private static CompoundTag exact(UseOnContext context) {
      CompoundTag all = StackTag.get(context.getItemInHand()), tag = all == null ? null : all.getCompoundOrEmpty("BlockEntityTag");
      return tag != null && tag.contains("side") && context.getPlayer() != null && context.getPlayer().getAbilities().instabuild ? tag : null;
   }

   @Override
   protected BlockState getPlacementState(BlockPlaceContext context) {
      BlockState state = super.getPlacementState(context);
      CompoundTag exact = state == null ? null : exact(context);
      return exact == null ? state : ShapeBlock.turned(state, ShapeBE.turnOf(exact));
   }

   /** how the shape will stand when it is placed like this */
   private static Placement.Result turned(BlockPlaceContext context) {
      CompoundTag exact = exact(context);
      if (exact != null) {
         return new Placement.Result(Math.floorMod(exact.getByteOr("side", (byte) 0), 6), Math.floorMod(exact.getByteOr("turn", (byte) 0), 4), Math.max(-8, Math.min(8, exact.getByteOr("offsetX", (byte) 0))));
      }
      BlockPos pos = context.getClickedPos();
      Vec3 hit = context.getClickLocation();
      V3 at = new V3(hit.x - (double)pos.getX() - 0.5, hit.y - (double)pos.getY() - 0.5, hit.z - (double)pos.getZ() - 0.5);
      ShapeData beside = context.getLevel().getBlockEntity(pos.relative(context.getClickedFace().getOpposite())) instanceof ShapeBE be ? be.data() : null;
      boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
      return orient(ShapeItems.shapeOf(context.getItemInHand()), context.getClickedFace().get3DDataValue(), at, sneaking, beside);
   }

   /** asks with the shape's own outline whether someone stands in the way; the block alone would say "a whole block" */
   @Override
   protected boolean canPlace(BlockPlaceContext context, BlockState state) {
      ShapeData data = ShapeItems.dataOf(context.getItemInHand());
      if (data == null) {
         return super.canPlace(context, state);
      }

      Placement.Result to = turned(context);
      ShapeData placed = new ShapeData(data.shape(), to.side(), to.turn(), to.offX(), 0, data.base(), data.sec(), data.extra(), data.panels());
      BlockPos pos = context.getClickedPos();
      return (!this.mustSurvive() || state.canSurvive(context.getLevel(), pos))
         && context.getLevel().isUnobstructed(null, ShapeBlock.shapeFor(placed).move((double)pos.getX(), (double)pos.getY(), (double)pos.getZ()));
   }

   @Override
   public InteractionResult place(BlockPlaceContext var1) {
      if (ShapeItems.dataOf(var1.getItemInHand()) == null) {
         return InteractionResult.FAIL;
      }
      BlockPos var6 = var1.getClickedPos();
      Level var11 = var1.getLevel();
      Placement.Result var18 = turned(var1);
      CompoundTag exact = exact(var1);
      int disconnected = exact == null ? 0 : exact.getIntOr("Disconnected", 0) & 63;
      InteractionResult var16 = super.place(var1);
      BlockEntity var2;
      // on both sides: the client shows the block at once, so it has to turn it the same way without waiting for the server
      if (var16.consumesAction() && (var2 = var11.getBlockEntity(var6)) instanceof ShapeBE) {
         ShapeBE var17 = (ShapeBE)var2;
         ShapeData var19 = var17.data();
         var17.setData(new ShapeData(var19.shape(), var18.side(), var18.turn(), var18.offX(), disconnected, var19.base(), var19.sec(), var19.extra(), var19.panels()));
      }

      return var16;
   }

   /**
    * The game loads a placed block's item data on the server only. Until the server's answer came, the client showed
    * every new shape as a stone roof tile, so it gets its data from the item here too (before the place sound, which
    * depends on the material).
    */
   @Override
   protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
      if (!super.placeBlock(context, state)) {
         return false;
      }

      ShapeData data = ShapeItems.dataOf(context.getItemInHand());
      if (data != null && context.getLevel().isClientSide() && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof ShapeBE be) {
         be.setData(data);
      }

      return true;
   }

   /**
    * Where this player has to click on the (empty) place of the hit so that the shape in their hand ends up standing like the
    * wanted one, or at least looking like it. The given hit is the first choice, null when no click does.
    */
   public static BlockHitResult aim(Player player, InteractionHand hand, ShapeData want, BlockHitResult hit) {
      ItemStack stack = player.getItemInHand(hand);
      int code = Detail.codeOf(stack);
      BlockPos pos = hit.getBlockPos();
      // pieces of detail blocks go by sixteenths, everything else by which part of the face is clicked
      double[] spots = code >= 0 ? new double[]{0.0, 0.125, 0.25, 0.375, 0.5, 0.625, 0.75, 0.875, 1.0}
         : new double[]{0.02, 0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 0.98};
      // never on a line between two parts of the face: the click is rounded on its way to the server and could end up on the other side
      double off = code >= 0 ? 0.0 : 0.003;
      List<BlockHitResult> clicks = new ArrayList<>(List.of(hit));
      for (Direction side : Direction.values()) {
         for (double x : spots) {
            for (double y : spots) {
               for (double z : spots) {
                  clicks.add(new BlockHitResult(new Vec3(pos.getX() + x + off, pos.getY() + y + off * 2.0, pos.getZ() + z + off * 3.0), side, pos, false));
               }
            }
         }
      }
      Map<Placement.Result, BlockHitResult> ways = new LinkedHashMap<>();
      for (BlockHitResult click : clicks) {
         if (code >= 0) {
            if (Detail.stands(click, code, want)) {
               return click;
            }
         } else {
            ways.putIfAbsent(turned(new BlockPlaceContext(player, hand, stack, click)), click);
         }
      }
      BlockHitResult exact = ways.get(new Placement.Result(want.side(), want.turn(), want.offX()));
      if (exact != null || code >= 0) {
         return exact;
      }
      for (Map.Entry<Placement.Result, BlockHitResult> way : ways.entrySet()) {
         Placement.Result r = way.getKey();
         ShapeData data = new ShapeData(want.shape(), r.side(), r.turn(), r.offX(), 0, want.base(), want.sec(), want.extra(), want.panels());
         if (want.panels().isEmpty() && ShapeBlock.sameForm(data, want)) {
            return way.getValue();
         }
      }
      return null;
   }

   public static Placement.Result orient(int var0, int var1, V3 var2, boolean var3, ShapeData var4) {
      return var0 >= 200 || var0 < 0
         ? new Placement.Result(0, 0, 0)
         : Placement.orient(
            var0,
            var1,
            var2,
            var3,
            var4 != null && var4.shape() < 200 ? var4.shape() : -1,
            var4 == null ? 0 : var4.side(),
            var4 == null ? 0 : var4.turn(),
            var4 == null ? 0 : var4.offX()
         );
   }

   @Override
   public Component getName(ItemStack var1) {
      int var2 = Detail.codeOf(var1);
      if (var2 >= 0) {
         return Component.literal(Detail.name(var2));
      } else {
         int var3 = ShapeItems.shapeOf(var1);
         String var4 = ShapeItems.title(var3);
         if (var3 == 202) {
            String var5 = DetailNames.describe(var1);
            if (var5 != null) {
               return Component.literal(var4 + " (" + var5 + ")");
            }
         }

         return Component.translatableWithFallback("shape.gtnh_arch." + var3, var4);
      }
   }

   @Override
   public void appendHoverText(ItemStack var1, net.minecraft.world.item.Item.TooltipContext var2, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> var3, TooltipFlag var4) {
      BlockState var5 = ShapeItems.baseOf(var1);
      var3.accept(var5.getBlock().getName().withStyle(ChatFormatting.GRAY));
      BlockState var6 = ShapeItems.secondaryOf(var1);
      if (var6 != null) {
         var3.accept(Component.literal("+ ").append(var6.getBlock().getName()).withStyle(ChatFormatting.DARK_GRAY));
      }

      if (ShapeItems.glowOf(var1)) {
         var3.accept(Component.literal("Glow").withStyle(ChatFormatting.YELLOW));
      }
   }
}
