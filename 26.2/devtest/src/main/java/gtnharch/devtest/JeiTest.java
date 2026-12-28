package gtnharch.devtest;

import gtnharch.Detail;
import gtnharch.GtnhArch;
import gtnharch.ShapeItems;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Dev-only check (GTNH_ARCH_DEVTEST=jei with -Pjei): JEI lists every shape and knows the mod's recipes. */
@JeiPlugin
public class JeiTest implements IModPlugin {
   private static IJeiRuntime jei;
   private static int ticks = -1;
   private static int failed;

   @Override
   public Identifier getPluginUid() {
      return Identifier.fromNamespaceAndPath("gtnh_arch_devtest", "jei");
   }

   static IJeiRuntime runtime() {
      return jei;
   }

   @Override
   public void onRuntimeAvailable(IJeiRuntime runtime) {
      jei = runtime;
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         return;
      }
      switch (++ticks) {
         case 40 -> mc.getSingleplayerServer().getPlayerList().getPlayers().get(0).setGameMode(GameType.SURVIVAL);
         case 80 -> data();
         case 90 -> {
            jei.getIngredientFilter().setFilterText("@gtnh_arch");
            mc.gui.setScreen(new InventoryScreen(mc.player));
         }
         case 130 -> shot(mc, "jei_1_list");
         case 135 -> jei.getRecipesGui().show(List.of(output(ShapeItems.shape(91, Blocks.OAK_PLANKS.defaultBlockState(), 1, true))));
         case 160 -> shot(mc, "jei_2_shape");
         case 165 -> jei.getRecipesGui().show(List.of(output(new ItemStack(GtnhArch.SAWBENCH_ITEM.get()))));
         case 190 -> shot(mc, "jei_3_sawbench");
         case 200 -> {
            System.out.println("[jei] " + (failed == 0 ? "ALL OK" : failed + " FAILED"));
            mc.stop();
         }
         default -> {
         }
      }
   }

   private static void data() {
      check(jei != null, "JEI runs");
      long shapes = jei.getIngredientManager().getAllItemStacks().stream().filter(s -> s.is(GtnhArch.SHAPE_ITEM.get())).count();
      check(shapes > 100, "shapes in JEI's list: " + shapes);
      for (var item : List.of(GtnhArch.SAWBENCH_ITEM, GtnhArch.CHISEL, GtnhArch.GLOWBRUSH, GtnhArch.SAWBLADE, GtnhArch.PULLEY, GtnhArch.HAMMER)) {
         long n = count(RecipeTypes.CRAFTING, output(new ItemStack(item.get())));
         check(n == 1, "crafting recipes for " + item.get() + ": " + n);
      }
      IRecipeType<?> sawing = jei.getRecipeManager().getRecipeType(Identifier.fromNamespaceAndPath(GtnhArch.MODID, "sawbench")).orElse(null);
      check(sawing != null, "sawbench category");
      if (sawing != null) {
         long all = jei.getRecipeManager().createRecipeLookup(sawing).get().count();
         check(all > 100, "sawbench recipes: " + all);
         // each entry of the list finds how it is made, and only that (60, the face panel, is sawn as the item "cladding")
         for (ItemStack s : jei.getIngredientManager().getAllItemStacks()) {
            if (s.is(GtnhArch.SHAPE_ITEM.get()) && ShapeItems.shapeOf(s) != 60 || s.is(GtnhArch.CLADDING.get())) {
               long n = count(sawing, output(s));
               if (n != 1) {
                  check(false, n + " recipes for " + s.getHoverName().getString() + " " + ShapeItems.dataOf(s));
               }
            }
         }
         check(count(sawing, output(ShapeItems.shape(91, Blocks.DIRT.defaultBlockState(), 1, false))) == 0, "a dirt shape is not one of planks");
         check(count(sawing, output(Detail.stack(Detail.ENTRIES[0], Blocks.OAK_PLANKS.defaultBlockState(), 1))) == 1, "a detail piece is sawn");
      }
   }

   private static IFocus<ItemStack> output(ItemStack stack) {
      return jei.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
   }

   private static long count(IRecipeType<?> type, IFocus<?> focus) {
      return jei.getRecipeManager().createRecipeLookup(type).limitFocus(List.of(focus)).get().count();
   }

   private static void check(boolean ok, String what) {
      System.out.println("[jei] " + (ok ? "ok   " : "FAIL ") + what);
      if (!ok) {
         failed++;
      }
   }

   private static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, msg -> System.out.println("[jei] " + msg.getString()));
   }
}
