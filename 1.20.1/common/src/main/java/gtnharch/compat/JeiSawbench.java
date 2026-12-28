package gtnharch.compat;

import gtnharch.GtnhArch;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import gtnharch.compat.SawbenchPages.Sawing;

/** The sawbench in JEI: material, arrow, shapes. Oak's pages are listed, any other block's come from {@link JeiSawbenchLookup}. */
class JeiSawbench implements IRecipeCategory<Sawing> {
   static final RecipeType<Sawing> TYPE = RecipeType.create(GtnhArch.MODID, "sawbench", Sawing.class);
   private final IDrawable background, icon, slot, arrow;

   JeiSawbench(IGuiHelper gui) {
      this.background = gui.createBlankDrawable(82, 18);
      this.icon = gui.createDrawableItemStack(new ItemStack(GtnhArch.SAWBENCH_ITEM.get()));
      this.slot = gui.getSlotDrawable();
      this.arrow = gui.createDrawable(new ResourceLocation("textures/gui/container/crafting_table.png"), 90, 35, 22, 15);
   }

   @Override
   public RecipeType<Sawing> getRecipeType() {
      return TYPE;
   }

   @Override
   public Component getTitle() {
      return Component.literal("Sawbench (any full block)");
   }

   /** JEI before 15.20 asks for this one instead of the size */
   @Override
   @SuppressWarnings("removal")
   public IDrawable getBackground() {
      return this.background;
   }

   @Override
   public IDrawable getIcon() {
      return this.icon;
   }

   @Override
   public void setRecipe(IRecipeLayoutBuilder builder, Sawing recipe, IFocusGroup focuses) {
      builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setBackground(this.slot, -1, -1).addItemStack(recipe.material());
      builder.addSlot(RecipeIngredientRole.OUTPUT, 65, 1).setBackground(this.slot, -1, -1).addItemStack(recipe.shapes());
   }

   @Override
   public void draw(Sawing recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
      this.arrow.draw(graphics, 30, 2);
   }
}
