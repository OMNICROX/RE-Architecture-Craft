package gtnharch.fabric.mixin.botania;

import gtnharch.ShapeItem;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Black Hole Talisman remembers a block and a number: a shape put in would come out blank. Right-clicking one onto the
 * other works like with any item that does not fit. (Forge's event for such clicks comes too late on 1.20.1.)
 */
@Pseudo
@Mixin(targets = "vazkii.botania.common.item.BlackHoleTalismanItem", remap = false)
public abstract class BlackHoleTalismanMixin {
   @Inject(method = {"overrideStackedOnOther", "method_31565"}, at = @At("HEAD"), cancellable = true, require = 0)
   private void gtnharch$notOntoShape(ItemStack talisman, Slot slot, ClickAction click, Player player, CallbackInfoReturnable<Boolean> cir) {
      if (slot.getItem().getItem() instanceof ShapeItem) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = {"overrideOtherStackedOnMe", "method_31566"}, at = @At("HEAD"), cancellable = true, require = 0)
   private void gtnharch$noShape(ItemStack talisman, ItemStack other, Slot slot, ClickAction click, Player player, SlotAccess cursor,
      CallbackInfoReturnable<Boolean> cir) {
      if (other.getItem() instanceof ShapeItem) {
         cir.setReturnValue(false);
      }
   }
}
