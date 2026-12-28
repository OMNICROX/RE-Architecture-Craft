package gtnharch.fabric.client;

import gtnharch.GtnhArch;
import gtnharch.SawbenchBlock;
import gtnharch.client.HelpMenu;
import gtnharch.client.PlacementPreview;
import gtnharch.client.SawbenchModel;
import gtnharch.client.SawbenchScreen;
import gtnharch.client.ShapeItemModel;
import gtnharch.client.ShapeModels;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.level.block.state.BlockState;

public class FabricGtnhArchClient implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      gtnharch.ArchConfig.setSource(new gtnharch.ConfigFile(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir(), false));
      ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(HelpMenu.command()));
      // 26.4: menu screens and item model types are client registries
      net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN,
         net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(GtnhArch.SAWBENCH_MENU.get()),
         (MenuScreens.ScreenConstructor<gtnharch.SawbenchMenu, SawbenchScreen>) SawbenchScreen::new);
      BlockColorRegistry.register(ShapeModels.tintSources(), GtnhArch.SHAPE.get());
      net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ITEM_MODEL_TYPE,
         ShapeItemModel.TYPE, ShapeItemModel.Unbaked.MAP_CODEC);

      LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> PlacementPreview.render(ctx.poseStack(), ctx.submitNodeCollector()));

      // once more when the new models are in place: the world is still drawn while they load, with the old ones
      net.minecraft.resources.Identifier caches = net.minecraft.resources.Identifier.fromNamespaceAndPath(GtnhArch.MODID, "caches");
      ResourceLoader loader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
      loader.registerReloadListener(caches, (ResourceManagerReloadListener) manager -> {
         ShapeModels.clearCaches();
         ShapeItemModel.clearCaches();
      });
      loader.addListenerOrdering(ResourceReloaderKeys.Client.MODELS, caches);

      ModelLoadingPlugin.register(plugin -> {
         // a new model bake: the cached quads point at the old textures
         ShapeModels.clearCaches();
         ShapeItemModel.clearCaches();

         plugin.modifyBlockModelAfterBake().register((model, context) -> {
            BlockState state = context.state();
            if (state.is(GtnhArch.SHAPE.get())) {
               return new FabricShapeModel(model);
            }
            if (state.is(GtnhArch.SAWBENCH.get())) {
               return new SawbenchModel(SawbenchBlock.turn(state.getValue(SawbenchBlock.FACING)));
            }
            return model;
         });
      });
   }
}
