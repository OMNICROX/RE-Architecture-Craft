package gtnharch;

import gtnharch.geom.Placement;
import gtnharch.geom.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class ToolItems {
   static V3 hit(UseOnContext var0) {
      BlockPos var1 = var0.getClickedPos();
      Vec3 var2 = var0.getClickLocation();
      return new V3(
         var2.x - (double)var1.getX() - 0.5, var2.y - (double)var1.getY() - 0.5, var2.z - (double)var1.getZ() - 0.5
      );
   }

   /** the shape's own side whose face was clicked, for face panels */
   static int panelSide(ShapeData data, UseOnContext ctx) {
      V3 h = hit(ctx);
      return Panels.sideAt(data, h.x + 0.5, h.y + 0.5, h.z + 0.5);
   }

   public static class Chisel extends Item {
      public Chisel(Properties var1) {
         super(var1);
      }

      @Override
      public InteractionResult useOn(UseOnContext var1) {
         Level var2 = var1.getLevel();
         if (!(var2.getBlockEntity(var1.getClickedPos()) instanceof ShapeBE var3)) {
            return InteractionResult.PASS;
         } else {
            if (!var2.isClientSide) {
               if (!gtnharch.platform.Platform.allowed(var2, var1.getClickedPos(), var2.getBlockState(var1.getClickedPos()), var1.getPlayer())) {
                  return InteractionResult.FAIL;
               }
               ShapeData var12 = var3.data();
               int var5 = Placement.zoneHit(var1.getClickedFace().get3DDataValue(), ToolItems.hit(var1));
               if (var1.getPlayer() != null && var1.getPlayer().isShiftKeyDown() && Panels.allowed(var12.shape()) && !var12.panels().isEmpty()) {
                  // sneaking: only ever take a panel off
                  var5 = -1;
               }

               if (var5 >= 0) {
                  int var6 = var12.disc() ^ 1 << var5;
                  var3.setData(new ShapeData(var12.shape(), var12.side(), var12.turn(), var12.offX(), var6, var12.base(), var12.sec(), var12.extra(), var12.panels()));
                  BlockPos var7 = var1.getClickedPos().relative(Direction.from3DDataValue(var5));
                  if (var2.getBlockEntity(var7) instanceof ShapeBE var8 && gtnharch.platform.Platform.allowed(var2, var7, var2.getBlockState(var7), var1.getPlayer())) {
                     ShapeData var13 = var8.data();
                     int var10 = 1 << (var5 ^ 1);
                     int var11 = (var6 & 1 << var5) != 0 ? var13.disc() | var10 : var13.disc() & ~var10;
                     var8.setData(new ShapeData(var13.shape(), var13.side(), var13.turn(), var13.offX(), var11, var13.base(), var13.sec(), var13.extra(), var13.panels()));
                  }
               } else if (Panels.allowed(var12.shape()) && !var12.panels().isEmpty()
                  && panelSide(var12, var1) >= 0 && var12.panels().get(panelSide(var12, var1)) != null) {
                  int face = panelSide(var12, var1);
                  if (var1.getPlayer() == null || !var1.getPlayer().getAbilities().instabuild) {
                     Block.popResource(var2, var1.getClickedPos(), ShapeItems.cladding(var12.panels().get(face), 1));
                  }

                  var3.setData(var12.withPanels(var12.panels().with(face, null)));
                  // the light came off with the panel
                  ShapeBlock.lightGone(var2, var1.getClickedPos());
               } else if (var12.shape() != 202 && var12.sec() != null) {
                  // (a detail block's second material belongs to its pieces, it does not come off)
                  if (var1.getPlayer() == null || !var1.getPlayer().getAbilities().instabuild) {
                     Block.popResource(var2, var1.getClickedPos(), ShapeItems.cladding(var12.sec(), 1));
                  }

                  var3.setData(new ShapeData(var12.shape(), var12.side(), var12.turn(), var12.offX(), var12.disc(), var12.base(), null, var12.extra(), var12.panels()));
                  ShapeBlock.lightGone(var2, var1.getClickedPos());
               }
            }

            return InteractionResult.sidedSuccess(var2.isClientSide);
         }
      }
   }

   public static class GlowBrush extends Item {
      public GlowBrush(Properties var1) {
         super(var1);
      }

      @Override
      public InteractionResult useOn(UseOnContext var1) {
         Level var2 = var1.getLevel();
         BlockState var3 = var2.getBlockState(var1.getClickedPos());
         if (!var3.is(GtnhArch.SHAPE.get())) {
            return InteractionResult.PASS;
         } else {
            boolean var4 = var1.getPlayer() == null || !var1.getPlayer().isShiftKeyDown();
            if (!var2.isClientSide && var3.getValue(ShapeBlock.GLOW) != var4) {
               if (!gtnharch.platform.Platform.allowed(var2, var1.getClickedPos(), var3, var1.getPlayer())) {
                  return InteractionResult.FAIL;
               }
               var2.setBlock(var1.getClickedPos(), var3.setValue(ShapeBlock.GLOW, Boolean.valueOf(var4)), 3);
            }

            return InteractionResult.sidedSuccess(var2.isClientSide);
         }
      }
   }

   public static class Hammer extends Item {
      public Hammer(Properties var1) {
         super(var1);
      }

      @Override
      public InteractionResult useOn(UseOnContext var1) {
         if (!(var1.getLevel().getBlockEntity(var1.getClickedPos()) instanceof ShapeBE var2)) {
            return InteractionResult.PASS;
         } else {
            if (!var1.getLevel().isClientSide) {
               if (!gtnharch.platform.Platform.allowed(var1.getLevel(), var1.getClickedPos(), var1.getLevel().getBlockState(var1.getClickedPos()), var1.getPlayer())) {
                  return InteractionResult.FAIL;
               }
               ShapeData var8 = var2.data();
               int var4 = var8.side();
               int var5 = var8.turn();
               int var6 = var8.offX();
               Player var7 = var1.getPlayer();
               if (var7 != null && var7.isShiftKeyDown()) {
                  var4 = (var4 + 1) % 6;
               } else {
                  if (var6 != 0) {
                     var6 = -var6;
                  }

                  if (var6 >= 0) {
                     var5 = (var5 + 1) % 4;
                  }
               }

               var2.setData(new ShapeData(var8.shape(), var4, var5, var6, var8.disc(), var8.base(), var8.sec(), var8.extra(), var8.panels()));
            }

            return InteractionResult.sidedSuccess(var1.getLevel().isClientSide);
         }
      }
   }
}
