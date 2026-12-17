package gtnharch.fabric.mixin;

/** Building Wands */
public final class BuildingWandsMixins extends ModMixins {
   private static final String[][] NEEDED = {{"WandsConfig", "generate_lists", ""}};

   public BuildingWandsMixins() {
      super("wands", "net.nicguzzo.wands.config.", NEEDED);
   }
}
