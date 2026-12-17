package gtnharch.forge.mixin.bg2;

import com.direwolf20.buildinggadgets2.common.items.BaseGadget;
import com.direwolf20.buildinggadgets2.util.FakeRenderingWorld;
import com.direwolf20.buildinggadgets2.util.datatypes.StatePos;
import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import gtnharch.forge.bg2.Bg2Shapes;
import gtnharch.forge.bg2.ShapeCarrier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the pretend level the preview is drawn from: its shapes are the ones that will be placed */
@Mixin(value = FakeRenderingWorld.class, remap = false)
public abstract class FakeRenderingWorldMixin {
   @Shadow
   private Level realWorld;
   @Unique
   private final Map<BlockPos, ShapeData> gtnharch$shapes = new HashMap<>();

   @Shadow
   public abstract BlockState getBlockStateWithoutReal(BlockPos pos);

   @Inject(method = "<init>", at = @At("RETURN"))
   private void gtnharch$collect(Level level, ArrayList<StatePos> blocks, BlockPos lookingAt, CallbackInfo ci) {
      ShapeData picked = null;
      boolean asked = false;
      for (StatePos p : blocks) {
         if (Bg2Shapes.isShape(p.state)) {
            ShapeData data = ((ShapeCarrier) p).gtnharch$shape();
            if (data == null && level.isClientSide()) {
               if (!asked) {
                  asked = true;
                  picked = gtnharch.forge.bg2.Bg2Preview.picked();
               }
               data = picked;
            }
            if (data != null) {
               this.gtnharch$shapes.put(p.pos, data);
            }
         }
      }
   }

   @Inject(method = {"getBlockEntity", "m_7702_"}, at = @At("HEAD"), cancellable = true)
   private void gtnharch$shape(BlockPos pos, CallbackInfoReturnable<BlockEntity> cir) {
      BlockState state = this.getBlockStateWithoutReal(pos);
      if (Bg2Shapes.isShape(state)) {
         ShapeData data = this.gtnharch$shapes.get(pos);
         ShapeBE be = null;
         if (data != null) {
            // without a level, so that nothing else hears of it
            be = GtnhArch.SHAPE_BE.get().create(pos, state);
            be.setData(data);
         }
         cir.setReturnValue(be);
      }
   }
}
