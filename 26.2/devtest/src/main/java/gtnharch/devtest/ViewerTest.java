package gtnharch.devtest;

import gtnharch.Detail;
import gtnharch.ShapeItems;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

/**
 * Dev-only check of the recipe viewers (GTNH_ARCH_DEVTEST=viewer with -Pjei, -Pemi or -Pnei): the way a player does it, by
 * pointing at a stack in the inventory and pressing U (uses) or R (recipes). Hotbar: mossy cobblestone, a Roof Tile and a
 * detail piece of mossy cobblestone, a Roof Tile of oak. Screenshots viewer_*.png; the screens opened are logged.
 */
final class ViewerTest {
   private static int ticks = -1;
   private static final boolean JEI = present("mezz.jei.api.IModPlugin");

   private static boolean present(String name) {
      try {
         Class.forName(name);
         return true;
      } catch (ClassNotFoundException e) {
         return false;
      }
   }

   private ViewerTest() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         return;
      }
      int wait = Integer.getInteger("viewer.wait", envInt("GTNH_ARCH_VIEWER_WAIT", 400));
      switch (++ticks) {
         case 40 -> mc.getSingleplayerServer().execute(() -> {
            ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            sp.setGameMode(GameType.SURVIVAL);
            var mossy = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            sp.getInventory().setItem(0, new ItemStack(Blocks.MOSSY_COBBLESTONE, 16));
            sp.getInventory().setItem(1, ShapeItems.shape(gtnharch.compat.SawbenchPages.shapes()[1], mossy, 1, false));
            sp.getInventory().setItem(2, Detail.stack(Detail.ENTRIES[0], mossy, 1));
            sp.getInventory().setItem(3, ShapeItems.shape(gtnharch.compat.SawbenchPages.shapes()[1], Blocks.OAK_PLANKS.defaultBlockState(), 1, false));
         });
         default -> {
         }
      }
      int t = ticks - wait;
      if (t == 0) {
         mc.gui.setScreen(new InventoryScreen(mc.player));
      } else if (t == 10) {
         search("@gtnh_arch");
      } else if (t == 50) {
         shot(mc, "viewer_1_list");
         search("");
      }
      String[] names = {"viewer_2_uses_mossy", "viewer_3_recipe_mossy_shape", "viewer_4_recipe_mossy_detail", "viewer_5_recipe_oak_shape"};
      int[] keys = {GLFW.GLFW_KEY_U, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_R};
      for (int i = 0; i < 4; i++) {
         int s = 60 + i * 80;
         if (t == s) {
            mc.gui.setScreen(new InventoryScreen(mc.player));
         } else if (t == s + 10) {
            point(mc, i);
         } else if (t == s + 20) {
            press(mc, keys[i], i);
         } else if (t == s + 60) {
            shot(mc, names[i]);
         }
      }
      if (t == 380) {
         mc.gui.setScreen(null);
      }
      if (t == 400) {
         System.out.println("[viewer] done");
         mc.stop();
      }
   }

   /** types into whichever viewer's search: JEI through its runtime, EMI through its API */
   private static void search(String text) {
      if (JEI) {
         ViewerJei.search(text);
      }
      try {
         Class.forName("dev.emi.emi.api.EmiApi").getMethod("setSearchText", String.class).invoke(null, text);
         System.out.println("[viewer] EMI search: " + text);
      } catch (ClassNotFoundException e) {
         // no EMI
      } catch (Throwable e) {
         System.out.println("[viewer] EMI search: " + e);
      }
   }

   private static int envInt(String name, int fallback) {
      try {
         return Integer.parseInt(System.getenv(name));
      } catch (RuntimeException e) {
         return fallback;
      }
   }

   /** the pointer on hotbar slot {@code slot} of the inventory screen, as GLFW would move it */
   private static void point(Minecraft mc, int slot) {
      double scale = mc.getWindow().getGuiScale();
      int left = (mc.getWindow().getGuiScaledWidth() - 176) / 2;
      int top = (mc.getWindow().getGuiScaledHeight() - 166) / 2;
      double x = (left + 8 + 18 * slot + 8) * scale;
      double y = (top + 142 + 8) * scale;
      long window = mc.getWindow().handle();
      GLFW.glfwSetCursorPos(window, x, y);
      setMouse(mc, x, y);
   }

   /** a key press and release, as GLFW would hand them over */
   private static void press(Minecraft mc, int key, int slot) {
      long window = mc.getWindow().handle();
      int scancode = GLFW.glfwGetKeyScancode(key);
      keyPress(mc, window, GLFW.GLFW_PRESS, new net.minecraft.client.input.KeyEvent(key, scancode, 0));
      keyPress(mc, window, GLFW.GLFW_RELEASE, new net.minecraft.client.input.KeyEvent(key, scancode, 0));
      if (JEI) {
         ViewerJei.count(mc.player.getInventory().getItem(slot));
      }
      System.out.println("[viewer] pressed " + GLFW.glfwGetKeyName(key, scancode) + " on slot " + slot + " -> "
         + (mc.gui.screen() == null ? "no screen" : mc.gui.screen().getClass().getName() + " \"" + mc.gui.screen().getTitle().getString() + "\""));
   }

   /** the keyboard handler's own entry for a key event (private here) */
   private static void keyPress(Minecraft mc, long window, int action, net.minecraft.client.input.KeyEvent event) {
      try {
         for (java.lang.reflect.Method m : mc.keyboardHandler.getClass().getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 3 && p[0] == long.class && p[1] == int.class && p[2] == net.minecraft.client.input.KeyEvent.class) {
               m.setAccessible(true);
               m.invoke(mc.keyboardHandler, window, action, event);
               return;
            }
         }
         System.out.println("[viewer] no key entry found");
      } catch (ReflectiveOperationException e) {
         System.out.println("[viewer] key: " + e);
      }
   }

   /** the mouse handler's own position (its first two double fields), in case the X server sends no move */
   private static void setMouse(Minecraft mc, double x, double y) {
      try {
         int n = 0;
         for (Field f : mc.mouseHandler.getClass().getDeclaredFields()) {
            if (f.getType() == double.class && !Modifier.isStatic(f.getModifiers()) && n < 2) {
               f.setAccessible(true);
               f.setDouble(mc.mouseHandler, n++ == 0 ? x : y);
            }
         }
      } catch (ReflectiveOperationException e) {
         System.out.println("[viewer] mouse: " + e);
      }
   }

   private static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, msg -> System.out.println("[viewer] " + msg.getString()));
   }
}
