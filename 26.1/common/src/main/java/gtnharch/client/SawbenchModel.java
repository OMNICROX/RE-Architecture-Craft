package gtnharch.client;

import gtnharch.geom.ObjModel;
import gtnharch.geom.T3;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/** The sawbench's block model, built from its OBJ mesh: one per facing (turn 0..3). */
public class SawbenchModel implements BlockStateModel, BlockStateModelPart {
   volatile List<BakedQuad> quads;
   final int turn;

   public SawbenchModel(int turn) {
      this.turn = turn;
   }

   /** null while the textures are loaded again, see {@link Ctm#sprite} */
   static TextureAtlasSprite sprite(String name) {
      try {
         return Minecraft.getInstance()
         .getAtlasManager()
         .getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS)
         .getSprite(Identifier.fromNamespaceAndPath("gtnh_arch", "block/" + name));
      } catch (IllegalStateException e) {
         return null;
      }
   }

   static BakedQuad.MaterialInfo info(TextureAtlasSprite sprite) {
      return BakedQuad.MaterialInfo.of(new Material.Baked(sprite, false), sprite.transparency(), -1, true, 0);
   }

   public synchronized List<BakedQuad> quads() {
      if (this.quads != null) {
         return this.quads;
      }
      List<BakedQuad> out = new ArrayList<>();
      TextureAtlasSprite metalSprite = sprite("sawbench_metal"), woodSprite = sprite("sawbench_wood");
      if (metalSprite == null || woodSprite == null) {
         return List.of();
      }
      BakedQuad.MaterialInfo metal = info(metalSprite);
      BakedQuad.MaterialInfo wood = info(woodSprite);
      T3 t = T3.of(0, this.turn, 0.0);
      ObjModel obj = ObjModel.get("sawbench");
      if (obj.faces != null) {
         for (ObjModel.FaceData face : obj.faces) {
            BakedQuad.MaterialInfo mat = face.texture == 1 ? metal : wood;
            ShapeModels.MatInfo look = new ShapeModels.MatInfo(mat.sprite(), mat, false, false, true, false);
            for (gtnharch.geom.Mesh.Face part : ObjModel.part(face, t).faces) {
               out.add(ShapeModels.quad(part, new int[]{0, 1, 2, part.count() == 4 ? 3 : 2}, look, -1));
            }
         }
      }
      this.quads = List.copyOf(out);
      return this.quads;
   }

   @Override
   public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
      output.add(this);
   }

   @Override
   public List<BakedQuad> getQuads(@Nullable Direction direction) {
      return direction == null ? this.quads() : List.of();
   }

   @Override
   public boolean useAmbientOcclusion() {
      return true;
   }

   @Override
   public Material.Baked particleMaterial() {
      TextureAtlasSprite wood = sprite("sawbench_wood");
      return new Material.Baked(wood != null ? wood : ShapeModels.mat(net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState()).sprite(), false);
   }

   @Override
   public int materialFlags() {
      return 0;
   }
}
