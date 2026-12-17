package gtnharch;

import gtnharch.geom.ShapeTable;
import gtnharch.platform.Registrar;
import java.util.HashSet;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;

/** The mod's objects. Each loader calls {@link #init} with its own {@link Registrar}. */
public final class GtnhArch {
   public static final String MODID = "gtnh_arch";
   public static Supplier<ShapeBlock> SHAPE;
   public static Supplier<SawbenchBlock> SAWBENCH;
   @SuppressWarnings("unchecked")
   public static final Supplier<Block>[] GLAXX = new Supplier[16];
   @SuppressWarnings("unchecked")
   public static final Supplier<Item>[] GLAXX_ITEMS = new Supplier[16];
   public static Supplier<Item> SHAPE_ITEM;
   public static Supplier<Item> SAWBENCH_ITEM;
   public static Supplier<Item> CLADDING;
   public static Supplier<Item> HAMMER;
   public static Supplier<Item> CHISEL;
   public static Supplier<Item> GLOWBRUSH;
   public static Supplier<Item> SAWBLADE;
   public static Supplier<Item> PULLEY;
   public static Supplier<BlockEntityType<ShapeBE>> SHAPE_BE;
   public static Supplier<BlockEntityType<SawbenchBE>> SAWBENCH_BE;
   public static Supplier<MenuType<SawbenchMenu>> SAWBENCH_MENU;
   public static Supplier<CreativeModeTab> TAB;

   private GtnhArch() {
   }

   /** 26.x blocks and items must know their id before they are made */
   static Properties bp(String id, Properties p) {
      return p.setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.Identifier.fromNamespaceAndPath(MODID, id)));
   }

   static net.minecraft.world.item.Item.Properties ip(String id) {
      return new net.minecraft.world.item.Item.Properties()
         .setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath(MODID, id)));
   }

   /** @param shapeBE makes the shape block entity (a loader may use its own subclass) */
   public static void init(Registrar r, java.util.function.Function<Properties, ShapeBlock> shapeBlock, Registrar.BEFactory<ShapeBE> shapeBE) {
   SHAPE = r.block(
      "shape",
      () -> shapeBlock.apply(
            bp("shape", Properties.of())
               .mapColor(MapColor.STONE)
               .strength(1.5F, 6.0F)
               .sound(BlockSoundSets.STONE)
               .noOcclusion()
               .dynamicShape()
               .forceSolidOn()
               .lightLevel(var0x -> var0x.getValue(ShapeBlock.GLOW) ? 15 : 0)
               .isViewBlocking((var0x, var1x, var2, box) -> false)
               .isSuffocating((var0x, var1x, var2) -> false)
               .isRedstoneConductor((var0x, var1x, var2) -> false)
         )
   );
   SAWBENCH = r.block(
      "sawbench", () -> new SawbenchBlock(bp("sawbench", Properties.of()).mapColor(MapColor.WOOD).strength(2.0F).sound(BlockSoundSets.WOOD).noOcclusion())
   );
      for (int var0 = 0; var0 < 16; var0++) {
         int var1 = var0;
         GLAXX[var0] = r.block("glaxx_" + var0, () -> new net.minecraft.world.level.block.TransparentBlock(bp("glaxx_" + var1, Properties.ofFullCopy(Blocks.GLASS))) {
         });
         GLAXX_ITEMS[var0] = r.item("glaxx_" + var0, () -> new BlockItem(GLAXX[var1].get(), ip("glaxx_" + var1).useBlockDescriptionPrefix()));
      }

      SHAPE_ITEM = r.item("shape", () -> new ShapeItem(ip("shape").useBlockDescriptionPrefix()));
      SAWBENCH_ITEM = r.item("sawbench", () -> new BlockItem(SAWBENCH.get(), ip("sawbench").useBlockDescriptionPrefix()));
      CLADDING = r.item("cladding", () -> new CladdingItem(ip("cladding")));
      HAMMER = r.item("hammer", () -> new ToolItems.Hammer(ip("hammer").stacksTo(1)));
      CHISEL = r.item("chisel", () -> new ToolItems.Chisel(ip("chisel").stacksTo(1)));
      GLOWBRUSH = r.item("glowbrush", () -> new ToolItems.GlowBrush(ip("glowbrush").stacksTo(1)));
      SAWBLADE = r.item("sawblade", () -> new Item(ip("sawblade")));
      PULLEY = r.item("large_pulley", () -> new Item(ip("large_pulley")));
      SHAPE_BE = r.blockEntity("shape", shapeBE, SHAPE);
      SAWBENCH_BE = r.blockEntity("sawbench", SawbenchBE::new, SAWBENCH);
      SAWBENCH_MENU = r.menu("sawbench", SawbenchMenu::new);
      TAB = r.tab(
         "main",
         () -> r.tabBuilder()
               .title(Component.literal("ArchitectureCraft"))
               .icon(() -> new ItemStack(SAWBENCH_ITEM.get()))
               .displayItems((var0x, var1x) -> {
                  var1x.accept(SAWBENCH_ITEM.get());
                  var1x.accept(HAMMER.get());
                  var1x.accept(CHISEL.get());
                  var1x.accept(GLOWBRUSH.get());
                  var1x.accept(SAWBLADE.get());
                  var1x.accept(PULLEY.get());
                  var1x.accept(ShapeItems.cladding(Blocks.OAK_PLANKS.defaultBlockState(), 1));

                  for (Supplier<Item> var5 : GLAXX_ITEMS) {
                     var1x.accept((ItemLike)var5.get());
                  }

                  HashSet var8 = new HashSet();

                  for (int var9 = 0; var9 < ShapeTable.PAGES.length; var9++) {
                     for (int var7 : ShapeTable.PAGES[var9]) {
                        if (var8.add(var7)) {
                           var1x.accept(ShapeItems.shape(var7, Blocks.OAK_PLANKS.defaultBlockState(), 1, var9 == 6));
                        }
                     }
                  }

                  for (int var15 : Detail.ENTRIES) {
                     var1x.accept(Detail.stack(var15, Blocks.OAK_PLANKS.defaultBlockState(), 1));
                  }
               })
               .build()
      );
   }
}
