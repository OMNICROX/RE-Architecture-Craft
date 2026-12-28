package gtnharch.fabric.mixin.iris;

import gtnharch.client.UnlistedLights;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** When a shader pack's block list is put in place, light blocks it does not list get a listed light's id (see UnlistedLights). */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings", remap = false)
public class IrisBlockIdsMixin {
    @Inject(method = "setBlockStateIds", at = @At("HEAD"), remap = false, require = 0)
    private void gtnharch$unlistedLights(Object2IntMap<BlockState> ids, CallbackInfo ci) {
        UnlistedLights.fill(ids);
    }
}
