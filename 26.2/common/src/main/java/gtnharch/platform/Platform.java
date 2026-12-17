package gtnharch.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

/** What the loaders do differently. Each loader sets {@link #INSTANCE} before anything else of the mod runs. */
public interface Platform {
   Holder HOLDER = new Holder();

   static Platform get() {
      return HOLDER.instance;
   }

   /** opens a menu whose client side is sent the block position (the sawbench) */
   void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos);

   /** a shape's data changed on the client: the loader refreshes whatever it keeps for the shape's model */
   void shapeDataChanged(BlockEntity be);

   boolean isModLoaded(String modId);

   /** the version of an installed mod, or null when it is not there */
   String modVersion(String modId);

   /** how many mods are installed, not counting the parts they bring along */
   int modCount();

   /** the loader's name and version */
   String loader();

   /**
    * Whether whoever looks after a place (claims, protected areas) lets a player put something there. Asked before anything
    * is changed: the loaders only notice a placement that changes the block itself, and a piece added to a detail block
    * or a face panel often changes nothing but the data behind it.
    *
    * @param state  what stands there, or will
    * @param player null for a machine
    */
   boolean mayPlace(net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.entity.player.Player player);

   /** {@link #mayPlace} on the server; if not, the player is shown again what is really there and in the inventory */
   static boolean allowed(net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.entity.player.Player player) {
      if (get().mayPlace(level, pos, state, player)) {
         return true;
      }
      if (player instanceof ServerPlayer sp) {
         gtnharch.ShapeBlock.sendAgain(level, pos);
         sp.containerMenu.sendAllDataToRemote();
      }
      return false;
   }

   /** how far the player reaches blocks */
   double blockReach(net.minecraft.world.entity.player.Player player);

   final class Holder {
      private volatile Platform instance;

      public void set(Platform p) {
         this.instance = p;
      }
   }
}
