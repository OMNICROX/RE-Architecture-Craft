package gtnharch.devtest;

/** The JEI half of {@link ViewerTest}, loaded only when JEI (or NEI's JEI host) is there. */
final class ViewerJei {
   private ViewerJei() {
   }

   /** how many recipes JEI itself has for the stack as output and as input, per category */
   static void count(net.minecraft.world.item.ItemStack stack) {
      var jei = JeiTest.runtime();
      if (jei == null) {
         return;
      }
      try {
         var f = jei.getJeiHelpers().getFocusFactory();
         for (var role : new mezz.jei.api.recipe.RecipeIngredientRole[] {mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT, mezz.jei.api.recipe.RecipeIngredientRole.INPUT}) {
            var focus = f.createFocus(role, mezz.jei.api.constants.VanillaTypes.ITEM_STACK, stack);
            StringBuilder b = new StringBuilder();
            jei.getRecipeManager().createRecipeCategoryLookup().limitFocus(java.util.List.of(focus)).get().forEach(c -> b.append(' ')
               .append(c.getRecipeType().getUid()).append('=').append(jei.getRecipeManager().createRecipeLookup(c.getRecipeType()).limitFocus(java.util.List.of(focus)).get().count()));
            System.out.println("[viewer] JEI " + role + " of " + stack.getHoverName().getString() + ":" + b);
         }
         System.out.println("[viewer] JEI uid " + jei.getIngredientManager().getIngredientHelper(mezz.jei.api.constants.VanillaTypes.ITEM_STACK).getUniqueId(stack, mezz.jei.api.ingredients.subtypes.UidContext.Recipe));
      } catch (Throwable e) {
         System.out.println("[viewer] JEI count: " + e);
      }
   }

   static void search(String text) {
      try {
         if (JeiTest.runtime() != null) {
            JeiTest.runtime().getIngredientFilter().setFilterText(text);
            System.out.println("[viewer] JEI search: " + text);
         }
      } catch (Throwable e) {
         System.out.println("[viewer] JEI search: " + e);
      }
   }
}
