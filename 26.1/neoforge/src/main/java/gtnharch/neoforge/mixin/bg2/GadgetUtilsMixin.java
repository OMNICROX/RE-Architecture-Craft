package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.common.items.BaseGadget;
import com.direwolf20.buildinggadgets2.util.GadgetUtils;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import gtnharch.ShapeItems;
import gtnharch.neoforge.bg2.Bg2Shapes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the item a shape costs or gives back is the shape itself, not a blank one */
@Mixin(value = GadgetUtils.class, remap = false)
public abstract class GadgetUtilsMixin {
   @Inject(method = "getDropsForBlockState", at = @At("HEAD"), cancellable = true)
   private static void gtnharch$shapeItem(ServerLevel level, BlockPos pos, BlockState state, Player player, CallbackInfoReturnable<List<ItemStack>> cir) {
      List<ItemStack> items = Bg2Shapes.items(state, pos, false);
      if (items != null) {
         cir.setReturnValue(items);
      }
   }

   @Inject(method = "getDropsForBlockStateGadget", at = @At("HEAD"), cancellable = true)
   private static void gtnharch$shapeBack(ServerLevel level, BlockPos pos, BlockState state, ItemStack gadget, CallbackInfoReturnable<List<ItemStack>> cir) {
      List<ItemStack> items = Bg2Shapes.items(state, pos, true);
      if (items != null) {
         cir.setReturnValue(items);
      }
   }

   /** the client asks this way how many of the picked block the player has */
   @Inject(method = "getItemForBlock", at = @At("HEAD"), cancellable = true)
   private static void gtnharch$pickedItem(BlockState state, Level level, BlockPos pos, Player player, CallbackInfoReturnable<ItemStack> cir) {
      if (level.isClientSide() && Bg2Shapes.isShape(state)) {
         ShapeData data = Bg2Shapes.picked(BaseGadget.getGadget(player));
         if (data != null) {
            cir.setReturnValue(ShapeItems.fromData(data, state.getValue(ShapeBlock.GLOW)));
         }
      }
   }
}
