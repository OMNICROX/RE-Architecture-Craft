package gtnharch.neoforge.mixin;

/** Building Wands */
public final class BuildingWandsMixins extends OptionalMixins {
   private static final String[][] NEEDED = {{"WandsConfig", "generate_lists", ""}};

   public BuildingWandsMixins() {
      super("wands", "net.nicguzzo.wands.config.", NEEDED);
   }
}
