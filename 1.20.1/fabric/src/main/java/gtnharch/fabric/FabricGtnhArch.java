package gtnharch.fabric;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.platform.Platform;
import gtnharch.platform.Registrar;
import java.util.function.Supplier;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class FabricGtnhArch implements ModInitializer {
   @Override
   public void onInitialize() {
      Platform.HOLDER.set(new FabricPlatform());
      GtnhArch.init(new FabricRegistrar(), FabricShapeBlock::new, ShapeBE::new);
      if (gtnharch.platform.Platform.get().isModLoaded("distanthorizons")) {
         gtnharch.compat.DhCompat.tryInit();
      }
      if (gtnharch.platform.Platform.get().isModLoaded("create")) {
         CreateCompat.init();
      }
      // taking one piece off a detail block instead of breaking the whole block (Forge: onDestroyedByPlayer). Last in
      // line: this does the breaking itself, so whoever protects the place has to have had its say before
      ResourceLocation last = id("pieces");
      PlayerBlockBreakEvents.BEFORE.addPhaseOrdering(net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, last);
      PlayerBlockBreakEvents.BEFORE.register(last, (level, player, pos, state, be) ->
         !(state.getBlock() instanceof ShapeBlock) || !ShapeBlock.breakDetailPiece(state, level, pos, player,
            FabricShapeBlock.harvests(ShapeBlock.minedAs(level, pos, player), player.getMainHandItem()) || !ShapeBlock.minedByHand(level, pos, player)));
   }

   static ResourceLocation id(String path) {
      return new ResourceLocation(GtnhArch.MODID, path);
   }

   static final class FabricRegistrar implements Registrar {
      @Override
      public <T extends Block> Supplier<T> block(String id, Supplier<T> factory) {
         T block = Registry.register(BuiltInRegistries.BLOCK, id(id), factory.get());
         return () -> block;
      }

      @Override
      public <T extends Item> Supplier<T> item(String id, Supplier<T> factory) {
         T item = Registry.register(BuiltInRegistries.ITEM, id(id), factory.get());
         return () -> item;
      }

      @Override
      public <T extends BlockEntity> Supplier<BlockEntityType<T>> blockEntity(String id, BEFactory<T> factory, Supplier<? extends Block> block) {
         BlockEntityType<T> type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(id),
            FabricBlockEntityTypeBuilder.create(factory::create, block.get()).build());
         return () -> type;
      }

      @Override
      public <T extends AbstractContainerMenu> Supplier<MenuType<T>> menu(String id, MenuFactory<T> factory) {
         MenuType<T> type = Registry.register(BuiltInRegistries.MENU, id(id), new ExtendedScreenHandlerType<>(factory::create));
         return () -> type;
      }

      @Override
      public Supplier<CreativeModeTab> tab(String id, Supplier<CreativeModeTab> factory) {
         CreativeModeTab tab = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id(id), factory.get());
         return () -> tab;
      }

      @Override
      public CreativeModeTab.Builder tabBuilder() {
         return FabricItemGroup.builder();
      }
   }

   static final class FabricPlatform implements Platform {
      @Override
      public void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos) {
         player.openMenu(new ExtendedScreenHandlerFactory() {
            @Override
            public void writeScreenOpeningData(ServerPlayer p, FriendlyByteBuf buf) {
               buf.writeBlockPos(pos);
            }

            @Override
            public Component getDisplayName() {
               return provider.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
               return provider.createMenu(id, inv, p);
            }
         });
      }

      @Override
      public void shapeDataChanged(BlockEntity be) {
         // nothing to refresh: the chunk section is rebuilt and the model reads the block entity
      }

      @Override
      public boolean isModLoaded(String modId) {
         return FabricLoader.getInstance().isModLoaded(modId);
      }

      @Override
      public String modVersion(String modId) {
         return FabricLoader.getInstance().getModContainer(modId).map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse(null);
      }

      @Override
      public int modCount() {
         return FabricLoader.getInstance().getAllMods().stream().filter(mod -> mod.getContainingMod().isEmpty()).mapToInt(mod -> 1).sum();
      }

      @Override
      public String loader() {
         return "Fabric " + this.modVersion("fabricloader") + ", Fabric API " + this.modVersion("fabric-api");
      }

      @Override
      public boolean mayPlace(net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state, Player player) {
         return Protection.mayPlace(level, pos, state, player);
      }

      @Override
      public double blockReach(Player player) {
         return player.getAbilities().instabuild ? 5.0 : 4.5;
      }
   }
}
