package gtnharch.compat;

import gtnharch.compat.SawbenchPages.Sawing;
import java.util.List;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.recipe.advanced.IRecipeManagerPlugin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * The Sawbench's pages for blocks other than oak, made only when a player looks one up (uses of a block, recipes of a shape).
 * Nothing is listed without a focus, so the category itself shows oak alone. NEI Rewrite asks JEI's plugins the same way.
 */
class JeiSawbenchLookup implements IRecipeManagerPlugin {
   @Override
   public <V> List<IRecipeType<?>> getRecipeTypes(IFocus<V> focus) {
      return pages(focus).isEmpty() ? List.of() : List.of(JeiSawbench.TYPE);
   }

   @Override
   @SuppressWarnings("unchecked")
   public <T, V> List<T> getRecipes(IRecipeType<T> type, IFocus<V> focus) {
      if (!type.equals(JeiSawbench.TYPE)) {
         return List.of();
      }
      return (List<T>) pages(focus);
   }

   @Override
   public <T> List<T> getRecipes(IRecipeType<T> type) {
      return List.of();
   }

   private static List<Sawing> pages(IFocus<?> focus) {
      ItemStack stack = focus.checkedCast(VanillaTypes.ITEM_STACK).map(f -> f.getTypedValue().getIngredient()).orElse(ItemStack.EMPTY);
      if (stack.isEmpty()) {
         return List.of();
      }
      RecipeIngredientRole role = focus.getRole();
      if (role == RecipeIngredientRole.INPUT) {
         Block block = SawbenchPages.material(stack);
         return block == null || SawbenchPages.listed(block) ? List.of() : SawbenchPages.of(block);
      }
      if (role == RecipeIngredientRole.OUTPUT) {
         Sawing page = SawbenchPages.madeInto(stack);
         return page == null || SawbenchPages.listed(((net.minecraft.world.item.BlockItem) page.material().getItem()).getBlock()) ? List.of() : List.of(page);
      }
      return List.of();
   }
}
