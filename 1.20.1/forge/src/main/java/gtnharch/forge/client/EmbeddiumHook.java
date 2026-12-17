package gtnharch.forge.client;

import gtnharch.client.ShapeRender;
import gtnharch.client.ShapeModels;
import gtnharch.ShapeBlock;
import me.jellysquid.mods.sodium.client.compat.ccl.SinkingVertexBuilder;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.DefaultMaterials;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.Material;
import net.minecraft.world.level.block.state.BlockState;
import org.embeddedt.embeddium.api.BlockRendererRegistry;
import org.embeddedt.embeddium.api.BlockRendererRegistry.RenderResult;
import org.embeddedt.embeddium.api.BlockRendererRegistry.Renderer;
import org.slf4j.LoggerFactory;

public final class EmbeddiumHook {
   private static final Renderer RENDERER = (ctx, random, consumer) -> {
      try {
         ShapeModels.RenderKey key = ctx.modelData().get(ShapeBakedModel.KEY);
         // with Oculus: plain faces and glowing faces go to the shader pack as different blocks (see OculusCompat)
         // Only while the shape's glow is on (Glow Brush): with glow off the shape is an ordinary block to the shader
         // pack too, so it neither blooms nor casts shader light.
         if (key != null && ctx.state().getValue(ShapeBlock.GLOW) && consumer instanceof SinkingVertexBuilder sink
               && OculusCompat.BUFFERS.get() instanceof ChunkBuildBuffers buffers && OculusCompat.available()) {
            BlockState glow = ShapeBlock.glowMaterial(key.base(), key.sec());
            if ((glow == null || glow.getLightEmission() == 0) && key.panels() != null && key.panels().light() != null) {
               glow = key.panels().light();
            }
            boolean lit = glow != null && glow.getLightEmission() > 0;
            if (lit) {
               // One block, one entry in the pack's light map, written by every face of the block in no fixed order:
               // if the plain faces said "ordinary block" and the light faces "light", the entry flipped from frame
               // to frame (a flickering patch next to the shape, light that changed with the viewing side). So next
               // to a light the plain faces say nothing, and the light faces alone decide.
               OculusCompat.tagUnknown();
            } else {
               OculusCompat.tag(ShapeBlock.plainMaterial(key.base(), key.sec()), 0);
            }
            ShapeRender.render(ctx.world(), ctx.pos(), ctx.state(), ctx.modelData().get(ShapeBakedModel.KEY), ctx.renderLayer(), consumer, 1);
            if (lit) {
               // (flush does nothing when there are no faces; asking isEmpty() first needs Embeddium 0.3.20)
               Material material = DefaultMaterials.forRenderLayer(ctx.renderLayer());
               sink.flush(buffers.get(material), material, ctx.origin());
               sink.reset();
               boolean cast = true;
               try {
                  cast = gtnharch.ArchConfig.SHADER_LIGHT.get();
               } catch (RuntimeException ignored) {
               }
               if (cast) {
                  OculusCompat.tag(glow, glow.getLightEmission());
               } else {
                  OculusCompat.tagUnknown();
               }
               ShapeRender.render(ctx.world(), ctx.pos(), ctx.state(), ctx.modelData().get(ShapeBakedModel.KEY), ctx.renderLayer(), consumer, 2);
            } else {
               ShapeRender.render(ctx.world(), ctx.pos(), ctx.state(), ctx.modelData().get(ShapeBakedModel.KEY), ctx.renderLayer(), consumer, 2);
            }
            return RenderResult.OVERRIDE;
         }
         // glow off: the whole shape is its plain material to the shader pack, so it is shaded like the full blocks of
         // that material next to it (packs give each block id its own surface look) and nothing in it glows
         if (key != null && !ctx.state().getValue(ShapeBlock.GLOW)) {
            BlockState plain = ShapeBlock.plainMaterial(key.base(), key.sec());
            if (plain != null && plain.getLightEmission() == 0) {
               OculusCompat.tag(plain, 0);
            }
         }
         if (ShapeRender.render(ctx.world(), ctx.pos(), ctx.state(), ctx.modelData().get(ShapeBakedModel.KEY), ctx.renderLayer(), consumer)) {
            return RenderResult.OVERRIDE;
         }
      } catch (RuntimeException | LinkageError e) {
         LoggerFactory.getLogger("gtnh_arch").warn("shape render failed at {}", ctx.pos(), e);
      }
      return RenderResult.PASS;
   };

   private EmbeddiumHook() {
   }

   public static void init() {
      BlockRendererRegistry.instance().registerRenderPopulator((list, ctx) -> {
         if (ShapeRender.isShape(ctx.state())) {
            list.add(RENDERER);
         }
      });
   }
}
