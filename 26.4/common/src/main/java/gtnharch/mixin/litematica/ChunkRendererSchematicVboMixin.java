package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.render.IWorldSchematicRenderer;
import fi.dy.masa.litematica.render.schematic.cache.ChunkCacheSchematic;
import fi.dy.masa.litematica.render.schematic.ChunkRendererSchematicVbo;
import fi.dy.masa.litematica.util.OverlayType;
import gtnharch.client.Schematics;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** the colored outline around the schematic's blocks that are missing */
@Mixin(ChunkRendererSchematicVbo.class)
public abstract class ChunkRendererSchematicVboMixin {
   @Shadow
   protected ChunkCacheSchematic schematicWorldView;

   @Redirect(method = "renderOverlay", at = @At(value = "INVOKE",
      target = "Lfi/dy/masa/litematica/render/IWorldSchematicRenderer;getModelParts(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/util/RandomSource;)Ljava/util/List;"))
   private List<BlockStateModelPart> gtnharch$outline(IWorldSchematicRenderer renderer, BlockPos inChunk, BlockState state, RandomSource random, OverlayType type, BlockPos pos) {
      BlockStateModel shape = Schematics.model(this.schematicWorldView, pos, state, null);
      if (shape == null) {
         return renderer.getModelParts(inChunk, state, random);
      }
      List<BlockStateModelPart> parts = new ArrayList<>();
      shape.collectParts(random, parts);
      return parts;
   }
}
