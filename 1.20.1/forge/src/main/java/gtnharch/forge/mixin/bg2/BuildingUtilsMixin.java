package gtnharch.forge.mixin.bg2;

import com.direwolf20.buildinggadgets2.util.BuildingUtils;
import com.direwolf20.buildinggadgets2.util.datatypes.StatePos;
import gtnharch.forge.bg2.Bg2Shapes;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.direwolf20.buildinggadgets2.util.DimBlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** a click with a gadget: which shape goes where, and which items pay for it */
@Mixin(value = BuildingUtils.class, remap = false)
public abstract class BuildingUtilsMixin {
   @Inject(method = "build", at = @At("HEAD"))
   private static void gtnharch$beginBuild(Level level, Player player, ArrayList<StatePos> blocks, BlockPos lookingAt, ItemStack gadget, boolean needItems,
      CallbackInfoReturnable<UUID> cir) {
      Bg2Shapes.beginPlan(gadget, level, lookingAt);
   }

   @Inject(method = "exchange", at = @At("HEAD"))
   private static void gtnharch$beginExchange(Level level, Player player, ArrayList<StatePos> blocks, BlockPos lookingAt, ItemStack gadget, boolean needItems,
      boolean returnItems, CallbackInfoReturnable<UUID> cir) {
      Bg2Shapes.beginPlan(gadget, level, lookingAt);
   }

   @Inject(method = {"build", "exchange"}, at = @At("RETURN"))
   private static void gtnharch$end(CallbackInfoReturnable<UUID> cir) {
      Bg2Shapes.endPlan();
   }

   /** "nothing to replace" goes by the block state; for shapes the tick handler looks closer */
   @Redirect(method = "exchange", at = @At(value = "INVOKE", target = "Ljava/lang/Object;equals(Ljava/lang/Object;)Z"))
   private static boolean gtnharch$alreadyThere(Object a, Object b) {
      return a.equals(b) && !(a instanceof BlockState state && Bg2Shapes.isShape(state));
   }

   @Inject(method = "removeStacksFromInventory", at = @At("HEAD"), cancellable = true)
   private static void gtnharch$exactShape(Player player, List<ItemStack> items, boolean simulate, DimBlockPos bound, Direction side,
      CallbackInfoReturnable<Boolean> cir) {
      Boolean took = Bg2Shapes.take(player, items, simulate, bound, side);
      if (took != null) {
         cir.setReturnValue(took);
      }
   }

   @Inject(method = "countItemStacks", at = @At("HEAD"), cancellable = true)
   private static void gtnharch$countShape(Player player, ItemStack item, CallbackInfoReturnable<Integer> cir) {
      Integer n = Bg2Shapes.count(player, item);
      if (n != null) {
         cir.setReturnValue(n);
      }
   }

   @Inject(method = "giveItemToPlayer", at = @At("HEAD"), cancellable = true)
   private static void gtnharch$giveShape(Player player, ItemStack item, DimBlockPos bound, Direction side, CallbackInfo ci) {
      if (Bg2Shapes.give(player, item, bound, side)) {
         ci.cancel();
      }
   }

   /** the gadgets take a waterlogged block for water; a shape is a shape */
   @Redirect(method = {"build", "exchange"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;", remap = true))
   private static FluidState gtnharch$notWater(BlockState state) {
      return Bg2Shapes.isShape(state) ? Fluids.EMPTY.defaultFluidState() : state.getFluidState();
   }
}
