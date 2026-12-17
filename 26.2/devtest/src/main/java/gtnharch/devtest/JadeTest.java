package gtnharch.devtest;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Dev-only check (GTNH_ARCH_DEVTEST=jade with -Pjade): what Jade shows of shapes, one screenshot per material. */
final class JadeTest {
   private static final Block[] MATERIALS = {Blocks.OAK_PLANKS, Blocks.STONE, Blocks.DIRT, Blocks.DIAMOND_BLOCK, Blocks.BEDROCK};
   private static int ticks = -1;

   private JadeTest() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         return;
      }
      ticks++;
      ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
      // after the toasts about the pickaxe, which cover the overlay
      int shown = (ticks - 240) / 40, at = (ticks - 240) % 40;
      if (ticks == 40) {
         mc.getSingleplayerServer().execute(() -> {
            sp.setGameMode(GameType.SURVIVAL);
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
            sp.connection.teleport(40.5, -60, 0.5, 0F, 26F);
         });
      } else if (ticks >= 240 && shown < MATERIALS.length) {
         if (at == 0) {
            mc.getSingleplayerServer().execute(() -> {
               BlockPos p = new BlockPos(40, -60, 3);
               sp.level().removeBlock(p, false);
               sp.level().setBlock(p, GtnhArch.SHAPE.get().defaultBlockState(), 3);
               ((ShapeBE) sp.level().getBlockEntity(p)).setData(new ShapeData(91, 0, 0, 0, 0, MATERIALS[shown].defaultBlockState(), null, ""));
            });
         } else if (at == 30) {
            Screenshot.grab(mc.gameDirectory, "jade_" + shown + ".png", mc.gameRenderer.mainRenderTarget(), 1, msg -> System.out.println("[jade] " + msg.getString()));
         }
      } else if (ticks >= 240 && at == 20) {
         System.out.println("[jade] done");
         mc.stop();
      }
   }
}
