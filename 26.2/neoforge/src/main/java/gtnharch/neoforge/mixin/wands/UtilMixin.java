package gtnharch.neoforge.mixin.wands;

import gtnharch.ShapeItem;
import gtnharch.WandShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** what the player can pay with, and undoing a placed shape */
@Pseudo
@Mixin(targets = {"nadiendev.constructionwand.basics.WandUtil", "dev.polaris_light.constructionwand.basics.WandUtil", "mrbysco.constructionstick.basics.StickUtil"}, remap = false)
public abstract class UtilMixin {
   @Group(name = "count", min = 1)
   @Inject(method = "countItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/Item;)I", at = @At("HEAD"), cancellable = true, require = 0)
   private static void gtnharch$countShape(Player player, Item item, CallbackInfoReturnable<Integer> cir) {
      if (item instanceof ShapeItem) {
         cir.setReturnValue(WandShapes.count(player));
      }
   }

   /** Construction Wands Revived since 4.0.12 */
   @Group(name = "count", min = 1)
   @Inject(method = "countItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)I", at = @At("HEAD"), cancellable = true, require = 0)
   private static void gtnharch$countShape(Player player, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (stack.getItem() instanceof ShapeItem) {
         cir.setReturnValue(WandShapes.count(player));
      }
   }

   @Redirect(method = "removeBlock",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
   private static BlockEntity gtnharch$undoShape(Level level, BlockPos pos) {
      return WandShapes.isUndoing(pos) ? null : level.getBlockEntity(pos);
   }
}
