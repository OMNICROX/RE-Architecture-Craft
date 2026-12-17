package gtnharch.compat;

import gtnharch.Detail;
import gtnharch.GtnhArch;
import gtnharch.ShapeItems;
import gtnharch.geom.ShapeTable;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** What JEI has to know about shapes. Only JEI loads this class. */
@JeiPlugin
public class JeiCompat implements IModPlugin {
   @Override
   public ResourceLocation getPluginUid() {
      return ResourceLocation.fromNamespaceAndPath(GtnhArch.MODID, "jei");
   }

   /** every shape is the same item: JEI would list a single one of them without this. Whether it glows makes no difference. */
   @Override
   public void registerItemSubtypes(ISubtypeRegistration r) {
      r.registerSubtypeInterpreter(GtnhArch.SHAPE_ITEM.get(), (Subtype) ShapeItems::dataOf);
      r.registerSubtypeInterpreter(GtnhArch.CLADDING.get(), (Subtype) ShapeItems::claddingMaterial);
   }

   private interface Subtype extends ISubtypeInterpreter<ItemStack> {
      Object of(ItemStack stack);

      @Override
      default Object getSubtypeData(ItemStack stack, UidContext context) {
         return this.of(stack);
      }

      /** for what older versions of JEI saved */
      @Override
      default String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
         return String.valueOf(this.of(stack));
      }
   }

   @Override
   public void registerCategories(IRecipeCategoryRegistration r) {
      r.addRecipeCategories(new JeiSawbench(r.getJeiHelpers().getGuiHelper()));
   }

   @Override
   public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
      r.addRecipeCatalyst(new ItemStack(GtnhArch.SAWBENCH_ITEM.get()), JeiSawbench.TYPE);
   }

   /** what the sawbench makes of oak planks, page by page */
   @Override
   public void registerRecipes(IRecipeRegistration r) {
      BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
      List<JeiSawbench.Sawing> all = new ArrayList<>();
      BitSet seen = new BitSet();
      for (int[] page : ShapeTable.PAGES) {
         for (int shape : page) {
            if (seen.get(shape)) {
               continue;
            }
            seen.set(shape);
            int made = ShapeTable.MADE[shape];
            all.add(new JeiSawbench.Sawing(new ItemStack(Blocks.OAK_PLANKS, ShapeTable.USED[shape]),
               shape == 60 ? ShapeItems.cladding(planks, made) : ShapeItems.shape(shape, planks, made, false)));
         }
      }
      for (int piece : Detail.ENTRIES) {
         all.add(new JeiSawbench.Sawing(new ItemStack(Blocks.OAK_PLANKS), Detail.stack(piece, planks, Detail.made(piece))));
      }
      r.addRecipes(JeiSawbench.TYPE, all);
   }
}
