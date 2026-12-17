package gtnharch.neoforge.mixin.bg2;

import com.direwolf20.buildinggadgets2.common.events.ServerBuildList;
import com.direwolf20.buildinggadgets2.common.events.ServerTickHandler;
import com.direwolf20.buildinggadgets2.util.GadgetNBT;
import com.direwolf20.buildinggadgets2.util.datatypes.StatePos;
import gtnharch.neoforge.bg2.Bg2Shapes;
import java.util.UUID;
import net.minecraft.core.BlockPos;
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

/** the gadgets work off their list one block per call: each call first looks at the shape to place and the one in its way */
@Mixin(value = ServerTickHandler.class, remap = false)
public abstract class ServerTickHandlerMixin {
   @Inject(method = "addToMap", at = @At("HEAD"))
   private static void gtnharch$enqueue(UUID id, StatePos todo, Level level, byte renderType, Player player, boolean needItems, boolean returnItems,
      ItemStack gadget, ServerBuildList.BuildType type, boolean dropContents, BlockPos lookingAt, CallbackInfo ci) {
      Bg2Shapes.enqueue(todo);
   }

   @Inject(method = {"build", "exchange", "undoDestroy"}, at = @At("HEAD"))
   private static void gtnharch$place(ServerBuildList list, Player player, CallbackInfo ci) {
      // an exchange is undone with real positions, marked by this one
      Bg2Shapes.beginBlock(list.statePosList, list.level, list.lookingAt.equals(GadgetNBT.nullPos) ? BlockPos.ZERO : list.lookingAt, false);
   }

   @Inject(method = "remove", at = @At("HEAD"))
   private static void gtnharch$remove(ServerBuildList list, Player player, CallbackInfo ci) {
      Bg2Shapes.beginBlock(list.statePosList, list.level, BlockPos.ZERO, true);
   }

   @Inject(method = {"build", "exchange", "undoDestroy", "remove"}, at = @At("RETURN"))
   private static void gtnharch$done(ServerBuildList list, Player player, CallbackInfo ci) {
      Bg2Shapes.endBlock();
   }

   /** undoing an exchange asks for what was there the same way as for what it costs */
   @Inject(method = "exchange", at = @At(value = "INVOKE", ordinal = 1,
      target = "Lcom/direwolf20/buildinggadgets2/util/GadgetUtils;getDropsForBlockState(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;)Ljava/util/List;"))
   private static void gtnharch$givingBack(ServerBuildList list, Player player, CallbackInfo ci) {
      Bg2Shapes.givingBack();
   }

   @Redirect(method = "exchange", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;equals(Ljava/lang/Object;)Z"))
   private static boolean gtnharch$sameShape(BlockState a, Object b) {
      return Bg2Shapes.sameBlock(a, b);
   }

   /** the gadgets take a waterlogged block for water; a shape is a shape */
   @Redirect(method = {"build", "exchange", "remove"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;"))
   private static FluidState gtnharch$notWater(BlockState state) {
      return Bg2Shapes.isShape(state) ? Fluids.EMPTY.defaultFluidState() : state.getFluidState();
   }
}
