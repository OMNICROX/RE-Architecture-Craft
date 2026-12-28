package gtnharch.compat;

import gtnharch.GtnhArch;
import gtnharch.ShapeItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** What JEI has to know about shapes. Only JEI loads this class. */
@JeiPlugin
public class JeiCompat implements IModPlugin {
   @Override
   public ResourceLocation getPluginUid() {
      return new ResourceLocation(GtnhArch.MODID, "jei");
   }

   /** every shape is the same item: JEI would list a single one of them without this. Whether it glows makes no difference. */
   @Override
   public void registerItemSubtypes(ISubtypeRegistration r) {
      r.registerSubtypeInterpreter(GtnhArch.SHAPE_ITEM.get(), (stack, context) -> String.valueOf(ShapeItems.dataOf(stack)));
      r.registerSubtypeInterpreter(GtnhArch.CLADDING.get(), (stack, context) -> String.valueOf(ShapeItems.claddingMaterial(stack)));
   }

   @Override
   public void registerCategories(IRecipeCategoryRegistration r) {
      r.addRecipeCategories(new JeiSawbench(r.getJeiHelpers().getGuiHelper()));
   }

   @Override
   public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
      r.addRecipeCatalyst(new ItemStack(GtnhArch.SAWBENCH_ITEM.get()), JeiSawbench.TYPE);
   }

   /** what the sawbench makes of oak planks, page by page; other blocks are worked out when looked up */
   @Override
   public void registerRecipes(IRecipeRegistration r) {
      r.addRecipes(JeiSawbench.TYPE, SawbenchPages.of(Blocks.OAK_PLANKS));
   }

   /** uses of any block the bench takes, recipes of a shape in any material: like AE2's facades */
   @Override
   public void registerAdvanced(IAdvancedRegistration r) {
      r.addRecipeManagerPlugin(new JeiSawbenchLookup());
   }
}
