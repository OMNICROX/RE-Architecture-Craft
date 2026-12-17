package gtnharch.neoforge.mixin.wands;

import gtnharch.ShapeItem;
import gtnharch.WandShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** pays with the very same shapes, and stops where the surface turns into other ones */
@Pseudo
@Mixin(targets = {"nadiendev.constructionwand.wand.supplier.SupplierInventory", "dev.polaris_light.constructionwand.wand.supplier.SupplierInventory", "mrbysco.constructionstick.stick.supplier.SupplierInventory"}, remap = false)
public abstract class SupplierMixin {
   @Shadow
   @Final
   protected Player player;

   @Inject(method = "takeItemStack", at = @At("HEAD"), cancellable = true)
   private void gtnharch$takeShape(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (stack.getItem() instanceof ShapeItem) {
         cir.setReturnValue(WandShapes.take(this.player, stack));
      }
   }

   @Inject(method = "getPlaceSnapshot", at = @At("HEAD"), cancellable = true)
   private void gtnharch$sameSurface(Level level, BlockPos pos, BlockHitResult hit, BlockState supporting, CallbackInfoReturnable<?> cir) {
      if (WandShapes.endsHere(level, pos, hit)) {
         cir.setReturnValue(null);
      }
   }

   /** Construction Wands Revived since 4.0.12 goes through all the shapes the player has: each stands for the one the job is about */
   @ModifyVariable(method = "addStack", at = @At("HEAD"), argsOnly = true, require = 0)
   private ItemStack gtnharch$onlyTheShape(ItemStack stack) {
      return stack.getItem() instanceof ShapeItem ? WandShapes.item(this.player) : stack;
   }

   /** the same for what its preview thinks a backpack may hold */
   @Inject(method = "hasContainerWithItem(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true, require = 0)
   private void gtnharch$notInContainers(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
      if (stack.getItem() instanceof ShapeItem) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "countItemInCurioContainers", at = @At("HEAD"), cancellable = true, require = 0)
   private void gtnharch$notInCurios(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (stack.getItem() instanceof ShapeItem) {
         cir.setReturnValue(0);
      }
   }
}
