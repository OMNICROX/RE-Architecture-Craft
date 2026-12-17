package gtnharch.devtest;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod("gtnh_arch_devtest")
public class ForgeDevTest {
   public ForgeDevTest() {
      if (!FMLEnvironment.dist.isClient()) {
         return;
      }
      if (DevTest.enabled()) {
         // network errors (e.g. a kick on join) are only logged with their stack trace at DEBUG
         org.apache.logging.log4j.core.config.Configurator.setLevel("net.minecraft.network.Connection", org.apache.logging.log4j.Level.DEBUG);
      }
      if (DevTest.enabled()) {
         if (net.minecraftforge.fml.ModList.get().isLoaded("create")) {
            MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStartedEvent e) -> CreateTest.run(e.getServer().overworld()));
         }
         if ("claims".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
            ClaimTest.KEEPERS.add("Forge");
            ClaimTest.fakePlayer = net.minecraftforge.common.util.FakePlayerFactory::getMinecraft;
            MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent e) -> {
               if (ClaimTest.denies("Forge", e.getPos())) {
                  e.setCanceled(true);
               }
            });
         }
         MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) {
               if ("bg2".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
                  Bg2Test.tick();
               } else {
                  DevTest.tick();
               }
            }
         });
      }
   }
}
