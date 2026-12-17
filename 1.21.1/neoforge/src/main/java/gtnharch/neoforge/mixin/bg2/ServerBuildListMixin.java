package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.common.events.ServerBuildList;
import com.direwolf20.buildinggadgets2.util.datatypes.StatePos;
import gtnharch.neoforge.bg2.Bg2Shapes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** what was replaced or removed goes on the undo list */
@Mixin(value = ServerBuildList.class, remap = false)
public abstract class ServerBuildListMixin {
   @Inject(method = "addToBuiltList", at = @At("HEAD"))
   private void gtnharch$remember(StatePos done, CallbackInfo ci) {
      Bg2Shapes.remember(done);
   }
}
