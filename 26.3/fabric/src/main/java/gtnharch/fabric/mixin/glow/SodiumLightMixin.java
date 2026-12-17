package gtnharch.fabric.mixin.glow;

import gtnharch.client.SoftGlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holds the light on a shape of plain material with its glow brushed on to what {@link SoftGlow} allows. */
@Pseudo
@Mixin(targets = {"net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext",
   "net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext"}, remap = false)
public abstract class SodiumLightMixin {
   @Inject(method = "shadeQuad", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
      target = "Lnet/caffeinemc/mods/sodium/client/model/light/LightPipeline;calculate"), remap = false)
   private void gtnh_arch$light(CallbackInfo ci) {
      SoftGlow.sodium(this);
   }
}
