package gtnharch.compat;

import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeItems;
import gtnharch.platform.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;

/** Carry On: the shape a player has in their arms */
public final class CarryOnCompat {
   private static Boolean there;

   private CarryOnCompat() {
   }

   /** the item of the shape this player carries, or the other one when they carry none */
   public static ItemStack carried(Player player, ItemStack otherwise) {
      if (there == null) {
         there = Platform.get().isModLoaded("carryon");
      }
      if (there) {
         try {
            return Carried.item(player, otherwise);
         } catch (LinkageError | RuntimeException e) {
            there = false;
            LoggerFactory.getLogger("gtnh_arch").warn("This version of Carry On is not supported, carried shapes look like a roof tile: {}", e.toString());
         }
      }
      return otherwise;
   }

   /** apart, so that nothing asks for Carry On's classes without it */
   private static final class Carried {
      static ItemStack item(Player player, ItemStack otherwise) {
         CarryOnData carry = CarryOnDataManager.getCarryData(player);
         return carry.isCarrying(CarryOnData.CarryType.BLOCK) && carry.getBlock().getBlock() instanceof ShapeBlock
            && carry.getBlockEntity(BlockPos.ZERO, player.registryAccess()) instanceof ShapeBE be ? ShapeItems.fromData(be.data(), carry.getBlock().getValue(ShapeBlock.GLOW)) : otherwise;
      }
   }
}
