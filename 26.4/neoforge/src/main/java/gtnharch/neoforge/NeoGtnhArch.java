package gtnharch.neoforge;

import gtnharch.GtnhArch;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(GtnhArch.MODID)
public class NeoGtnhArch {
   static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(GtnhArch.MODID);
   static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GtnhArch.MODID);
   static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GtnhArch.MODID);
   static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, GtnhArch.MODID);
   static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GtnhArch.MODID);

   public NeoGtnhArch(IEventBus bus) {
      Platform.HOLDER.set(new NeoPlatform());
      GtnhArch.init(new NeoRegistrar(), NeoShapeBlock::new, NeoShapeBE::new);
      if (gtnharch.platform.Platform.get().isModLoaded("distanthorizons")) {
         gtnharch.compat.DhCompat.tryInit();
      }
      BLOCKS.register(bus);
      ITEMS.register(bus);
      BES.register(bus);
      MENUS.register(bus);
      TABS.register(bus);
      if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) {
         gtnharch.neoforge.client.ClientSetup.registerClient(bus);
      }
   }

   static final class NeoRegistrar implements Registrar {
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
         return BES.register(id, () -> new BlockEntityType<>(factory::create, java.util.Set.of(block.get())));
      }

      @Override
      public <T extends AbstractContainerMenu> Supplier<MenuType<T>> menu(String id, MenuFactory<T> factory) {
         return MENUS.register(id, () -> IMenuTypeExtension.create((menuId, inv, buf) -> factory.create(menuId, inv, buf.readBlockPos())));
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

   static final class NeoPlatform implements Platform {
      @Override
      public void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos) {
         // the client-side menu reads the sawbench position from the extra data
         player.openMenu(new MenuProvider() {
            @Override
            public net.minecraft.network.chat.Component getDisplayName() {
               return provider.getDisplayName();
            }

            @Override
            public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, net.minecraft.world.entity.player.Inventory inv, net.minecraft.world.entity.player.Player p) {
               return provider.createMenu(id, inv, p);
            }

            @Override
            public void writeClientSideData(net.minecraft.world.inventory.AbstractContainerMenu menu, net.minecraft.network.RegistryFriendlyByteBuf buf) {
               buf.writeBlockPos(pos);
            }
         });
      }

      @Override
      public void shapeDataChanged(BlockEntity be) {
         // nothing to refresh: the chunk section is rebuilt and the model reads the block entity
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
         return "NeoForge " + this.modVersion("neoforge");
      }

      @Override
      public boolean mayPlace(net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state, Player player) {
         // a block put into an empty place is asked about by the game when the item has been used
         return !level.getBlockState(pos).is(GtnhArch.SHAPE.get())
            || !net.neoforged.neoforge.event.EventHooks.onBlockPlace(player, net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, pos), net.minecraft.core.Direction.UP);
      }

      @Override
      public double blockReach(Player player) {
         return player.blockInteractionRange();
      }
   }
}
