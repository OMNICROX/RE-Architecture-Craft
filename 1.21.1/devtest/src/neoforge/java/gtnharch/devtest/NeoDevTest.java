package gtnharch.devtest;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod("gtnh_arch_devtest")
public class NeoDevTest {
   public NeoDevTest(IEventBus bus) {
      if (FMLEnvironment.dist.isClient() && DevTest.enabled()) {
         if (net.neoforged.fml.ModList.get().isLoaded("create")) {
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent e) -> CreateTest.run(e.getServer().overworld()));
         }
         if ("claims".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
            ClaimTest.KEEPERS.add("NeoForge");
            ClaimTest.fakePlayer = net.neoforged.neoforge.common.util.FakePlayerFactory::getMinecraft;
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent e) -> {
               if (ClaimTest.denies("NeoForge", e.getPos())) {
                  e.setCanceled(true);
               }
            });
         }
         boolean gadgets = "bg2".equals(System.getenv("GTNH_ARCH_DEVTEST"));
         NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (gadgets) {
               Bg2Test.tick();
            } else {
               DevTest.tick();
            }
         });
      }
   }
}
