package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.common.blockentities.RenderBlockBE;
import gtnharch.neoforge.bg2.Bg2Shapes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** the growing block that stands in until the real one is placed hands the shape on */
@Mixin(value = RenderBlockBE.class, remap = false)
public abstract class RenderBlockBEMixin {
   @Shadow
   public CompoundTag blockEntityData;

   @Inject(method = "setRenderData", at = @At("HEAD"))
   private void gtnharch$shape(BlockState from, BlockState to, byte renderType, CallbackInfo ci) {
      this.blockEntityData = Bg2Shapes.growing(to, this.blockEntityData);
   }
}
