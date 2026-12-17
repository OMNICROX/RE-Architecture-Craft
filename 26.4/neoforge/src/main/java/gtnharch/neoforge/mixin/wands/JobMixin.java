package gtnharch.neoforge.mixin.wands;

import gtnharch.WandShapes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** a wand or stick is used: which block it is about */
@Pseudo
@Mixin(targets = {"nadiendev.constructionwand.wand.WandJob", "dev.polaris_light.constructionwand.wand.WandJob", "mrbysco.constructionstick.stick.StickJob"}, remap = false)
public abstract class JobMixin {
   @Inject(method = "getTargetItem", at = @At("HEAD"))
   private static void gtnharch$clicked(Level level, BlockHitResult hit, CallbackInfoReturnable<?> cir) {
      WandShapes.clicked(level, hit);
   }
}
