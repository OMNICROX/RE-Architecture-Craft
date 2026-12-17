package gtnharch.neoforge.bg2;

import com.direwolf20.buildinggadgets2.integration.AE2Integration;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Takes shapes out of the AE2 network a gadget is linked to and puts them back, through the gadgets' own code (it goes by the exact item). */
final class Ae2Link {
   private static Method take, give;

   private Ae2Link() {
   }

   static boolean take(GlobalPos bound, Player player, ItemStack want, boolean simulate) {
      if (!AE2Integration.isLoaded()) {
         return false;
      }
      try {
         if (take == null) {
            // by name: that class is full of AE2's types, which are not there to compile against
            take = Class.forName("com.direwolf20.buildinggadgets2.integration.AE2Methods")
               .getMethod("checkAE2ForItems", GlobalPos.class, Player.class, List.class, boolean.class);
         }
         List<ItemStack> list = new ArrayList<>(List.of(want));
         take.invoke(null, bound, player, list, simulate);
         return list.isEmpty();
      } catch (ReflectiveOperationException | LinkageError e) {
         return false;
      }
   }

   /** what the network took is gone from the stack afterwards */
   static void give(GlobalPos bound, Player player, ItemStack item) {
      if (!AE2Integration.isLoaded()) {
         return;
      }
      try {
         if (give == null) {
            give = Class.forName("com.direwolf20.buildinggadgets2.integration.AE2Methods")
               .getMethod("insertIntoAE2", Player.class, GlobalPos.class, ItemStack.class);
         }
         give.invoke(null, player, bound, item);
      } catch (ReflectiveOperationException | LinkageError e) {
         // it stays with the player
      }
   }
}
