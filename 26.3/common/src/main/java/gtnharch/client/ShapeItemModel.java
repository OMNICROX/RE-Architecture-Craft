package gtnharch.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import gtnharch.GtnhArch;
import gtnharch.ShapeItems;
import gtnharch.geom.Geometry;
import gtnharch.geom.Mesh;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * Item model type {@code gtnh_arch:shape}: draws a shape item (or a face panel, or the sawbench) from its data. The
 * referenced model only gives the display transforms, GUI light and particle.
 */
public class ShapeItemModel implements ItemModel {
   public static final Identifier TYPE = Identifier.fromNamespaceAndPath(GtnhArch.MODID, "shape");
   static final Map<Key, Entry> CACHE = new ConcurrentHashMap<>();
   static final Map<Integer, Entry> SAWBENCH = new ConcurrentHashMap<>();

   final String kind;
   final ModelRenderProperties properties;
   final Matrix4fc transformation;

   ShapeItemModel(String kind, ModelRenderProperties properties, Matrix4fc transformation) {
      this.kind = kind;
      this.properties = properties;
      this.transformation = transformation;
   }

   public static void clearCaches() {
      CACHE.clear();
      SAWBENCH.clear();
   }

   @Override
   public void update(
      ItemStackRenderState output,
      ItemStack item,
      ItemModelResolver resolver,
      ItemDisplayContext displayContext,
      @Nullable ClientLevel level,
      @Nullable ItemOwner owner,
      int seed
   ) {
      Entry e;
      Object identity;
      if ("sawbench".equals(this.kind)) {
         e = SAWBENCH.computeIfAbsent(0, t -> Entry.of(new SawbenchModel(t).quads()));
         identity = "sawbench";
      } else {
         Key key = "cladding".equals(this.kind)
            ? new Key(60, ShapeItems.claddingMaterial(item), null, "", gtnharch.Panels.NONE, false)
            : new Key(ShapeItems.shapeOf(item), ShapeItems.baseOf(item), ShapeItems.secondaryOf(item), ShapeItems.extraOf(item), ShapeItems.panelsOf(item),
               ShapeModels.dark(ShapeItems.baseOf(item), ShapeItems.secondaryOf(item), ShapeItems.panelsOf(item), ShapeItems.glowOf(item)));
         if (CACHE.size() > 4000) {
            CACHE.clear();
         }
         e = CACHE.computeIfAbsent(key, ShapeItemModel::build);
         identity = key;
      }

      output.appendModelIdentityElement(this);
      output.appendModelIdentityElement(identity);
      ItemStackRenderState.LayerRenderState layer = output.newLayer();
      layer.setExtents(e.extents);
      layer.setLocalTransform(this.transformation);
      this.properties.applyToLayer(layer, displayContext);
      layer.setQuads(e.quads);
      if (!"sawbench".equals(this.kind)) {
         // leaves and the like: tint index n is material slot n
         for (int slot = 0; slot < 8; slot++) {
            layer.tintLayers().add(ShapeModels.itemColor(item, slot));
         }
      }
      if (e.animated) {
         output.setAnimated();
      }
   }

   static Entry build(Key k) {
      Geometry.Key gk = new Geometry.Key(k.shape(), 0, 3, 0, 0, k.extra());
      Mesh mesh = Geometry.mesh(gk);
      BlockState[] mats = ShapeModels.materials(k.base(), k.sec(), k.panels());
      ShapeModels.MatInfo[] info = new ShapeModels.MatInfo[8];
      for (int i = 0; i < 8; i++) {
         info[i] = mats[i] == null ? null : ShapeModels.mat(mats[i]);
         if (k.dark() && info[i] != null) {
            info[i] = info[i].unlit();
         }
      }
      List<BakedQuad> quads = new ArrayList<>();
      for (Mesh.Face face : mesh.faces) {
         int fm = ShapeModels.matOf(face, gk, mats, k.panels());
         int n = face.count();
         if (n != 3 && n != 4) {
            for (int i = 1; i + 1 < n; i++) {
               quads.add(ShapeModels.quad(face, new int[]{0, i, i + 1, i + 1}, info[fm], fm));
            }
         } else {
            quads.add(ShapeModels.quad(face, new int[]{0, 1, 2, n == 4 ? 3 : 2}, info[fm], fm));
         }
      }
      return Entry.of(quads);
   }

   public static record Key(int shape, BlockState base, BlockState sec, String extra, gtnharch.Panels panels, boolean dark) {
   }

   record Entry(ItemQuads quads, Supplier<Vector3fc[]> extents, boolean animated) {
      static Entry of(List<BakedQuad> quads) {
         boolean animated = false;
         for (BakedQuad q : quads) {
            animated |= q.materialInfo().sprite().contents().isAnimated();
         }
         Vector3fc[] ext = CuboidItemModelWrapper.computeExtents(quads);
         return new Entry(ItemQuads.split(quads), () -> ext, animated);
      }
   }

   /** {"type": "gtnh_arch:shape", "model": "gtnh_arch:item/shape", "kind": "shape" | "cladding" | "sawbench"} */
   public record Unbaked(Identifier model, String kind) implements ItemModel.Unbaked {
      public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(
         i -> i.group(
               Identifier.CODEC.fieldOf("model").forGetter(Unbaked::model),
               Codec.STRING.optionalFieldOf("kind", "shape").forGetter(Unbaked::kind)
            )
            .apply(i, Unbaked::new)
      );

      @Override
      public void resolveDependencies(ResolvableModel.Resolver resolver) {
         resolver.markDependency(this.model);
      }

      @Override
      public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
         ModelBaker baker = context.blockModelBaker();
         ResolvedModel resolved = baker.getModel(this.model);
         TextureSlots slots = resolved.getTopTextureSlots();
         return new ShapeItemModel(this.kind, ModelRenderProperties.fromResolvedModel(baker, resolved, slots), transformation);
      }

      @Override
      public MapCodec<Unbaked> type() {
         return MAP_CODEC;
      }
   }
}
