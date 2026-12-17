package gtnharch.fabric.mixin;

/** Botania */
public final class BotaniaMixins extends ModMixins {
   private static final String[][] NEEDED = {{"BlackHoleTalismanItem", "setBlock", ""}};

   public BotaniaMixins() {
      super("botania", "vazkii.botania.common.item.", NEEDED);
   }
}
