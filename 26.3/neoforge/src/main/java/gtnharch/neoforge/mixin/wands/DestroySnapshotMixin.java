package gtnharch.neoforge.mixin.wands;

import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the Destruction Core in creative mode: undoing it brings back the same shape */
@Pseudo
@Mixin(targets = {"nadiendev.constructionwand.wand.undo.DestroySnapshot", "dev.polaris_light.constructionwand.wand.undo.DestroySnapshot", "mrbysco.constructionstick.stick.undo.DestroySnapshot"}, remap = false)
public abstract class DestroySnapshotMixin {
   @Shadow
   @Final
   private BlockPos pos;
   @Unique
   private ShapeData gtnharch$shape;

   @Inject(method = "execute", at = @At("HEAD"))
   private void gtnharch$remember(Level level, Player player, BlockHitResult hit, CallbackInfoReturnable<Boolean> cir) {
      this.gtnharch$shape = level.getBlockEntity(this.pos) instanceof ShapeBE be ? be.data() : null;
   }

   @Inject(method = "restore", at = @At("RETURN"))
   private void gtnharch$bringBack(Level level, Player player, CallbackInfoReturnable<Boolean> cir) {
      if (this.gtnharch$shape != null && cir.getReturnValue() && level.getBlockEntity(this.pos) instanceof ShapeBE be) {
         be.setData(this.gtnharch$shape);
      }
   }
}
