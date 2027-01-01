package gtnharch.forge.mixin;

import gtnharch.ShapeBE;
import net.minecraftforge.common.capabilities.CapabilityProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge asks every mod what it wants to add to a new block entity, and in a big pack several add something to each one. A shape
 * is a plain block nobody asks for any of it, but in Apex Ascension it carried about 1.2 KB of these additions, six times its own
 * size, once on the server and once on the client. A city has half a million shapes. So shapes take none.
 */
@Mixin(value = CapabilityProvider.class, remap = false)
public abstract class PlainShapesMixin {
    @Inject(method = "doGatherCapabilities", at = @At("HEAD"), cancellable = true, require = 0)
    private void gtnharch$nothingAdded(CallbackInfo ci) {
        if ((Object) this instanceof ShapeBE) {
            ci.cancel();
        }
    }
}
