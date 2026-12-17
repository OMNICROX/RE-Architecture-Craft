package gtnharch.client;

import gtnharch.SawbenchBlock;
import gtnharch.geom.ObjModel;
import gtnharch.geom.T3;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;

public class SawbenchModel implements BakedModel {
   volatile List<BakedQuad> quads;
   TextureAtlasSprite wood;
   final BakedModel fb;
   final int turn;

   public SawbenchModel(int var1, BakedModel var2) {
      this.turn = var1;
      this.fb = var2;
   }

   /** null while the textures are loaded again, see {@link Ctm#sprite} */
   static TextureAtlasSprite sprite(String var0) {
      try {
         return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.fromNamespaceAndPath("gtnh_arch", "block/" + var0));
      } catch (IllegalStateException e) {
         return null;
      }
   }

   synchronized List<BakedQuad> quads() {
      if (this.quads != null) {
         return this.quads;
      } else {
         ArrayList var1 = new ArrayList();
         TextureAtlasSprite var2 = sprite("sawbench_metal");
         this.wood = sprite("sawbench_wood");
         if (var2 == null || this.wood == null) {
            return List.of();
         }
         T3 var3 = T3.of(0, this.turn, 0.0);
         ObjModel var4 = ObjModel.get("sawbench");
         if (var4.faces != null) {
            for (ObjModel.FaceData var8 : var4.faces) {
               TextureAtlasSprite var9 = var8.texture == 1 ? var2 : this.wood;

               ShapeModels.MatInfo mat = new ShapeModels.MatInfo(var9, net.minecraft.client.renderer.RenderType.solid(), false, false, true, false);
               for (gtnharch.geom.Mesh.Face face : ObjModel.part(var8, var3).faces) {
                  var1.add(ShapeModels.quad(face, new int[]{0, 1, 2, face.count() == 4 ? 3 : 2}, mat, -1));
               }
            }
         }

         this.quads = var1;
         return var1;
      }
   }

   @Override
   public List<BakedQuad> getQuads(BlockState var1, Direction var2, RandomSource var3) {
      return var2 == null ? this.quads() : List.of();
   }

   @Override
   public boolean useAmbientOcclusion() {
      return true;
   }

   @Override
   public boolean isGui3d() {
      return true;
   }

   @Override
   public boolean usesBlockLight() {
      return true;
   }

   @Override
   public boolean isCustomRenderer() {
      return false;
   }

   @Override
   public TextureAtlasSprite getParticleIcon() {
      this.quads();
      return this.wood != null ? this.wood : this.fb.getParticleIcon();
   }

   @Override
   public ItemOverrides getOverrides() {
      return ItemOverrides.EMPTY;
   }

   @Override
   public ItemTransforms getTransforms() {
      return this.fb.getTransforms();
   }

   static int turn(BlockState var0) {
      return SawbenchBlock.turn(var0.getValue(SawbenchBlock.FACING));
   }
}
