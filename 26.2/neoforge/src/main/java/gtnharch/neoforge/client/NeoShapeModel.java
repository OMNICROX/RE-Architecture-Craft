package gtnharch.neoforge.client;

import gtnharch.ShapeBE;
import gtnharch.client.ShapeModels;
import java.util.ArrayList;
import java.util.List;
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

/** The shape block's model on NeoForge: the shared quads of the shape at the position, smoothly lit ones and the others as two parts. */
public class NeoShapeModel implements BlockStateModel {
   final BlockStateModel fallback;

   public NeoShapeModel(BlockStateModel fallback) {
      this.fallback = fallback;
   }

   @Override
   public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
      this.fallback.collectParts(random, output);
   }

   @Override
   public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
      ShapeModels.RenderKey key = ShapeModels.key(level, pos, null);
      return key != null ? key : this;
   }

   @Override
   public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
      ShapeModels.RenderKey key = ShapeModels.key(level, pos, null);
      if (key == null) {
         this.fallback.collectParts(random, parts);
         return;
      }
      ShapeModels.Baked baked = ShapeModels.quads(key);
      Material.Baked particle = new Material.Baked(ShapeModels.mat(key.base()).sprite(), false);
      int flat = baked.flat().cardinality();
      if (flat == 0 || flat == baked.quads().size()) {
         parts.add(new Part(baked.quads(), flat == 0, particle, baked.flags()));
         return;
      }
      // NeoForge reads the flag of each quad, Sodium only that of the part. Smooth first: NeoForge takes the block's from there
      for (boolean smooth : new boolean[]{true, false}) {
         List<BakedQuad> quads = new ArrayList<>();
         int flags = 0;
         for (int i = 0; i < baked.quads().size(); i++) {
            if (baked.flat().get(i) != smooth) {
               quads.add(baked.quads().get(i));
               flags |= baked.quads().get(i).materialInfo().flags();
            }
         }
         parts.add(new Part(quads, smooth, particle, flags));
      }
   }

   @Override
   public Material.Baked particleMaterial() {
      return this.fallback.particleMaterial();
   }

   @Override
   public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      if (level.getBlockEntity(pos) instanceof ShapeBE be && be.data() != null && be.data().base() != null) {
         return new Material.Baked(ShapeModels.mat(be.data().base()).sprite(), false);
      }
      return this.fallback.particleMaterial();
   }

   @Override
   public int materialFlags() {
      return BakedQuad.FLAG_TRANSLUCENT | BakedQuad.FLAG_ANIMATED;
   }

   @Override
   public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      int flags = ShapeModels.flagsAt(level, pos);
      return flags < 0 ? this.fallback.materialFlags() : flags;
   }

   record Part(List<BakedQuad> quads, boolean smooth, Material.Baked particleMaterial, int materialFlags) implements BlockStateModelPart {
      @Override
      public List<BakedQuad> getQuads(@Nullable Direction direction) {
         return direction == null ? this.quads : List.of();
      }

      @Override
      public boolean useAmbientOcclusion() {
         return this.smooth;
      }
   }
}
