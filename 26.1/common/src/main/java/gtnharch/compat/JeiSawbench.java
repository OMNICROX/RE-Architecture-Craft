package gtnharch.compat;

import gtnharch.GtnhArch;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** The sawbench in JEI: material, arrow, shapes. */
class JeiSawbench implements IRecipeCategory<JeiSawbench.Sawing> {
   record Sawing(ItemStack material, ItemStack shapes) {
   }

   static final IRecipeType<Sawing> TYPE = IRecipeType.create(GtnhArch.MODID, "sawbench", Sawing.class);
   private final IDrawable icon, slot, arrow;

   JeiSawbench(IGuiHelper gui) {
      this.icon = gui.createDrawableItemStack(new ItemStack(GtnhArch.SAWBENCH_ITEM.get()));
      this.slot = gui.getSlotDrawable();
      this.arrow = gui.createDrawable(Identifier.withDefaultNamespace("textures/gui/container/crafting_table.png"), 90, 35, 22, 15);
   }

   @Override
   public IRecipeType<Sawing> getRecipeType() {
      return TYPE;
   }

   @Override
   public Component getTitle() {
      return Component.literal("Sawbench (any full block)");
   }

   @Override
   public int getWidth() {
      return 82;
   }

   @Override
   public int getHeight() {
      return 18;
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
   public void draw(Sawing recipe, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
      this.arrow.draw(graphics, 30, 2);
   }
}
