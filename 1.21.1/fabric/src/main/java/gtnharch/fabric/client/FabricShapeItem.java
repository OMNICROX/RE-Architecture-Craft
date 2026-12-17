package gtnharch.fabric.client;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** a shape as an item: every corner keeps the direction it looks in */
public class FabricShapeItem extends ForwardingBakedModel {
   public FabricShapeItem(BakedModel model) {
      this.wrapped = model;
   }

   @Override
   public boolean isVanillaAdapter() {
      return false;
   }

   @Override
   public void emitItemQuads(ItemStack stack, Supplier<RandomSource> rand, RenderContext ctx) {
      QuadEmitter emitter = ctx.getEmitter();
      net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial standard = net.fabricmc.fabric.api.renderer.v1.RendererAccess.INSTANCE.getRenderer().materialFinder().find();
      for (BakedQuad quad : this.wrapped.getQuads(null, null, rand.get())) {
         emitter.fromVanilla(quad, standard, null);
         for (int i = 0; i < 4; i++) {
            int n = quad.getVertices()[i * 8 + 7];
            emitter.normal(i, (byte) n / 127.0F, (byte) (n >> 8) / 127.0F, (byte) (n >> 16) / 127.0F);
         }
         emitter.emit();
      }
   }
}
