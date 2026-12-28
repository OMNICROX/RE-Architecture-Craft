package gtnharch.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.DeviceInfo;
import gtnharch.GtnhArch;
import gtnharch.Panels;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import gtnharch.ShapeItems;
import gtnharch.geom.Geometry;
import gtnharch.platform.Platform;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What the {@link HelpMenu} finds out: whether the shapes nearby are all right, and the text for a bug report. The text
 * says nothing about who plays or where: no names, no server, no world, no seed, no folders, no coordinates. Whatever
 * cannot be found out is left as a question mark; nothing in here may ever stop the game.
 */
public final class ShapeReport {
   static final Logger LOG = LoggerFactory.getLogger("gtnh_arch");
   /** how many chunks to each side the check looks at */
   private static final int CHUNKS = 8;
   /** the check stops here, so that a huge build does not freeze the game */
   private static final long MAX_NANOS = 1_500_000_000L;
   private static final double LOOK = 20.0;
   /** mods that draw, copy or show shapes in their own way */
   private static final String[] MODS = {
      "sodium", "embeddium", "rubidium", "iris", "oculus", "indium", "distanthorizons", "voxy", "create", "buildinggadgets2",
      "litematica", "forgematica", "jade", "jei", "athena", "ctm", "continuity", "fusion"
   };

   private ShapeReport() {
   }

   /**
    * @param shapes shape blocks found
    * @param noData shapes the server has not sent the looks of
    * @param broken shapes that cannot be drawn
    * @param error what went wrong with the first of them, or null
    * @param all false when there were too many to look at
    */
   public record Check(int shapes, int noData, int broken, String error, boolean all) {
      int bad() {
         return this.noData + this.broken;
      }

      /** the line on the screen */
      Component line() {
         MutableComponent line = this.counted();
         return this.all || this.shapes < 0 ? line : line.append(" ").append(tr("check.part"));
      }

      private MutableComponent counted() {
         if (this.shapes < 0) {
            return tr("failed").withStyle(ChatFormatting.RED);
         }
         if (this.bad() > 0) {
            return (this.bad() == 1 ? tr("check.bad_one") : tr("check.bad", this.bad())).withStyle(ChatFormatting.GOLD);
         }
         return this.shapes == 0 ? tr("check.none") : (this.shapes == 1 ? tr("check.one") : tr("check.fine", this.shapes)).withStyle(ChatFormatting.GREEN);
      }

      private static MutableComponent tr(String key, Object... args) {
         return Component.translatable("gui.gtnh_arch.help." + key, args);
      }
   }

   /** looks at every loaded shape around the player */
   public static Check check() {
      try {
         return checkNearby();
      } catch (Throwable t) {
         LOG.error("The check of the shapes nearby failed", t);
         return new Check(-1, 0, 0, describe(t), false);
      }
   }

   private static Check checkNearby() {
      int shapes = 0, noData = 0, broken = 0;
      String error = null;
      Minecraft mc = Minecraft.getInstance();
      long start = System.nanoTime();
      for (LevelChunk chunk : chunks(CHUNKS)) {
         Map<BlockPos, BlockEntity> bes = chunk.getBlockEntities();
         LevelChunkSection[] sections = chunk.getSections();
         for (int i = 0; i < sections.length; i++) {
            if (sections[i].hasOnlyAir() || !sections[i].maybeHas(s -> s.is(GtnhArch.SHAPE.get()))) {
               continue;
            }
            BlockPos corner = new BlockPos(chunk.getPos().getMinBlockX(), chunk.getSectionYFromSectionIndex(i) << 4, chunk.getPos().getMinBlockZ());
            for (int n = 0; n < 4096; n++) {
               int x = n & 15, z = n >> 4 & 15, y = n >> 8;
               if (!sections[i].getBlockState(x, y, z).is(GtnhArch.SHAPE.get())) {
                  continue;
               }
               if (System.nanoTime() - start > MAX_NANOS) {
                  return new Check(shapes, noData, broken, error, false);
               }
               shapes++;
               BlockPos pos = corner.offset(x, y, z);
               if (!(bes.get(pos) instanceof ShapeBE be) || !be.hasData()) {
                  noData++;
                  continue;
               }
               String wrong = wrong(mc, pos, be);
               if (wrong != null) {
                  broken++;
                  error = error == null ? wrong : error;
               }
            }
         }
      }
      return new Check(shapes, noData, broken, error, true);
   }

   /** why a shape cannot be drawn, or null when it can */
   private static String wrong(Minecraft mc, BlockPos pos, ShapeBE be) {
      String name = "?";
      try {
         ShapeData d = be.data();
         name = name(d);
         Geometry.Key geom = ShapeModels.geomKey(mc.level, pos, d);
         // the old window shapes are on no sawbench page and have no faces: nothing is wrong with those
         if (Geometry.mesh(geom).faces.isEmpty() && (geom.shape() < 30 || geom.shape() > 32)) {
            Throwable why = Geometry.failure(geom);
            return name + ": " + (why == null ? "has no faces" : describe(why));
         }
         ShapeModels.RenderKey key = ShapeModels.key(mc.level, pos, d);
         if (key == null) {
            Throwable why = ShapeModels.lastFailure;
            return name + ": " + (why == null ? "cannot be drawn" : describe(why));
         }
         ShapeModels.quads(key);
         return null;
      } catch (Throwable t) {
         return name + ": " + describe(t);
      }
   }

   /** every shape the client has loaded */
   static List<ShapeBE> loaded() {
      List<ShapeBE> out = new ArrayList<>();
      for (LevelChunk chunk : chunks(Minecraft.getInstance().options.getEffectiveRenderDistance() + 2)) {
         for (BlockEntity be : chunk.getBlockEntities().values()) {
            if (be instanceof ShapeBE shape) {
               out.add(shape);
            }
         }
      }
      return out;
   }

   private static List<LevelChunk> chunks(int around) {
      List<LevelChunk> out = new ArrayList<>();
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || mc.player == null) {
         return out;
      }
      int cx = mc.player.getBlockX() >> 4, cz = mc.player.getBlockZ() >> 4;
      for (int x = cx - around; x <= cx + around; x++) {
         for (int z = cz - around; z <= cz + around; z++) {
            LevelChunk chunk = mc.level.getChunkSource().getChunk(x, z, false);
            if (chunk != null && !chunk.isEmpty()) {
               out.add(chunk);
            }
         }
      }
      return out;
   }

   /** the whole bug report */
   public static String text(String lookedAt, Check check) {
      Minecraft mc = Minecraft.getInstance();
      StringBuilder s = new StringBuilder("RE:Architecture Craft bug report\n");
      line(s, "Mod version", () -> Platform.get().modVersion(GtnhArch.MODID));
      line(s, "Minecraft", () -> SharedConstants.getCurrentVersion().name());
      line(s, "Loader", () -> Platform.get().loader());
      line(s, "Java", () -> System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
      line(s, "System", () -> System.getProperty("os.name") + " " + System.getProperty("os.version") + " " + System.getProperty("os.arch"));
      line(s, "Graphics card", ShapeReport::graphicsCard);
      line(s, "Graphics mode", () -> mc.options.graphicsPreset().get().name().toLowerCase(java.util.Locale.ROOT));
      line(s, "Smooth lighting", () -> mc.options.ambientOcclusion().get() ? "on" : "off");
      line(s, "Shader pack", ShapeReport::shaderPack);
      line(s, "Shader options", () -> "coloured light " + (gtnharch.ArchConfig.SHADER_LIGHT.get() ? "on" : "off") + ", unlisted lamps " + gtnharch.ArchConfig.MATCH_LIGHTS.get());
      line(s, "Mods", () -> Platform.get().modCount() + " installed; " + knownMods());
      s.append("\nLooking at: ").append(lookedAt).append('\n');
      s.append("\nShapes nearby: ").append(check.shapes() < 0 ? "?" : check.shapes()).append(check.all() ? "" : " (not all checked)");
      s.append("\nWithout data: ").append(check.noData());
      s.append("\nCannot be drawn: ").append(check.broken());
      if (check.error() != null) {
         s.append("\nFirst problem: ").append(check.error());
      }
      return s.append('\n').toString();
   }

   private static void line(StringBuilder s, String what, Callable<String> value) {
      String v;
      try {
         v = value.call();
      } catch (Throwable t) {
         v = "? (" + t.getClass().getSimpleName() + ")";
      }
      s.append(what).append(": ").append(v).append('\n');
   }

   private static String graphicsCard() {
      DeviceInfo gpu = RenderSystem.getDevice().getDeviceInfo();
      return gpu.name() + " (" + gpu.vendorName() + "), " + gpu.backendName() + " " + gpu.driverInfo();
   }

   private static String shaderPack() throws ReflectiveOperationException {
      Class<?> api;
      try {
         api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
      } catch (ClassNotFoundException e) {
         return "none";
      }
      if (!(Boolean) api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null))) {
         return "off";
      }
      String name = "on";
      for (String iris : new String[]{"net.irisshaders.iris.Iris", "net.coderbot.iris.Iris"}) {
         try {
            name = "on, " + Class.forName(iris).getMethod("getCurrentPackName").invoke(null);
            break;
         } catch (ReflectiveOperationException | LinkageError e) {
            // the other name, or no name
         }
      }
      return name + (ShaderShading.active() ? "" : ", keeps the game's shading");
   }

   private static String knownMods() {
      StringBuilder s = new StringBuilder();
      for (String id : MODS) {
         String version = Platform.get().modVersion(id);
         if (version != null) {
            s.append(s.length() == 0 ? "" : ", ").append(id).append(' ').append(version);
         }
      }
      return s.length() == 0 ? "none of those known to matter" : s.toString();
   }

   /** the shape the player looks at, in words; from a little further away than a hand reaches */
   static String lookedAt() {
      try {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player == null || mc.level == null || !(mc.player.pick(LOOK, 1.0F, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return "no shape";
         }
         BlockPos pos = hit.getBlockPos();
         BlockState state = mc.level.getBlockState(pos);
         if (!state.is(GtnhArch.SHAPE.get())) {
            return "no shape";
         }
         if (!(mc.level.getBlockEntity(pos) instanceof ShapeBE be)) {
            return "a shape without a block entity";
         }
         ShapeData d = be.data();
         StringBuilder s = new StringBuilder(name(d)).append(be.hasData() ? "" : " (no data from the server)");
         s.append("\n  side ").append(d.side()).append(", turn ").append(d.turn()).append(", offset ").append(d.offX());
         s.append(", cut off ").append(d.disc()).append(", block turn ").append(ShapeBlock.turnOf(state));
         s.append("\n  material: ").append(block(d.base()));
         s.append("\n  second material: ").append(block(d.sec()));
         s.append("\n  panels: ").append(panels(d.panels()));
         s.append("\n  glow: ").append(state.getValue(ShapeBlock.GLOW) ? "on" : "off");
         if (!d.extra().isEmpty()) {
            s.append("\n  pieces: ").append(d.extra(), 0, Math.min(d.extra().length(), 300));
         }
         // where in its 16 x 16 x 16 piece of the world, not where in the world
         s.append("\n  place in its section: ").append(pos.getX() & 15).append(' ').append(pos.getY() & 15).append(' ').append(pos.getZ() & 15);
         return s.toString();
      } catch (Throwable t) {
         return "? (" + describe(t) + ")";
      }
   }

   private static String name(ShapeData d) {
      return ShapeItems.title(d.shape()) + " (" + d.shape() + ")";
   }

   private static String block(BlockState state) {
      if (state == null) {
         return "none";
      }
      String all = state.toString();
      int props = all.indexOf('[');
      return BuiltInRegistries.BLOCK.getKey(state.getBlock()) + (props < 0 ? "" : all.substring(props));
   }

   private static String panels(Panels panels) {
      StringBuilder s = new StringBuilder();
      for (int i = 0; i < 6; i++) {
         if (panels.get(i) != null) {
            s.append(s.length() == 0 ? "" : ", ").append(Direction.from3DDataValue(i).getName()).append(' ').append(block(panels.get(i)));
         }
      }
      return s.length() == 0 ? "none" : s.toString();
   }

   /** an error in one line with the place in the mod it comes from, without the player's name or folders */
   private static String describe(Throwable t) {
      StringBuilder s = new StringBuilder(t.getClass().getSimpleName());
      if (t.getMessage() != null) {
         String message = t.getMessage().replace('\n', ' ');
         for (String own : new String[]{System.getProperty("user.home"), System.getProperty("user.dir"), Minecraft.getInstance().getUser().getName()}) {
            message = own == null || own.length() < 2 ? message : message.replace(own, "...");
         }
         s.append(": ").append(message, 0, Math.min(message.length(), 200));
      }
      for (StackTraceElement e : t.getStackTrace()) {
         if (e.getClassName().startsWith("gtnharch.")) {
            return s.append(" at ").append(e.getClassName()).append('.').append(e.getMethodName()).append(':').append(e.getLineNumber()).toString();
         }
      }
      return s.toString();
   }
}
