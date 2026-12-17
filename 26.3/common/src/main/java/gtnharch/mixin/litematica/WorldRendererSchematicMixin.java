package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.render.schematic.WorldRendererSchematic;
import gtnharch.client.Schematics;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/** the schematic's blocks: a shape's model needs the position */
@Mixin(WorldRendererSchematic.class)
public abstract class WorldRendererSchematicMixin {
   @Redirect(method = "renderBlock", at = @At(value = "INVOKE",
      target = "Lfi/dy/masa/litematica/render/schematic/WorldRendererSchematic;getModelForState(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;"))
   private BlockStateModel gtnharch$shape(WorldRendererSchematic self, BlockState state, @Coerce Object renderer, BlockAndTintGetter level, BlockState same, BlockPos pos) {
      return Schematics.model(level, pos, state, self.getModelForState(state));
   }
}
