package gtnharch.compat;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.ListEmiIngredient;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import gtnharch.Detail;
import gtnharch.GtnhArch;
import gtnharch.ShapeItems;
import gtnharch.compat.SawbenchPages.Sawing;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * The Sawbench in EMI. EMI has no lookups made on demand like JEI's, so each shape is one page whose material slot holds every
 * block the bench takes: looking up the uses of any of them finds the shapes, and a shape of any material finds its page
 * (shapes compare by shape here, not by material). Both slots turn through the blocks together, so the shape shown is always
 * the one the block shown makes.
 */
@EmiEntrypoint
public class EmiCompat implements EmiPlugin {
   static final EmiRecipeCategory SAWING = new EmiRecipeCategory(ResourceLocation.fromNamespaceAndPath(GtnhArch.MODID, "sawing"),
      EmiStack.of(GtnhArch.SAWBENCH_ITEM.get())) {
      @Override
      public Component getName() {
         return Component.literal("Sawbench (any full block)");
      }
   };

   @Override
   public void register(EmiRegistry registry) {
      registry.addCategory(SAWING);
      registry.addWorkstation(SAWING, EmiStack.of(GtnhArch.SAWBENCH_ITEM.get()));
      // a shape is the same page whatever it is made of; JEI's subtypes still tell them apart in the item list
      registry.setDefaultComparison(GtnhArch.SHAPE_ITEM.get(), Comparison.compareData(s -> kind(s.getItemStack())));
      registry.setDefaultComparison(GtnhArch.CLADDING.get(), Comparison.compareData(s -> "panel"));
      List<ItemStack> materials = SawbenchPages.materials();
      materials.sort((a, b) -> Boolean.compare(!SawbenchPages.listed(SawbenchPages.material(a)), !SawbenchPages.listed(SawbenchPages.material(b))));
      List<EmiStack> blocks = new ArrayList<>(materials.size());
      for (ItemStack m : materials) {
         blocks.add(EmiStack.of(m));
      }
      int n = 0;
      for (int shape : SawbenchPages.shapes()) {
         registry.addRecipe(new Page("shape/" + shape, blocks, b -> SawbenchPages.shape(shape, b.getBlock())));
         n++;
      }
      for (int piece : Detail.ENTRIES) {
         registry.addRecipe(new Page("detail/" + piece, blocks, b -> SawbenchPages.detail(piece, b.getBlock())));
         n++;
      }
      // EMI's copy of the JEI pages, when JEI is installed too
      registry.removeRecipes(r -> r.getCategory() != SAWING && r.getCategory().getId().equals(ResourceLocation.fromNamespaceAndPath(GtnhArch.MODID, "sawbench")));
      org.slf4j.LoggerFactory.getLogger("gtnh_arch").info("EMI: {} Sawbench pages, {} blocks the bench takes", n, blocks.size());
   }

   /** what a shape item is, without its material */
   static String kind(ItemStack stack) {
      int piece = Detail.codeOf(stack);
      return piece >= 0 ? "d" + piece : "s" + ShapeItems.shapeOf(stack);
   }

   /** one shape (or piece) in every block */
   static final class Page implements EmiRecipe {
      private final ResourceLocation id;
      private final List<EmiStack> blocks;
      private final IntFunction<Sawing> at;
      private final Sawing oak;
      private final EmiIngredient input;
      private final List<EmiStack> output;
      private int shownIndex = -1;
      private Sawing shown;

      Page(String id, List<EmiStack> blocks, java.util.function.Function<BlockItem, Sawing> saw) {
         this.id = ResourceLocation.fromNamespaceAndPath(GtnhArch.MODID, "/sawbench/" + id);
         this.blocks = blocks;
         this.at = i -> saw.apply((BlockItem) blocks.get(i).getItemStack().getItem());
         this.oak = saw.apply((BlockItem) Blocks.OAK_PLANKS.asItem());
         this.input = new ListEmiIngredient(blocks, this.oak.material().getCount());
         this.output = List.of(EmiStack.of(this.oak.shapes()));
      }

      @Override
      public EmiRecipeCategory getCategory() {
         return SAWING;
      }

      @Override
      public ResourceLocation getId() {
         return this.id;
      }

      @Override
      public List<EmiIngredient> getInputs() {
         return List.of(this.input);
      }

      @Override
      public List<EmiStack> getOutputs() {
         return this.output;
      }

      @Override
      public int getDisplayWidth() {
         return 82;
      }

      @Override
      public int getDisplayHeight() {
         return 18;
      }

      @Override
      public boolean supportsRecipeTree() {
         return false;
      }

      /** the page as shown now: one block a second, like EMI's own cycling */
      private Sawing now() {
         int i = this.blocks.isEmpty() ? -1 : (int) (System.currentTimeMillis() / 1000L % this.blocks.size());
         if (i < 0) {
            return this.oak;
         }
         if (i != this.shownIndex) {
            this.shownIndex = i;
            this.shown = this.at.apply(i);
         }
         return this.shown;
      }

      @Override
      public void addWidgets(WidgetHolder w) {
         w.add(new SlotWidget(this.input, 0, 0) {
            @Override
            public EmiIngredient getStack() {
               return EmiStack.of(Page.this.now().material());
            }
         });
         w.addTexture(EmiTexture.EMPTY_ARROW, 29, 1);
         w.add(new SlotWidget(this.output.get(0), 64, 0) {
            @Override
            public EmiIngredient getStack() {
               return EmiStack.of(Page.this.now().shapes());
            }
         }.recipeContext(this));
      }
   }
}
