package gtnharch.neoforge;

import dev.ftb.mods.ftbultimine.api.blockselection.BlockSelectionHandler;
import dev.ftb.mods.ftbultimine.api.blockselection.RegisterBlockSelectionHandlerEvent;
import gtnharch.ShapeBlock;

/** FTB Ultimine, only used when it is installed: every shape is the same block to it, so it asks here for their materials */
public final class UltimineCompat {
   private UltimineCompat() {
   }

   public static void init() {
      RegisterBlockSelectionHandlerEvent.REGISTER.register(to -> to.registerHandler((player, origin, pos, originState, state) ->
         ShapeBlock.sameMaterial(player.level(), origin, pos) ? BlockSelectionHandler.Result.PASS : BlockSelectionHandler.Result.FALSE));
   }
}
