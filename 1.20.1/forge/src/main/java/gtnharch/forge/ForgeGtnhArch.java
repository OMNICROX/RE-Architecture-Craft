package gtnharch.forge;

import gtnharch.ArchConfig;
import gtnharch.GtnhArch;
import gtnharch.ShapeBlock;
import gtnharch.platform.Platform;
import gtnharch.platform.Registrar;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod(GtnhArch.MODID)
public class ForgeGtnhArch {
   static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, GtnhArch.MODID);
   static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, GtnhArch.MODID);
   static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, GtnhArch.MODID);
   static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, GtnhArch.MODID);
   static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GtnhArch.MODID);

   public ForgeGtnhArch() {
      Platform.HOLDER.set(new ForgePlatform());
      GtnhArch.init(new ForgeRegistrar(), ForgeShapeBlock::new, ForgeShapeBE::new);
      if (gtnharch.platform.Platform.get().isModLoaded("distanthorizons")) {
         gtnharch.compat.DhCompat.tryInit();
      }
      IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
      BLOCKS.register(bus);
      ITEMS.register(bus);
      BES.register(bus);
      MENUS.register(bus);
      TABS.register(bus);
      if (gtnharch.platform.Platform.get().isModLoaded("create")) {
         bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(() -> CreateCompat.init()));
      }
      ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ForgeArchConfig.SPEC);
      ArchConfig.setSource(ForgeArchConfig.INSTANCE);
   }

   static final class ForgeRegistrar implements Registrar {
      @Override
      public <T extends Block> Supplier<T> block(String id, Supplier<T> factory) {
         return BLOCKS.register(id, factory);
      }

      @Override
      public <T extends Item> Supplier<T> item(String id, Supplier<T> factory) {
         return ITEMS.register(id, factory);
      }

      @Override
      public <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(String id, BEFactory<T> factory, Supplier<? extends Block> block) {
         return BES.register(id, () -> BlockEntityType.Builder.of(factory::create, block.get()).build(null));
      }

      @Override
      public <T extends AbstractContainerMenu> Supplier<MenuType<T>> menu(String id, MenuFactory<T> factory) {
         return MENUS.register(id, () -> IForgeMenuType.create(factory::create));
      }

      @Override
      public Supplier<CreativeModeTab> tab(String id, Supplier<CreativeModeTab> factory) {
         return TABS.register(id, factory);
      }

      @Override
      public CreativeModeTab.Builder tabBuilder() {
         return CreativeModeTab.builder();
      }
   }

   static final class ForgePlatform implements Platform {
      @Override
      public void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos) {
         NetworkHooks.openScreen(player, provider, pos);
      }

      @Override
      public void shapeDataChanged(BlockEntity be) {
         be.requestModelDataUpdate();
      }

      @Override
      public boolean isModLoaded(String modId) {
         return ModList.get().isLoaded(modId);
      }

      @Override
      public String modVersion(String modId) {
         return ModList.get().getModContainerById(modId).map(mod -> mod.getModInfo().getVersion().toString()).orElse(null);
      }

      @Override
      public int modCount() {
         return ModList.get().size();
      }

      @Override
      public String loader() {
         return "Forge " + this.modVersion("forge");
      }

      @Override
      public boolean mayPlace(net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state, Player player) {
         // a block put into an empty place is asked about by the game when the item has been used
         return !level.getBlockState(pos).is(GtnhArch.SHAPE.get())
            || !net.minecraftforge.event.ForgeEventFactory.onBlockPlace(player, net.minecraftforge.common.util.BlockSnapshot.create(level.dimension(), level, pos), net.minecraft.core.Direction.UP);
      }

      @Override
      public double blockReach(Player player) {
         return player.getBlockReach();
      }
   }
}
