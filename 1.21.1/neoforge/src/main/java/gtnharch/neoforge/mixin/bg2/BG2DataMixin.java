package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.common.worlddata.BG2Data;
import com.direwolf20.buildinggadgets2.util.datatypes.StatePos;
import com.direwolf20.buildinggadgets2.util.datatypes.TagPos;
import gtnharch.neoforge.bg2.Bg2Shapes;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the gadgets' saved lists: copies sent to the client (for the preview) say which shapes they hold */
@Mixin(value = BG2Data.class, remap = false)
public abstract class BG2DataMixin {
   @Shadow
   public abstract ArrayList<TagPos> peekTEMap(UUID id);

   @Inject(method = "getCopyPasteListAsNBTMap", at = @At("RETURN"))
   private void gtnharch$send(UUID id, boolean remove, CallbackInfoReturnable<CompoundTag> cir) {
      Bg2Shapes.sendShapes(cir.getReturnValue(), this.peekTEMap(id));
   }

   @Inject(method = "addToCopyPaste", at = @At("RETURN"))
   private void gtnharch$replaced(UUID id, ArrayList<StatePos> blocks, CallbackInfo ci) {
      Bg2Shapes.replaced((BG2Data) (Object) this, id, blocks);
   }

   @Inject(method = "statePosListToNBTMapArray", at = @At("RETURN"))
   private static void gtnharch$write(ArrayList<StatePos> blocks, CallbackInfoReturnable<CompoundTag> cir) {
      Bg2Shapes.addShapes(blocks, cir.getReturnValue());
   }

   @Inject(method = "statePosListFromNBTMapArray", at = @At("RETURN"))
   private static void gtnharch$receive(CompoundTag tag, CallbackInfoReturnable<ArrayList<StatePos>> cir) {
      Bg2Shapes.readShapes(tag, cir.getReturnValue());
   }

   @Inject(method = "popUndoList", at = @At("RETURN"))
   private void gtnharch$undo(UUID id, CallbackInfoReturnable<ArrayList<StatePos>> cir) {
      Bg2Shapes.undoList(cir.getReturnValue());
   }
}
