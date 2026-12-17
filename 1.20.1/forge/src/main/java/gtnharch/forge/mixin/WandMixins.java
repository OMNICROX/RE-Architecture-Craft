package gtnharch.forge.mixin;

import java.io.IOException;
import org.spongepowered.asm.service.MixinService;

/** Construction Wand (two mods with the same id and the same code in other packages) and Construction Sticks, which grew out of it */
public final class WandMixins extends OptionalMixins {
   private static final String REVIVED = "nadiendev.constructionwand.", THETA = "thetadev.constructionwand.", STICK = "mrbysco.constructionstick.";

   private final String wand = installed();
   private final boolean exchange = exists(this.wand + "wand.undo.ExchangeSnapshot");
   private final OptionalMixins sticks = new Sticks();

   public WandMixins() {
      super("constructionwand", installed(), needed("wand.WandJob", "basics.WandUtil", "wand."));
   }

   private static String installed() {
      return exists(REVIVED + "wand.WandJob") ? REVIVED : THETA;
   }

   private static String[][] needed(String job, String util, String pkg) {
      return new String[][]{
         {job, "getTargetItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/BlockHitResult;)", ""},
         {util, "countItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/Item;)|countItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)", ""},
         {util, "removeBlock", "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)|Lnet/minecraft/world/level/Level;m_7702_("},
         {pkg + "supplier.SupplierInventory", "takeItemStack(Lnet/minecraft/world/item/ItemStack;)", ""},
         {pkg + "supplier.SupplierInventory", "getPlaceSnapshot(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/level/block/state/BlockState;)", ""},
         {pkg + "undo.PlaceSnapshot", "getPlaceBlockstate", "Lnet/minecraft/world/level/block/Block;getStateForPlacement(Lnet/minecraft/world/item/context/BlockPlaceContext;)|Lnet/minecraft/world/level/block/Block;m_5573_("},
         {pkg + "undo.PlaceSnapshot", "execute(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/BlockHitResult;)", ""},
         {pkg + "undo.PlaceSnapshot", "getRequiredItems", ""}, {pkg + "undo.PlaceSnapshot", "restore(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)", "removeBlock"},
         {pkg + "undo.DestroySnapshot", "execute(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/BlockHitResult;)", ""},
         {pkg + "undo.DestroySnapshot", "restore(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;)", ""}
      };
   }

   private static boolean exists(String name) {
      try {
         return MixinService.getService().getBytecodeProvider().getClassNode(name) != null;
      } catch (ClassNotFoundException | IOException e) {
         return false;
      }
   }

   @Override
   public boolean shouldApplyMixin(String target, String mixin) {
      if (target.startsWith(STICK)) {
         return this.sticks.shouldApplyMixin(target, mixin);
      }
      return target.startsWith(this.wand) && (this.exchange || !mixin.contains(".Exchange")) && super.shouldApplyMixin(target, mixin);
   }

   private static final class Sticks extends OptionalMixins {
      private Sticks() {
         super("constructionstick", STICK, needed("stick.StickJob", "basics.StickUtil", "stick."));
      }
   }
}
