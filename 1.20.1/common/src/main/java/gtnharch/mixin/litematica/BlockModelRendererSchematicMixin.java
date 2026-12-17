package gtnharch.mixin.litematica;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fi.dy.masa.litematica.render.schematic.BlockModelRendererSchematic;
import gtnharch.client.Schematics;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** the schematic's blocks: a shape's model needs the position */
@Mixin(value = BlockModelRendererSchematic.class, remap = false)
public abstract class BlockModelRendererSchematicMixin {
   @ModifyVariable(method = "renderModel", at = @At("HEAD"), argsOnly = true)
   private BakedModel gtnharch$shape(BakedModel model, BlockAndTintGetter level, BakedModel same, BlockState state, BlockPos pos, PoseStack pose, VertexConsumer out, long seed) {
      return Schematics.model(level, pos, state, model);
   }
}
