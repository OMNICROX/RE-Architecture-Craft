package gtnharch.neoforge.bg2;

import com.direwolf20.buildinggadgets2.common.blockentities.RenderBlockBE;
import com.direwolf20.buildinggadgets2.common.items.BaseGadget;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import gtnharch.client.ShapeModels;
import gtnharch.neoforge.client.ShapeBakedModel;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;

/** Client side of {@link Bg2Shapes}: the gadgets' see-through preview and the blocks growing into place. */
public final class Bg2Preview {
   private static BlockAndTintGetter level;
   private static BlockPos pos;

   private Bg2Preview() {
   }

   /** the shape the player's gadget is set to */
   public static ShapeData picked() {
      return Minecraft.getInstance().player == null ? null : Bg2Shapes.picked(BaseGadget.getGadget(Minecraft.getInstance().player));
   }

   public static void drawing(BlockAndTintGetter in, BlockPos at) {
      level = in;
      pos = at;
   }

   /** the layers of the shape being drawn: only those it has something in */
   public static ChunkRenderTypeSet layers() {
      ShapeModels.RenderKey key = level == null ? null : ShapeModels.key(level, pos, null);
      return key == null ? ChunkRenderTypeSet.none() : ChunkRenderTypeSet.of(ShapeModels.quads(key).keySet());
   }

   public static void beginGrowing(RenderBlockBE be) {
      if (be.blockEntityData != null && Bg2Shapes.isShape(be.renderBlock) && be.renderBlock == be.targetBlock) {
         ShapeBakedModel.standIn = ShapeModels.quads(ShapeModels.alone(ShapeBE.readData(be.blockEntityData), be.renderBlock.getValue(gtnharch.ShapeBlock.GLOW)));
      }
   }

   public static void endGrowing() {
      ShapeBakedModel.standIn = null;
   }
}
