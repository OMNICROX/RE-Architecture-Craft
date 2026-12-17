package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.render.schematic.ChunkCacheSchematic;
import fi.dy.masa.litematica.render.schematic.ChunkRendererSchematicVbo;
import fi.dy.masa.litematica.render.schematic.WorldRendererSchematic;
import fi.dy.masa.litematica.util.OverlayType;
import gtnharch.client.Schematics;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** the schematic's blocks: the layer a shape is drawn in, and the colored outline around what is missing */
@Mixin(value = ChunkRendererSchematicVbo.class, remap = false)
public abstract class ChunkRendererSchematicVboMixin {
   @Shadow
   protected ChunkCacheSchematic schematicWorldView;

   @Redirect(method = "renderBlocksAndOverlay", at = @At(value = "INVOKE", remap = true,
      target = "Lnet/minecraft/client/renderer/ItemBlockRenderTypes;getChunkRenderType(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/RenderType;"))
   private RenderType gtnharch$layer(BlockState state, BlockPos pos) {
      return Schematics.layer(this.schematicWorldView, pos, state, ItemBlockRenderTypes.getChunkRenderType(state));
   }

   @Redirect(method = "renderOverlay", at = @At(value = "INVOKE",
      target = "Lfi/dy/masa/litematica/render/schematic/WorldRendererSchematic;getModelForState"))
   private BakedModel gtnharch$outline(WorldRendererSchematic renderer, BlockState state, OverlayType type, BlockPos pos) {
      return Schematics.model(this.schematicWorldView, pos, state, renderer.getModelForState(state));
   }
}
