package gtnharch.client;

import gtnharch.ShapeItems;
import gtnharch.geom.Geometry;
import gtnharch.geom.Mesh;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class ShapeItemModel implements BakedModel {
   /** what a loader makes of a finished item model; Fabric wraps it, vanilla would light each face by one of six directions */
   public static volatile java.util.function.UnaryOperator<BakedModel> FINISH = m -> m;
   public static final Map<ShapeItemModel.Key, BakedModel> CACHE = new ConcurrentHashMap<>();
   final BakedModel fallback;
   final boolean cladding;
   final ItemOverrides overrides = new ItemOverrides() {
      @Override
      public BakedModel resolve(BakedModel var1, ItemStack var2, ClientLevel var3, LivingEntity var4, int var5) {
         // Carry On draws the block a player carries as a bare item of it
         if (!ShapeItemModel.this.cladding && var4 instanceof net.minecraft.world.entity.player.Player player && ShapeItems.dataOf(var2) == null) {
            var2 = gtnharch.compat.CarryOnCompat.carried(player, var2);
         }
         ShapeItemModel.Key var6 = ShapeItemModel.this.cladding
            ? new ShapeItemModel.Key(60, ShapeItems.claddingMaterial(var2), null, "", gtnharch.Panels.NONE, false)
            : new ShapeItemModel.Key(ShapeItems.shapeOf(var2), ShapeItems.baseOf(var2), ShapeItems.secondaryOf(var2), ShapeItems.extraOf(var2), ShapeItems.panelsOf(var2),
               ShapeModels.dark(ShapeItems.baseOf(var2), ShapeItems.secondaryOf(var2), ShapeItems.panelsOf(var2), ShapeItems.glowOf(var2)));
         if (ShapeItemModel.CACHE.size() > 4000) {
            ShapeItemModel.CACHE.clear();
         }

         return ShapeItemModel.CACHE.computeIfAbsent(var6, var1x -> ShapeItemModel.build(var1x, ShapeItemModel.this.fallback));
      }
   };

   public ShapeItemModel(BakedModel var1, boolean var2) {
      this.fallback = var1;
      this.cladding = var2;
   }

   static BakedModel build(ShapeItemModel.Key var0, BakedModel var1) {
      Geometry.Key gk = new Geometry.Key(var0.shape(), 0, 3, 0, 0, var0.extra());
      Mesh var2 = Geometry.mesh(gk);
      BlockState[] var3 = ShapeModels.materials(var0.base(), var0.sec(), var0.panels());
      ShapeModels.MatInfo[] var4 = new ShapeModels.MatInfo[8];
      for (int mi = 0; mi < 8; mi++) {
         var4[mi] = var3[mi] == null ? null : ShapeModels.mat(var3[mi]);
         if (var0.dark() && var4[mi] != null) {
            var4[mi] = var4[mi].unlit();
         }
      }
      ArrayList var5 = new ArrayList();

      for (Mesh.Face var7 : var2.faces) {
         int fm = ShapeModels.matOf(var7, gk, var3, var0.panels());
         int var8 = var7.count();
         if (var8 != 3 && var8 != 4) {
            for (int var9 = 1; var9 + 1 < var8; var9++) {
               var5.add(ShapeModels.quad(var7, new int[]{0, var9, var9 + 1, var9 + 1}, var4[fm], fm, false, true));
            }
         } else {
            var5.add(ShapeModels.quad(var7, new int[]{0, 1, 2, var8 == 4 ? 3 : 2}, var4[fm], fm, false, true));
         }
      }

      TextureAtlasSprite var10 = var4[0].sprite();
      return FINISH.apply(new ShapeItemModel.Static(var5, var10, var1));
   }

   @Override
   public List<BakedQuad> getQuads(BlockState var1, Direction var2, RandomSource var3) {
      return this.fallback.getQuads(var1, var2, var3);
   }

   @Override
   public boolean useAmbientOcclusion() {
      return true;
   }

   @Override
   public boolean isGui3d() {
      return true;
   }

   @Override
   public boolean usesBlockLight() {
      return true;
   }

   @Override
   public boolean isCustomRenderer() {
      return false;
   }

   @Override
   public TextureAtlasSprite getParticleIcon() {
      return this.fallback.getParticleIcon();
   }

   @Override
   public ItemOverrides getOverrides() {
      return this.overrides;
   }

   @Override
   public ItemTransforms getTransforms() {
      return this.fallback.getTransforms();
   }

   static Object unused() {
      return "gtnh_arch";
   }

   public static record Key(int shape, BlockState base, BlockState sec, String extra, gtnharch.Panels panels, boolean dark) {
   }

   static class Static implements BakedModel {
      final List<BakedQuad> quads;
      final TextureAtlasSprite particle;
      final BakedModel fb;

      Static(List<BakedQuad> var1, TextureAtlasSprite var2, BakedModel var3) {
         this.quads = var1;
         this.particle = var2;
         this.fb = var3;
      }

      @Override
      public List<BakedQuad> getQuads(BlockState var1, Direction var2, RandomSource var3) {
         return var2 == null ? this.quads : List.of();
      }

      @Override
      public boolean useAmbientOcclusion() {
         return true;
      }

      @Override
      public boolean isGui3d() {
         return true;
      }

      @Override
      public boolean usesBlockLight() {
         return true;
      }

      @Override
      public boolean isCustomRenderer() {
         return false;
      }

      @Override
      public TextureAtlasSprite getParticleIcon() {
         return this.particle;
      }

      @Override
      public ItemOverrides getOverrides() {
         return ItemOverrides.EMPTY;
      }

      @Override
      public ItemTransforms getTransforms() {
         return this.fb.getTransforms();
      }

      /** Forge: drawn in the translucent sheet (Fabric registers the item as translucent instead) */
      public List<RenderType> getRenderTypes(ItemStack var1, boolean var2) {
         return List.of(Sheets.translucentCullBlockSheet());
      }
   }
}
