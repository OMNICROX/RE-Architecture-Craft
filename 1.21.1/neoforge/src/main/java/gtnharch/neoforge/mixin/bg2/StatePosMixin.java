package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.util.datatypes.StatePos;
import com.direwolf20.buildinggadgets2.util.datatypes.TagPos;
import gtnharch.ShapeData;
import gtnharch.neoforge.bg2.Bg2Shapes;
import gtnharch.neoforge.bg2.ShapeCarrier;
import java.util.ArrayList;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** a block of a build, copy or undo list: carries the shape's data and saves it */
@Mixin(value = StatePos.class, remap = false)
public abstract class StatePosMixin implements ShapeCarrier {
   @Unique
   private ShapeData gtnharch$data;

   @Override
   public ShapeData gtnharch$shape() {
      return this.gtnharch$data;
   }

   @Override
   public void gtnharch$shape(ShapeData data) {
      this.gtnharch$data = data;
   }

   @Inject(method = "<init>(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("RETURN"))
   private void gtnharch$load(CompoundTag tag, CallbackInfo ci) {
      this.gtnharch$data = Bg2Shapes.load(tag);
   }

   @Inject(method = "getTag()Lnet/minecraft/nbt/CompoundTag;", at = @At("RETURN"))
   private void gtnharch$save(CallbackInfoReturnable<CompoundTag> cir) {
      Bg2Shapes.save(this.gtnharch$data, cir.getReturnValue());
   }

   @Inject(method = "rotate90Degrees", at = @At("HEAD"))
   private static void gtnharch$beforeTurn(ArrayList<StatePos> blocks, ArrayList<TagPos> tags, CallbackInfoReturnable<ArrayList<StatePos>> cir) {
      Bg2Shapes.beginTurn(tags);
   }

   @Inject(method = "rotate90Degrees", at = @At("RETURN"))
   private static void gtnharch$turn(ArrayList<StatePos> blocks, ArrayList<TagPos> tags, CallbackInfoReturnable<ArrayList<StatePos>> cir) {
      Bg2Shapes.turned(tags, blocks != null && !blocks.isEmpty());
   }
}
