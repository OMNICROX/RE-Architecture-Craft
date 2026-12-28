package gtnharch.fabric.client;

import gtnharch.GtnhArch;
import gtnharch.SawbenchBlock;
import gtnharch.client.EmissionMaps;
import gtnharch.client.HelpMenu;
import gtnharch.client.PlacementPreview;
import gtnharch.client.SawbenchModel;
import gtnharch.client.SawbenchScreen;
import gtnharch.client.ShapeItemModel;
import gtnharch.client.ShapeModels;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourceReloadListenerKeys;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class FabricGtnhArchClient implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      gtnharch.ArchConfig.setSource(new gtnharch.ConfigFile(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir(), true));
      ShapeItemModel.FINISH = FabricShapeItem::new;
      ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(HelpMenu.command()));
      ShapeModels.PIXEL = (sprite, frame, x, y) -> sprite.contents().originalImage.getPixelRGBA(x, y);

      MenuScreens.register(GtnhArch.SAWBENCH_MENU.get(), SawbenchScreen::new);
      ColorProviderRegistry.BLOCK.register(ShapeModels::blockColor, GtnhArch.SHAPE.get());
      ColorProviderRegistry.ITEM.register(ShapeModels::itemColor, GtnhArch.SHAPE_ITEM.get(), GtnhArch.CLADDING.get());

      // once more when the new models are in place: the world is still drawn while they load, with the old ones
      ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
         @Override
         public ResourceLocation getFabricId() {
            return new ResourceLocation(GtnhArch.MODID, "caches");
         }

         @Override
         public java.util.Collection<ResourceLocation> getFabricDependencies() {
            return java.util.List.of(ResourceReloadListenerKeys.MODELS);
         }

         @Override
         public void onResourceManagerReload(ResourceManager manager) {
            ShapeModels.clearCaches();
            ShapeItemModel.CACHE.clear();
         }
      });

      // the glass blocks are translucent (Forge reads this from their model files); shape items draw in the
      // translucent sheet like on Forge, so glass shapes look like glass in the hand
      for (Supplier<Block> glass : GtnhArch.GLAXX) {
         BlockRenderLayerMap.INSTANCE.putBlock(glass.get(), RenderType.translucent());
      }
      BlockRenderLayerMap.INSTANCE.putItems(RenderType.translucent(), GtnhArch.SHAPE_ITEM.get(), GtnhArch.CLADDING.get());

      WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx -> PlacementPreview.render(ctx.matrixStack(), ctx.camera()));

      ModelLoadingPlugin.register(plugin -> {
         // a new model bake: the cached quads point at the old textures
         ShapeModels.clearCaches();
         ShapeItemModel.CACHE.clear();
         EmissionMaps.onModelsBaked();

         Set<ResourceLocation> shapeStates = new HashSet<>();
         for (BlockState state : GtnhArch.SHAPE.get().getStateDefinition().getPossibleStates()) {
            shapeStates.add(BlockModelShaper.stateToModelLocation(state));
         }
         Map<ResourceLocation, Integer> sawbenchStates = new HashMap<>();
         for (BlockState state : GtnhArch.SAWBENCH.get().getStateDefinition().getPossibleStates()) {
            sawbenchStates.put(BlockModelShaper.stateToModelLocation(state), SawbenchBlock.turn(state.getValue(SawbenchBlock.FACING)));
         }
         ResourceLocation shapeItem = new ModelResourceLocation(new ResourceLocation(GtnhArch.MODID, "shape"), "inventory");
         ResourceLocation claddingItem = new ModelResourceLocation(new ResourceLocation(GtnhArch.MODID, "cladding"), "inventory");
         ResourceLocation sawbenchItem = new ModelResourceLocation(new ResourceLocation(GtnhArch.MODID, "sawbench"), "inventory");

         plugin.modifyModelAfterBake().register((model, context) -> {
            ResourceLocation id = context.id();
            if (model == null || !GtnhArch.MODID.equals(id.getNamespace())) {
               return model;
            }
            if (shapeStates.contains(id)) {
               return new FabricShapeModel(model);
            }
            Integer turn = sawbenchStates.get(id);
            if (turn != null) {
               return new SawbenchModel(turn, model);
            }
            if (id.equals(shapeItem)) {
               return new ShapeItemModel(model, false);
            }
            if (id.equals(claddingItem)) {
               return new ShapeItemModel(model, true);
            }
            if (id.equals(sawbenchItem)) {
               return new SawbenchModel(0, model);
            }
            return model;
         });
      });
   }
}
