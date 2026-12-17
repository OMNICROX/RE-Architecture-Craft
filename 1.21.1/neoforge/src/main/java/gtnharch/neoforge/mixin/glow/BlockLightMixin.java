package gtnharch.neoforge.mixin.glow;

import gtnharch.client.SoftGlow;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Holds the light on a shape of plain material with its glow brushed on to what {@link SoftGlow} allows. */
@Mixin(ModelBlockRenderer.class)
public abstract class BlockLightMixin {
   @ModifyVariable(method = "putQuadData", at = @At("HEAD"), ordinal = 0, argsOnly = true)
   private int gtnh_arch$light0(int light, BlockAndTintGetter level, BlockState state, BlockPos pos) {
      return SoftGlow.apply(light, SoftGlow.at(level, pos, state));
   }

   @ModifyVariable(method = "putQuadData", at = @At("HEAD"), ordinal = 1, argsOnly = true)
   private int gtnh_arch$light1(int light, BlockAndTintGetter level, BlockState state, BlockPos pos) {
      return SoftGlow.apply(light, SoftGlow.at(level, pos, state));
   }

   @ModifyVariable(method = "putQuadData", at = @At("HEAD"), ordinal = 2, argsOnly = true)
   private int gtnh_arch$light2(int light, BlockAndTintGetter level, BlockState state, BlockPos pos) {
      return SoftGlow.apply(light, SoftGlow.at(level, pos, state));
   }

   @ModifyVariable(method = "putQuadData", at = @At("HEAD"), ordinal = 3, argsOnly = true)
   private int gtnh_arch$light3(int light, BlockAndTintGetter level, BlockState state, BlockPos pos) {
      return SoftGlow.apply(light, SoftGlow.at(level, pos, state));
   }
}
