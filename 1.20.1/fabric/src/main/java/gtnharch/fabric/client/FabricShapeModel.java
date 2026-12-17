package gtnharch.fabric.client;

import gtnharch.client.ShapeModels;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.MaterialFinder;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fabric's block model for shapes (Fabric Rendering API): works out the render key from the world, then emits the
 * shared quads, each with the blend mode of its material's render type. Needs a renderer with the Fabric Rendering API:
 * Fabric's own, or Indium next to Sodium.
 */
public class FabricShapeModel implements BakedModel, FabricBakedModel {
   private final BakedModel fallback;
   /** [render type][0 = shaded by the renderer, with ambient occlusion; 1 = the same without; 2 = brings its shading along; 3 = emissive] */
   private final Map<RenderType, RenderMaterial[]> materials = new java.util.concurrent.ConcurrentHashMap<>();

   public FabricShapeModel(BakedModel fallback) {
      this.fallback = fallback;
   }

   @Override
   public boolean isVanillaAdapter() {
      return false;
   }

   @Override
   public void emitBlockQuads(BlockAndTintGetter level, BlockState state, BlockPos pos, Supplier<RandomSource> rand, RenderContext ctx) {
      ShapeModels.RenderKey key = ShapeModels.key(level, pos, null);
      if (key == null) {
         return;
      }
      gtnharch.client.SoftGlow.begin(level, pos, state);
      boolean shaders = gtnharch.client.ShaderShading.active();
      QuadEmitter emitter = ctx.getEmitter();
      for (Map.Entry<RenderType, List<BakedQuad>> e : ShapeModels.quads(key).entrySet()) {
         RenderMaterial[] mats = this.materials.computeIfAbsent(e.getKey(), FabricShapeModel::materials);
         for (BakedQuad quad : e.getValue()) {
            emitter.fromVanilla(quad, mats[ShapeModels.glows(quad) ? 3 : !quad.isShade() ? 2 : ShapeModels.smooth(quad) ? 0 : 1], null);
            if (shaders) {
               gtnharch.client.CurveNormals.begin(false);
               gtnharch.client.CurveNormals.add(quad.getVertices(), 0);
            }
            emitter.emit();
         }
      }
      gtnharch.client.CurveNormals.begin(false);
      gtnharch.client.SoftGlow.end();
   }

   private static RenderMaterial[] materials(RenderType type) {
      Renderer renderer = RendererAccess.INSTANCE.getRenderer();
      RenderMaterial[] out = new RenderMaterial[4];
      for (int i = 0; i < 4; i++) {
         MaterialFinder f = renderer.materialFinder().blendMode(BlendMode.fromRenderLayer(type));
         // said outright: left to the renderer, a shape with its glow on would lose the soft shadows on its other materials
         f.ambientOcclusion(i == 0 ? TriState.TRUE : TriState.FALSE).disableDiffuse(i >= 2).emissive(i == 3);
         out[i] = f.find();
      }
      return out;
   }

   @Override
   public void emitItemQuads(ItemStack stack, Supplier<RandomSource> rand, RenderContext ctx) {
      // shape items have their own model (ShapeItemModel)
   }

   @Override
   public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand) {
      return List.of();
   }

   @Override
   public boolean useAmbientOcclusion() {
      return true;
   }

   @Override
   public boolean isGui3d() {
      return false;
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
      return this.fallback.getParticleIcon();
   }

   @Override
   public ItemTransforms getTransforms() {
      return this.fallback.getTransforms();
   }

   @Override
   public ItemOverrides getOverrides() {
      return ItemOverrides.EMPTY;
   }
}
