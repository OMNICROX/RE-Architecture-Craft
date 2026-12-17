package gtnharch.devtest;

import gtnharch.GtnhArch;
import gtnharch.Panels;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import gtnharch.client.HelpMenu;
import gtnharch.geom.Geometry;
import gtnharch.geom.ShapeTable;
import gtnharch.platform.Platform;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Dev-only check of the help menu (GTNH_ARCH_DEVTEST=menu): types /rearch into the chat, presses every button, reads the
 * clipboard, then does it again with two shapes that are broken on purpose.
 */
final class MenuTest {
   private static final BlockPos AT = new BlockPos(58, -59, 57), NO_DATA = new BlockPos(60, -60, 59), EMPTY = new BlockPos(56, -60, 59);
   private static final int SPHERE = 33;
   private static int ticks, bad;
   private static String firstLine = "";

   private MenuTest() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         return;
      }
      ticks++;
      try {
         step(mc);
      } catch (Throwable t) {
         t.printStackTrace();
         check("step at tick " + ticks + ": " + t, false);
         ticks = Math.max(ticks, 9999);
      }
      if (ticks >= 10000) {
         System.out.println(bad == 0 ? "[menu] ALL OK" : "[menu] FAIL: " + bad);
         mc.stop();
      }
   }

   private static void step(Minecraft mc) {
      MinecraftServer server = mc.getSingleplayerServer();
      switch (ticks) {
         case 30 -> server.execute(() -> build(server, server.getPlayerList().getPlayer(mc.player.getUUID())));
         case 160 -> {
            // the check calls a shape without faces broken, so none that can be made may be like that
            for (int[] page : ShapeTable.PAGES) {
               for (int shape : page) {
                  if (Geometry.mesh(new Geometry.Key(shape, 0, 0, 0, 0)).faces.isEmpty()) {
                     check("shape " + shape + " has faces", false);
                  }
               }
            }
            open(mc, new ChatScreen("/rearch", false));
         }
         case 170 -> enter(screen(mc));
         case 200 -> {
            check("the menu is open", screen(mc) instanceof HelpMenu);
            layout(mc);
            firstLine = line(mc, "nearby");
            check("the shapes are fine: " + firstLine, firstLine.contains("all fine"));
            shot(mc, "menu_0");
         }
         case 210 -> press(mc, "redraw");
         case 220 -> {
            check("redraw says so", !line(mc, "drawn again").isEmpty());
            check("same shapes after it: " + line(mc, "nearby"), line(mc, "nearby").equals(firstLine));
            mc.keyboardHandler.setClipboard("nothing");
            press(mc, "copy");
         }
         case 230 -> {
            check("copy says so", !line(mc, "Copied").isEmpty());
            layout(mc);
            String text = mc.keyboardHandler.getClipboard();
            System.out.println("[menu] ---- report\n" + text + "[menu] ----");
            has(text, "Mod version: " + Platform.get().modVersion(GtnhArch.MODID) + "\n");
            has(text, "Looking at: " + ShapeTable.title(SPHERE) + " (33)");
            has(text, "material: minecraft:bricks");
            has(text, "second material: minecraft:oak_log[axis=x]");
            has(text, "panels: up minecraft:glowstone");
            has(text, "glow: on");
            has(text, "Cannot be drawn: 0");
            check("nothing is unknown", !text.contains("?"));
            check("no player name", !java.util.regex.Pattern.compile("\\b" + java.util.regex.Pattern.quote(mc.getUser().getName()) + "\\b").matcher(text).find());
            check("no folders", !text.contains(System.getProperty("user.home") + "/") && !text.contains(System.getProperty("user.dir")));
            check("no world name", !text.contains(server.getWorldData().getLevelName() + "\n"));
            shot(mc, "menu_1");
         }
         case 240 -> press(mc, "report");
         case 250 -> {
            check("the link is asked about", screen(mc) instanceof ConfirmLinkScreen);
            shot(mc, "menu_2");
            List<Button> buttons = buttons(screen(mc));
            click(screen(mc), buttons.get(buttons.size() - 1));
         }
         case 260 -> {
            check("back in the menu", screen(mc) instanceof HelpMenu);
            press(mc, "gui.done");
         }
         case 270 -> {
            check("done closes it", screen(mc) == null);
            // two shapes only the client knows of: one nobody sent the data of, one that has nothing to draw
            BlockState shape = GtnhArch.SHAPE.get().defaultBlockState();
            mc.level.setBlock(NO_DATA, shape, 3);
            mc.level.setBlock(EMPTY, shape, 3);
            ((ShapeBE) mc.level.getBlockEntity(EMPTY)).setData(new ShapeData(202, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), null, ""));
            mc.player.setXRot(-80.0F);
            open(mc, new ChatScreen("/rearch", false));
         }
         case 280 -> enter(screen(mc));
         case 300 -> {
            check("two problems: " + line(mc, "nearby"), line(mc, "nearby").startsWith("2 shapes nearby have a problem"));
            press(mc, "copy");
         }
         case 310 -> {
            String text = mc.keyboardHandler.getClipboard();
            has(text, "Looking at: no shape");
            has(text, "Without data: 1");
            has(text, "Cannot be drawn: 1");
            has(text, "First problem: Detail Block (202): has no faces");
            layout(mc);
            shot(mc, "menu_3");
         }
         case 330 -> ticks = 10000;
         default -> {
         }
      }
   }

   private static void build(MinecraftServer server, ServerPlayer sp) {
      sp.setGameMode(GameType.CREATIVE);
      for (String c : new String[]{"difficulty peaceful", "time set 4000", "weather clear"}) {
         server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
      }
      ServerLevel l = server.overworld();
      for (BlockPos p : BlockPos.betweenClosed(40, -60, 40, 75, -50, 70)) {
         l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
      }
      for (BlockPos p : BlockPos.betweenClosed(40, -61, 40, 75, -61, 70)) {
         l.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
      }
      for (int i = 0; i < 5; i++) {
         set(l, new BlockPos(54 + i * 2, -60, 61), i * 7, Blocks.BRICKS.defaultBlockState(), null, Panels.NONE);
      }
      BlockState log = Blocks.OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.X);
      set(l, AT, SPHERE, Blocks.BRICKS.defaultBlockState(), log, Panels.NONE.with(1, Blocks.GLOWSTONE.defaultBlockState()));
      sp.connection.teleport(58.5, -60.0, 53.5, 0F, 2F);
   }

   private static void set(ServerLevel l, BlockPos p, int shape, BlockState mat, BlockState second, Panels panels) {
      l.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, true), 3);
      ((ShapeBE) l.getBlockEntity(p)).setData(new ShapeData(shape, 0, 0, 0, 0, mat, second, "", panels));
   }

   private static void check(String what, boolean ok) {
      System.out.println("[menu] " + (ok ? "ok   " : "FAIL ") + what);
      bad += ok ? 0 : 1;
   }

   private static void has(String text, String part) {
      check("the report has '" + part.trim() + "'", text.contains(part));
   }

   /** the text on the screen that contains this, or "" */
   private static String line(Minecraft mc, String part) {
      for (AbstractWidget w : widgets(screen(mc))) {
         if (!(w instanceof Button) && w.getMessage().getString().contains(part)) {
            return w.getMessage().getString();
         }
      }
      return "";
   }

   private static void press(Minecraft mc, String key) {
      String label = Component.translatable(key.contains(".") ? key : "gui.gtnh_arch.help." + key).getString();
      for (Button b : buttons(screen(mc))) {
         if (b.getMessage().getString().equals(label)) {
            click(screen(mc), b);
            return;
         }
      }
      check("there is a button " + label, false);
   }

   private static List<AbstractWidget> widgets(Screen screen) {
      List<AbstractWidget> out = new ArrayList<>();
      for (GuiEventListener g : screen.children()) {
         if (g instanceof AbstractWidget w) {
            out.add(w);
         }
      }
      return out;
   }

   private static List<Button> buttons(Screen screen) {
      List<Button> out = new ArrayList<>();
      for (AbstractWidget w : widgets(screen)) {
         if (w instanceof Button b) {
            out.add(b);
         }
      }
      return out;
   }

   /** nothing overlaps or sticks out, now and in the smallest window the game allows */
   private static void layout(Minecraft mc) {
      Screen s = screen(mc);
      int w = s.width, h = s.height;
      fits(s);
      resize(mc, s, 320, 240);
      fits(s);
      resize(mc, s, w, h);
   }

   private static void fits(Screen s) {
      List<AbstractWidget> all = widgets(s);
      boolean ok = true;
      for (int i = 0; i < all.size(); i++) {
         AbstractWidget a = all.get(i);
         ok &= a.getX() >= 0 && a.getY() >= 0 && a.getX() + a.getWidth() <= s.width && a.getY() + a.getHeight() <= s.height;
         for (int k = 0; k < i; k++) {
            AbstractWidget b = all.get(k);
            ok &= a.getX() >= b.getX() + b.getWidth() || b.getX() >= a.getX() + a.getWidth() || a.getY() >= b.getY() + b.getHeight() || b.getY() >= a.getY() + a.getHeight();
         }
      }
      check(all.size() + " widgets fit into " + s.width + " x " + s.height, ok);
   }

   // ---- what the versions of the game do differently

   private static Screen screen(Minecraft mc) {
      return mc.gui.screen();
   }

   private static void open(Minecraft mc, Screen s) {
      mc.gui.setScreen(s);
   }

   private static void resize(Minecraft mc, Screen s, int w, int h) {
      s.resize(w, h);
   }

   private static void enter(Screen s) {
      s.keyPressed(new net.minecraft.client.input.KeyEvent(40, 13, 0, false));
   }

   private static void click(Screen s, Button b) {
      net.minecraft.client.input.MouseButtonEvent e = new net.minecraft.client.input.MouseButtonEvent(
         b.getX() + b.getWidth() / 2.0, b.getY() + b.getHeight() / 2.0, new net.minecraft.client.input.MouseButtonInfo(1, 0));
      s.mouseClicked(e, false);
      s.mouseReleased(e);
   }

   private static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, msg -> System.out.println("[menu] " + msg.getString()));
   }
}
