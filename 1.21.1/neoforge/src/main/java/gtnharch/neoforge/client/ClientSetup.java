package gtnharch.neoforge.client;

import gtnharch.GtnhArch;
import gtnharch.SawbenchBlock;
import gtnharch.client.PlacementPreview;
import gtnharch.client.SawbenchModel;
import gtnharch.client.SawbenchScreen;
import gtnharch.client.ShapeItemModel;
import gtnharch.client.ShapeModels;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

@EventBusSubscriber(modid = GtnhArch.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
   static {
      gtnharch.ArchConfig.setSource(new gtnharch.ConfigFile(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get(), false));
      // NeoForge's way of the loader hooks in the shared model code
      ShapeModels.RENDER_TYPE = (state, model) -> {
         Iterator<RenderType> it = model.getRenderTypes(state, RandomSource.create(42L), ModelData.EMPTY).iterator();
         return it.hasNext() ? it.next() : RenderType.solid();
      };
      ShapeModels.QUAD = (vertices, tint, side, sprite, shade, ao) -> new BakedQuad(vertices, tint, side, sprite, shade, ao);
   }

   private ClientSetup() {
   }

   @SubscribeEvent
   public static void onBake(ModelEvent.ModifyBakingResult e) {
      ShapeModels.clearCaches();
      ShapeItemModel.CACHE.clear();
      Map<ModelResourceLocation, BakedModel> models = e.getModels();
      BakedModel missing = models.get(ModelBakery.MISSING_MODEL_VARIANT);
      for (BlockState state : GtnhArch.SHAPE.get().getStateDefinition().getPossibleStates()) {
         ModelResourceLocation id = BlockModelShaper.stateToModelLocation(state);
         models.put(id, new ShapeBakedModel(models.getOrDefault(id, missing)));
      }
      for (BlockState state : GtnhArch.SAWBENCH.get().getStateDefinition().getPossibleStates()) {
         ModelResourceLocation id = BlockModelShaper.stateToModelLocation(state);
         models.put(id, new SawbenchModel(SawbenchBlock.turn(state.getValue(SawbenchBlock.FACING)), models.getOrDefault(id, missing)));
      }
      replace(models, "shape", m -> new ShapeItemModel(m, false));
      replace(models, "cladding", m -> new ShapeItemModel(m, true));
      replace(models, "sawbench", m -> new SawbenchModel(0, m));
   }

   private static void replace(Map<ModelResourceLocation, BakedModel> models, String item, java.util.function.Function<BakedModel, BakedModel> wrap) {
      ModelResourceLocation id = ModelResourceLocation.inventory(ResourceLocation.fromNamespaceAndPath(GtnhArch.MODID, item));
      BakedModel model = models.get(id);
      if (model != null) {
         models.put(id, wrap.apply(model));
      }
   }

   @SubscribeEvent
   public static void onReloadListeners(RegisterClientReloadListenersEvent e) {
      e.registerReloadListener((ResourceManagerReloadListener) manager -> {
         ShapeModels.clearCaches();
         ShapeItemModel.CACHE.clear();
      });
   }

   @SubscribeEvent
   public static void onScreens(RegisterMenuScreensEvent e) {
      e.register(GtnhArch.SAWBENCH_MENU.get(), SawbenchScreen::new);
   }

   @SubscribeEvent
   public static void onColors(RegisterColorHandlersEvent.Block e) {
      e.register(ShapeModels::blockColor, GtnhArch.SHAPE.get());
   }

   @SubscribeEvent
   public static void onItemColors(RegisterColorHandlersEvent.Item e) {
      e.register(ShapeModels::itemColor, GtnhArch.SHAPE_ITEM.get(), GtnhArch.CLADDING.get());
   }

   /** the placement ghost, drawn after the translucent blocks (game bus) */
   @EventBusSubscriber(modid = GtnhArch.MODID, value = Dist.CLIENT)
   public static final class Game {
      @SubscribeEvent
      public static void onCommands(net.neoforged.neoforge.client.event.RegisterClientCommandsEvent e) {
         e.getDispatcher().register(gtnharch.client.HelpMenu.command());
      }

      @SubscribeEvent
      public static void onRender(RenderLevelStageEvent e) {
         if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            PlacementPreview.render(e.getPoseStack(), e.getCamera());
         }
      }
   }
}
