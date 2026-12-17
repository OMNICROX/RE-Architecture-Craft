package gtnharch.neoforge.bg2;

import com.direwolf20.buildinggadgets2.common.blockentities.RenderBlockBE;
import com.direwolf20.buildinggadgets2.common.items.BaseGadget;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import gtnharch.client.ShapeAtModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Client side of {@link Bg2Shapes}: the gadgets' see-through preview and the blocks growing into place. */
public final class Bg2Preview {
   /** the shape being drawn; null when the client does not know it, then nothing is drawn */
   private static ShapeData shape;
   private static boolean glow;

   private Bg2Preview() {
   }

   /** the shape the player's gadget is set to */
   public static ShapeData picked() {
      return Minecraft.getInstance().player == null ? null : Bg2Shapes.picked(BaseGadget.getGadget(Minecraft.getInstance().player));
   }

   public static void drawing(BlockEntity be) {
      shape = be instanceof ShapeBE s ? s.data() : null;
      glow = shape != null && be.getBlockState().getValue(gtnharch.ShapeBlock.GLOW);
   }

   public static void growing(BlockEntity be) {
      shape = be instanceof RenderBlockBE r && r.blockEntityData != null && r.renderBlock == r.targetBlock ? ShapeBE.readData(r.blockEntityData) : null;
      glow = shape != null && Bg2Shapes.isShape(((RenderBlockBE) be).renderBlock) && ((RenderBlockBE) be).renderBlock.getValue(gtnharch.ShapeBlock.GLOW);
   }

   public static BlockStateModel model() {
      return ShapeAtModel.of(shape, glow);
   }
}
