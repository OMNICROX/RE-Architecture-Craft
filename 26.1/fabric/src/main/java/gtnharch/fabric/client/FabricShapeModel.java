package gtnharch.fabric.client;

import gtnharch.ShapeBE;
import gtnharch.client.ShapeModels;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModel;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Fabric's block model for shapes (Fabric Rendering API): works out the render key from the world, then emits the
 * shared quads; sloped and glowing faces go without ambient occlusion, glowing faces are emissive.
 */
public class FabricShapeModel implements BlockStateModel, FabricBlockStateModel {
   private final BlockStateModel fallback;

   public FabricShapeModel(BlockStateModel fallback) {
      this.fallback = fallback;
   }

   @Override
   public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cullTest) {
      ShapeModels.RenderKey key = ShapeModels.key(level, pos, null);
      if (key == null) {
         return;
      }
      gtnharch.client.SoftGlow.begin(level, pos, state);
      ShapeModels.Baked baked = ShapeModels.quads(key);
      List<BakedQuad> quads = baked.quads();
      for (int i = 0; i < quads.size(); i++) {
         BakedQuad quad = quads.get(i);
         emitter.fromBakedQuad(quad);
         // said outright: left to the renderer, a shape with its glow on would lose the soft shadows on its other materials
         emitter.ambientOcclusion(baked.flat().get(i) ? TriState.FALSE : TriState.TRUE);
         if (quad.materialInfo().lightEmission() > 0) {
            emitter.emissive(true);
         }
         int[] colors = baked.colors()[i];
         if (colors != null) {
            emitter.color(colors[0], colors[1], colors[2], colors[3]);
         }
         int[] corners = baked.corners()[i];
         for (int c = 0; corners != null && c < 4; c++) {
            emitter.normal(c, (byte) corners[c] / 127.0F, (byte) (corners[c] >> 8) / 127.0F, (byte) (corners[c] >> 16) / 127.0F);
         }
         emitter.emit();
      }
      gtnharch.client.SoftGlow.end();
   }

   @Override
   public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
      ShapeModels.RenderKey key = ShapeModels.key(level, pos, null);
      return key != null ? key : this;
   }

   @Override
   public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      if (level.getBlockEntity(pos) instanceof ShapeBE be && be.data() != null && be.data().base() != null) {
         return new Material.Baked(ShapeModels.mat(be.data().base()).sprite(), false);
      }
      return this.fallback.particleMaterial();
   }

   @Override
   public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
      int flags = ShapeModels.flagsAt(level, pos);
      return flags < 0 ? this.fallback.materialFlags() : flags;
   }

   @Override
   public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
      // only reached by code that has no world position (e.g. a falling or moving block): draw nothing special
      this.fallback.collectParts(random, output);
   }

   @Override
   public Material.Baked particleMaterial() {
      return this.fallback.particleMaterial();
   }

   @Override
   public int materialFlags() {
      return BakedQuad.FLAG_TRANSLUCENT | BakedQuad.FLAG_ANIMATED;
   }
}
