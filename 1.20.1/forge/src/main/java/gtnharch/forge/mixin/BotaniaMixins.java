package gtnharch.forge.mixin;

/** Botania */
public final class BotaniaMixins extends OptionalMixins {
   private static final String[][] NEEDED = {{"BlackHoleTalismanItem", "setBlock", ""}};

   public BotaniaMixins() {
      super("botania", "vazkii.botania.common.item.", NEEDED);
   }
}
