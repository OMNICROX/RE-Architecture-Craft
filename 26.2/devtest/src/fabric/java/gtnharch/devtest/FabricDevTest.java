package gtnharch.devtest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class FabricDevTest implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      if (DevTest.enabled()) {
         DevTest.PAGE_HOOK = screen -> ((net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen) screen)
            .switchToPage(((net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen) screen).getPage(gtnharch.GtnhArch.TAB.get()));
         if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("create")) {
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> CreateTest.run(server.overworld()));
         }
         if ("claims".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
            ClaimTest.fakePlayer = net.fabricmc.fabric.api.entity.FakePlayer::get;
            ClaimTest.listenOnFabric();
         }
         ClientTickEvents.END_CLIENT_TICK.register(mc -> DevTest.tick());
      }
   }
}
