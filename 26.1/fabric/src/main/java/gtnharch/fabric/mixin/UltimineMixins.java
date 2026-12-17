package gtnharch.fabric.mixin;

/** FTB Ultimine */
public final class UltimineMixins extends ModMixins {
   private static final String[][] NEEDED = {{"ShapeContext", "check(Lnet/minecraft/core/BlockPos;)", ""}};

   public UltimineMixins() {
      super("ftbultimine", "dev.ftb.mods.ftbultimine.api.shape.", NEEDED);
   }
}
