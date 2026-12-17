package gtnharch.neoforge.mixin;

/** Not Enough Wands */
public final class NotEnoughWandsMixins extends OptionalMixins {
   private static final String[][] NEEDED = {
      {"SwappingWand", "getSwapError(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)", ""},
      {"BuildingWand", "registerUndo(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Ljava/util/Set;)", ""}
   };

   public NotEnoughWandsMixins() {
      super("notenoughwands", "romelo333.notenoughwands.modules.buildingwands.items.", NEEDED);
   }
}
