package gtnharch.fabric;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fabric has no event of its own for a block being placed. Claim mods listen to Architectury's (FTB Chunks) or answer
 * through the Common Protection API (Flan, Get Off My Lawn); whichever is installed is asked.
 */
final class Protection {
   private static final Object PLACE = place();
   private static final Method CAN_PLACE = canPlace();

   private Protection() {
   }

   /** both are asked, each for itself: one that cannot answer must not keep the other from saying no */
   static boolean mayPlace(Level level, BlockPos pos, BlockState state, Player player) {
      return commonProtection(level, pos, player) && architectury(level, pos, state, player);
   }

   private static boolean commonProtection(Level level, BlockPos pos, Player player) {
      if (CAN_PLACE == null || player == null) {
         return true;
      }
      try {
         // (since its version 2.0 it wants the name and id instead of the profile)
         Object who = CAN_PLACE.getParameterTypes()[2] == com.mojang.authlib.GameProfile.class ? player.getGameProfile() : player.nameAndId();
         return (Boolean) CAN_PLACE.invoke(null, level, pos, who, player);
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         complain("the Common Protection API", e);
         return true;
      }
   }

   private static boolean architectury(Level level, BlockPos pos, BlockState state, Player player) {
      if (PLACE == null) {
         return true;
      }
      try {
         Object listeners = Class.forName("dev.architectury.event.Event").getMethod("invoker").invoke(PLACE);
         for (Method m : Class.forName("dev.architectury.event.events.common.BlockEvent$Place").getMethods()) {
            if (m.getName().equals("placeBlock") && m.getParameterCount() == 4) {
               Object result = m.invoke(listeners, level, pos, state, player);
               return !(Boolean) result.getClass().getMethod("isFalse").invoke(result);
            }
         }
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         complain("Architectury", e);
      }
      return true;
   }

   private static boolean complained;

   private static void complain(String whom, Throwable e) {
      if (!complained) {
         complained = true;
         org.slf4j.LoggerFactory.getLogger("gtnh_arch").warn("Could not ask {} whether a place is protected", whom, e);
      }
   }

   private static Object place() {
      try {
         return Class.forName("dev.architectury.event.events.common.BlockEvent").getField("PLACE").get(null);
      } catch (ReflectiveOperationException | LinkageError e) {
         return null;
      }
   }

   private static Method canPlace() {
      try {
         for (Method m : Class.forName("eu.pb4.common.protection.api.CommonProtection").getMethods()) {
            if (m.getName().equals("canPlaceBlock") && m.getParameterCount() == 4) {
               return m;
            }
         }
      } catch (ClassNotFoundException | LinkageError e) {
         // not installed
      }
      return null;
   }
}
