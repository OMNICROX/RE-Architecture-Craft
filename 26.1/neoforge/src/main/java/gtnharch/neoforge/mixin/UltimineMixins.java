package gtnharch.neoforge.mixin;

/** FTB Ultimine */
public final class UltimineMixins extends OptionalMixins {
   private static final String[][] NEEDED = {{"ShapeContext", "check(Lnet/minecraft/core/BlockPos;)", ""}};

   public UltimineMixins() {
      super("ftbultimine", "dev.ftb.mods.ftbultimine.api.shape.", NEEDED);
   }
}
