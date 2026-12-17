package gtnharch.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import gtnharch.ShapeBE;
import gtnharch.geom.Geometry;
import gtnharch.platform.Platform;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The help menu behind the client command /rearch: draws all shapes anew, copies a bug report, opens the page for bug
 * reports. Everything happens on the player's own computer, so it works on any server. The loaders register
 * {@link #command} from their client classes; nothing on a dedicated server may touch this class.
 */
public final class HelpMenu extends Screen {
   public static final String COMMAND = "rearch";
   public static final String BUG_PAGE = "https://github.com/OMNICROX/RE-Architecture-Craft/issues";
   private static final int BUTTON = 200;

   /** the shape the player looked at when the command ran, in words */
   private final String lookedAt;
   private ShapeReport.Check check;
   /** what the last button did, or null */
   private Component said;

   private HelpMenu(String lookedAt) {
      super(Component.literal("RE:Architecture Craft"));
      this.lookedAt = lookedAt;
      this.check = ShapeReport.check();
   }

   /** the command, for whatever kind of command source the loader has */
   public static <S> LiteralArgumentBuilder<S> command() {
      return LiteralArgumentBuilder.<S>literal(COMMAND).executes(c -> {
         Minecraft mc = Minecraft.getInstance();
         String lookedAt = ShapeReport.lookedAt();
         // not at once: the chat closes itself after the command and would take the menu with it
         mc.tell(() -> {
            try {
               mc.setScreen(new HelpMenu(lookedAt));
            } catch (Throwable t) {
               ShapeReport.LOG.error("The help menu does not open", t);
            }
         });
         return 1;
      });
   }

   @Override
   protected void init() {
      int x = (this.width - BUTTON) / 2, y = this.height / 2 - 82;
      this.text(this.title, y);
      // what a button did stands above them: below, the tooltip of the button under the mouse would cover it
      this.text(this.said != null ? this.said : this.tr("hint").withStyle(ChatFormatting.GRAY), y + 16);
      this.text(this.check.line(), y + 38);
      this.button("redraw", x, y + 60, this::redraw);
      this.button("copy", x, y + 84, this::copy);
      this.button("report", x, y + 108, this::openBugPage);
      this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(x, y + 144, BUTTON, 20).build());
   }

   private net.minecraft.network.chat.MutableComponent tr(String key) {
      return Component.translatable("gui.gtnh_arch.help." + key);
   }

   /** a centred text, in two lines when it is too long for one */
   private void text(Component text, int y) {
      MultiLineTextWidget w = new MultiLineTextWidget(0, y, text, this.font).setMaxWidth(Math.min(this.width - 16, 360)).setMaxRows(2).setCentered(true);
      w.setX((this.width - w.getWidth()) / 2);
      this.addRenderableWidget(w);
   }

   private void button(String key, int x, int y, Runnable does) {
      this.addRenderableWidget(Button.builder(this.tr(key), b -> {
         try {
            does.run();
         } catch (Throwable t) {
            ShapeReport.LOG.error("Help menu: {}", key, t);
            this.say(this.tr("failed").withStyle(ChatFormatting.RED));
         }
      }).bounds(x, y, BUTTON, 20).tooltip(Tooltip.create(this.tr(key + ".tip"))).build());
   }

   private void say(Component text) {
      this.said = text;
      this.rebuildWidgets();
   }

   @Override
   public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partial) {
      this.renderBackground(graphics);
      super.render(graphics, mouseX, mouseY, partial);
   }

   /** forgets everything the mod remembers about how shapes look and has the game build all chunks anew */
   private void redraw() {
      Geometry.clearCaches();
      ShapeModels.clearCaches();
      ShapeItemModel.CACHE.clear();
      // some loaders keep a finished model with each shape
      for (ShapeBE be : ShapeReport.loaded()) {
         Platform.get().shapeDataChanged(be);
      }
      this.minecraft.levelRenderer.allChanged();
      this.check = ShapeReport.check();
      this.say(this.tr("redraw.done").withStyle(ChatFormatting.GREEN));
   }

   private void copy() {
      this.check = ShapeReport.check();
      this.minecraft.keyboardHandler.setClipboard(ShapeReport.text(this.lookedAt, this.check));
      this.say(this.tr("copy.done").withStyle(ChatFormatting.GREEN));
   }

   private void openBugPage() {
      ConfirmLinkScreen.confirmLinkNow(BUG_PAGE, this, true);
   }
}
