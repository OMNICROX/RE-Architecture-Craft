package gtnharch;

import gtnharch.geom.Placement;
import gtnharch.geom.V3;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Face Panel (registry name "cladding", its name until 1.5.6). Used on a face of a flat-faced shape it covers
 * that side of the shape with its material; each of the six sides can carry one. See {@link Panels}.
 */
public class CladdingItem extends Item {
   public CladdingItem(Properties var1) {
      super(var1);
   }

   @Override
   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      if (!(level.getBlockEntity(ctx.getClickedPos()) instanceof ShapeBE be)) {
         return InteractionResult.PASS;
      }
      ShapeData data = be.data();
      Player player = ctx.getPlayer();
      if (!Panels.allowed(data.shape())) {
         if (level.isClientSide() && player != null) {
            player.sendOverlayMessage(Component.literal("Face panels only go on shapes with flat faces").withStyle(ChatFormatting.GRAY));
         }
         return InteractionResult.FAIL;
      }
      V3 h = ToolItems.hit(ctx);
      int side = Panels.sideAt(data, h.x + 0.5, h.y + 0.5, h.z + 0.5);
      BlockState material = ShapeItems.claddingMaterial(ctx.getItemInHand());
      if (side < 0 || data.panels().get(side) == material) {
         return InteractionResult.PASS;
      }
      if (!level.isClientSide()) {
         if (!gtnharch.platform.Platform.allowed(level, ctx.getClickedPos(), level.getBlockState(ctx.getClickedPos()), player)) {
            return InteractionResult.FAIL;
         }
         boolean creative = player != null && player.getAbilities().instabuild;
         BlockState old = data.panels().get(side);
         if (old != null && !creative) {
            Block.popResource(level, ctx.getClickedPos(), ShapeItems.cladding(old, 1));
         }
         be.setData(data.withPanels(data.panels().with(side, material)));
         if (!creative) {
            ctx.getItemInHand().shrink(1);
         }
         // a panel made of a light lights up; the Glow Brush still turns the light off and on
         BlockState state = level.getBlockState(ctx.getClickedPos());
         if (material.getLightEmission() > 0 && state.hasProperty(ShapeBlock.GLOW) && !state.getValue(ShapeBlock.GLOW)) {
            level.setBlock(ctx.getClickedPos(), state.setValue(ShapeBlock.GLOW, Boolean.valueOf(true)), 3);
         } else if (old != null && old.getLightEmission() > 0) {
            // a light panel was swapped for a plain one
            ShapeBlock.lightGone(level, ctx.getClickedPos());
         }
         material.getSounds(level).placeSound().ifPresent(s -> level.playSound(null, ctx.getClickedPos(), s, net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.1F));
      }
      return InteractionResult.SUCCESS;
   }

   @Override
   public void appendHoverText(ItemStack var1, net.minecraft.world.item.Item.TooltipContext var2, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> var3, TooltipFlag var4) {
      var3.accept(ShapeItems.claddingMaterial(var1).getBlock().getName().withStyle(ChatFormatting.GRAY));
      var3.accept(Component.literal("Use on a face of a shape to cover that side").withStyle(ChatFormatting.DARK_GRAY));
      var3.accept(Component.literal("Sneak + Chisel takes it off again").withStyle(ChatFormatting.DARK_GRAY));
   }
}
