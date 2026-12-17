package gtnharch.neoforge.mixin.buildingwands;

import gtnharch.GtnhArch;
import gtnharch.ShapeBlock;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the wands would take any shape as payment and place a stone roof tile for it: shapes are on their list of denied blocks */
@Pseudo
@Mixin(targets = "net.nicguzzo.wands.config.WandsConfig", remap = false)
public abstract class WandsConfigMixin {
   @Shadow
   public static List<Block> denied;

   /** since 3.3.2 */
   @Inject(method = "isDenied", at = @At("HEAD"), cancellable = true, require = 0)
   private static void gtnharch$denyShapes(BlockState state, CallbackInfoReturnable<Boolean> cir) {
      if (state != null && state.getBlock() instanceof ShapeBlock) {
         cir.setReturnValue(true);
      }
   }

   /** before that everybody looks at the list itself, which is made here from the mod's config file */
   @Inject(method = "generate_lists", at = @At("RETURN"))
   private void gtnharch$denyShapesInList(CallbackInfo ci) {
      if (!denied.contains(GtnhArch.SHAPE.get())) {
         denied.add(GtnhArch.SHAPE.get());
      }
   }
}
