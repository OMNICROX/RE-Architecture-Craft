package gtnharch.neoforge.client;

import gtnharch.GtnhArch;
import gtnharch.SawbenchBlock;
import gtnharch.client.PlacementPreview;
import gtnharch.client.SawbenchModel;
import gtnharch.client.SawbenchScreen;
import gtnharch.client.ShapeItemModel;
import gtnharch.client.ShapeModels;
import java.util.Map;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import net.neoforged.neoforge.client.model.quad.BakedNormals;

@EventBusSubscriber(modid = GtnhArch.MODID, value = Dist.CLIENT)
public final class ClientSetup {
   static {
      gtnharch.ArchConfig.setSource(new gtnharch.ConfigFile(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get(), false));
      // NeoForge quads carry their own ambient-occlusion flag and vertex normals
      ShapeModels.QUAD = (pos, uv, side, info, normals, colors, ao) -> new BakedQuad(
         pos[0], pos[1], pos[2], pos[3], uv[0], uv[1], uv[2], uv[3], side,
         new BakedQuad.MaterialInfo(
            info.sprite(), info.layer(), info.itemRenderType(), info.itemGlintRenderType(), info.itemGlintSpecialRenderType(),
            info.tintIndex(), info.shadeDirectionOverride(), info.lightEmission(), ao
         ),
         BakedNormals.of(normals[0], normals[1], normals[2], normals[3]),
         colors == null ? BakedColors.DEFAULT : BakedColors.of(colors[0], colors[1], colors[2], colors[3])
      );
   }

   /** 26.4: menu screens and item model types are client registries */
   static final net.neoforged.neoforge.client.registries.DependentDeferredRegister.MenuScreen SCREENS =
      net.neoforged.neoforge.client.registries.DependentDeferredRegister.createMenuScreens(GtnhArch.MODID);
   static final net.neoforged.neoforge.registries.DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.client.renderer.item.ItemModel.Unbaked>> ITEM_MODELS =
      net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.client.core.registries.ClientRegistries.ITEM_MODEL_TYPE, GtnhArch.MODID);

   private ClientSetup() {
   }

   @SubscribeEvent
   public static void onCommands(net.neoforged.neoforge.client.event.RegisterClientCommandsEvent e) {
      e.getDispatcher().register(gtnharch.client.HelpMenu.command());
   }

   /** called from the mod constructor on the client */
   public static void registerClient(net.neoforged.bus.api.IEventBus modBus) {
      SCREENS.register(modBus);
      ITEM_MODELS.register(modBus);
      ITEM_MODELS.register(ShapeItemModel.TYPE.getPath(), () -> ShapeItemModel.Unbaked.MAP_CODEC);
      @SuppressWarnings("unchecked")
      net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<gtnharch.SawbenchMenu>> menu =
         (net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<gtnharch.SawbenchMenu>>) GtnhArch.SAWBENCH_MENU;
      SCREENS.registerScreen(menu, SawbenchScreen::new);
   }

   @SubscribeEvent
   public static void onBake(ModelEvent.ModifyBakingResult e) {
      ShapeModels.clearCaches();
      ShapeItemModel.clearCaches();
      Map<BlockState, BlockStateModel> models = e.getBakingResult().blockStateModels();
      for (BlockState state : GtnhArch.SHAPE.get().getStateDefinition().getPossibleStates()) {
         models.put(state, new NeoShapeModel(e.getBakingResult().getBlockStateModel(state)));
      }
      for (BlockState state : GtnhArch.SAWBENCH.get().getStateDefinition().getPossibleStates()) {
         models.put(state, new SawbenchModel(SawbenchBlock.turn(state.getValue(SawbenchBlock.FACING))));
      }
   }

   @SubscribeEvent
   public static void onReloadListeners(AddClientReloadListenersEvent e) {
      e.addListener(Identifier.fromNamespaceAndPath(GtnhArch.MODID, "caches"), (ResourceManagerReloadListener) manager -> {
         ShapeModels.clearCaches();
         ShapeItemModel.clearCaches();
      });
   }

   @SubscribeEvent
   public static void onColors(RegisterColorHandlersEvent.BlockTintSources e) {
      e.register(ShapeModels.tintSources(), GtnhArch.SHAPE.get());
   }

   /** the placement ghost (game bus) */
   @SubscribeEvent
   public static void onSubmit(SubmitCustomGeometryEvent e) {
      PlacementPreview.render(e.getPoseStack(), e.getSubmitNodeCollector());
   }
}
