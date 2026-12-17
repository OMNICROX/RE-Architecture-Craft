package gtnharch.forge.client;

import gtnharch.client.SawbenchScreen;
import gtnharch.client.SawbenchModel;
import gtnharch.client.ShapeItemModel;
import gtnharch.client.ShapeModels;
import gtnharch.client.EmissionMaps;
import gtnharch.client.PlacementPreview;
import gtnharch.GtnhArch;
import gtnharch.SawbenchBlock;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.ModelEvent.ModifyBakingResult;
import net.minecraftforge.client.event.RegisterColorHandlersEvent.Block;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "gtnh_arch",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class ClientSetup {
   @SubscribeEvent
   public static void onBake(ModifyBakingResult var0) {
      ShapeModels.clearCaches();

      for (BlockState var2 : GtnhArch.SHAPE.get().getStateDefinition().getPossibleStates()) {
         ModelResourceLocation var3 = BlockModelShaper.stateToModelLocation(var2);
         BakedModel var4 = var0.getModels().get(var3);
         if (var4 == null) {
            var4 = var0.getModels().get(ModelBakery.MISSING_MODEL_LOCATION);
         }

         var0.getModels().put(var3, new ShapeBakedModel(var4));
      }

      for (BlockState var7 : GtnhArch.SAWBENCH.get().getStateDefinition().getPossibleStates()) {
         ModelResourceLocation var9 = BlockModelShaper.stateToModelLocation(var7);
         BakedModel var10 = var0.getModels().get(var9);
         if (var10 == null) {
            var10 = var0.getModels().get(ModelBakery.MISSING_MODEL_LOCATION);
         }

         var0.getModels().put(var9, new SawbenchModel(SawbenchBlock.turn(var7.getValue(SawbenchBlock.FACING)), var10));
      }

      ShapeItemModel.CACHE.clear();
      replaceItem(var0, "shape", false);
      replaceItem(var0, "cladding", true);
      ModelResourceLocation var6 = new ModelResourceLocation(new ResourceLocation("gtnh_arch", "sawbench"), "inventory");
      BakedModel var8 = var0.getModels().get(var6);
      if (var8 != null) {
         var0.getModels().put(var6, new SawbenchModel(0, var8));
      }
   }

   static {
      // Forge's way of the loader hooks in the shared model code
      ShapeModels.RENDER_TYPE = (state, model) -> {
         java.util.Iterator<net.minecraft.client.renderer.RenderType> it = model
            .getRenderTypes(state, net.minecraft.util.RandomSource.create(42L), net.minecraftforge.client.model.data.ModelData.EMPTY).iterator();
         return it.hasNext() ? it.next() : net.minecraft.client.renderer.RenderType.solid();
      };
      ShapeModels.QUAD = (vertices, tint, side, sprite, shade, ao) -> new net.minecraft.client.renderer.block.model.BakedQuad(vertices, tint, side, sprite, shade, ao);
      ShapeModels.PIXEL = (sprite, frame, x, y) -> sprite.getPixelRGBA(frame, x, y);
   }

   /** the placement ghost, drawn after the translucent blocks (Forge bus) */
   @EventBusSubscriber(modid = "gtnh_arch", value = {Dist.CLIENT})
   public static final class Game {
      @SubscribeEvent
      public static void onCommands(net.minecraftforge.client.event.RegisterClientCommandsEvent e) {
         e.getDispatcher().register(gtnharch.client.HelpMenu.command());
      }

      @SubscribeEvent
      public static void onRender(net.minecraftforge.client.event.RenderLevelStageEvent e) {
         if (e.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            PlacementPreview.render(e.getPoseStack(), e.getCamera());
         }
      }
   }

   static void replaceItem(ModifyBakingResult var0, String var1, boolean var2) {
      ModelResourceLocation var3 = new ModelResourceLocation(new ResourceLocation("gtnh_arch", var1), "inventory");
      BakedModel var4 = var0.getModels().get(var3);
      if (var4 != null) {
         var0.getModels().put(var3, new ShapeItemModel(var4, var2));
      }
   }

   @SubscribeEvent
   public static void onReloadListeners(RegisterClientReloadListenersEvent var0) {
      var0.registerReloadListener((ResourceManagerReloadListener)var0x -> {
         ShapeModels.clearCaches();
         ShapeItemModel.CACHE.clear();
      });
   }

   @SubscribeEvent
   public static void onPacks(net.minecraftforge.event.AddPackFindersEvent e) {
      if (e.getPackType() != net.minecraft.server.packs.PackType.CLIENT_RESOURCES) {
         return;
      }
      EmissionMaps pack = EmissionMaps.resources();
      e.addRepositorySource(add -> add.accept(net.minecraft.server.packs.repository.Pack.create(
         EmissionMaps.PACK_ID,
         net.minecraft.network.chat.Component.literal("Generated emission maps"),
         true,
         id -> pack,
         new net.minecraft.server.packs.repository.Pack.Info(
            net.minecraft.network.chat.Component.literal("LabPBR emission maps for light blocks (RE:Architecture Craft)"), 15, 15,
            net.minecraft.world.flag.FeatureFlagSet.of(), true),
         net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
         net.minecraft.server.packs.repository.Pack.Position.BOTTOM,
         false,
         net.minecraft.server.packs.repository.PackSource.BUILT_IN
      )));
   }

   @SubscribeEvent
   public static void onBaked(net.minecraftforge.client.event.ModelEvent.BakingCompleted e) {
      EmissionMaps.onModelsBaked();
   }

   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent var0) {
      var0.enqueueWork(() -> MenuScreens.register(GtnhArch.SAWBENCH_MENU.get(), SawbenchScreen::new));
      if (ModList.get().isLoaded("embeddium")) {
         try {
            EmbeddiumHook.init();
         } catch (Throwable var2) {
            LoggerFactory.getLogger("gtnh_arch").warn("Embeddium hook unavailable", var2);
         }
      }
   }

   @SubscribeEvent
   public static void onColors(Block var0) {
      var0.register(ShapeModels::blockColor, GtnhArch.SHAPE.get());
   }

   @SubscribeEvent
   public static void onItemColors(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item e) {
      e.register(ShapeModels::itemColor, GtnhArch.SHAPE_ITEM.get(), GtnhArch.CLADDING.get());
   }
}
