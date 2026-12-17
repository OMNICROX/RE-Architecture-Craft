package gtnharch.neoforge.client;

import gtnharch.ShapeData;
import gtnharch.client.ShapeModels;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** Forge's block model for shapes: the render key travels in the model data, the quads come from {@link ShapeModels}. */
public class ShapeBakedModel implements IDynamicBakedModel {
   /** the shape's data, put in by the block entity */
   public static final ModelProperty<ShapeData> DATA = gtnharch.neoforge.NeoShapeBE.DATA;
   public static final ModelProperty<ShapeModels.RenderKey> KEY = new ModelProperty<>();
   /** the key's quads, looked up once per block (the renderer asks for them per side and render type) */
   public static final ModelProperty<Map<RenderType, List<BakedQuad>>> QUADS = new ModelProperty<>();
   /** render type sets by the set of types a shape uses (a handful of combinations in practice) */
   private static final Map<java.util.Set<RenderType>, ChunkRenderTypeSet> TYPE_SETS = new java.util.concurrent.ConcurrentHashMap<>();
   /** the quads of a shape that is drawn without a level (Building Gadgets' growing blocks), set around that drawing only */
   public static Map<RenderType, List<BakedQuad>> standIn;
   private final BakedModel fallback;

   public ShapeBakedModel(BakedModel fallback) {
      this.fallback = fallback;
   }

   @Override
   public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
      ShapeModels.RenderKey key = ShapeModels.key(level, pos, data.get(DATA));
      return key == null ? data : data.derive().with(KEY, key).with(QUADS, ShapeModels.quads(key)).build();
   }

   @Override
   public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType type) {
      Map<RenderType, List<BakedQuad>> quads = side != null ? null : data.get(QUADS);
      if (quads == null && side == null && type == null && standIn != null && net.minecraft.client.Minecraft.getInstance().isSameThread()) {
         quads = standIn;
      }
      if (quads == null) {
         return List.of();
      }
      if (type != null) {
         List<BakedQuad> list = quads.get(type);
         return list == null ? List.of() : list;
      }
      List<BakedQuad> all = new ArrayList<>();
      quads.values().forEach(all::addAll);
      return all;
   }

   @Override
   public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
      Map<RenderType, List<BakedQuad>> quads = data.get(QUADS);
      if (quads == null) {
         return ChunkRenderTypeSet.of(RenderType.solid());
      }
      ChunkRenderTypeSet set = TYPE_SETS.get(quads.keySet());
      if (set == null) {
         java.util.Set<RenderType> types = java.util.Set.copyOf(quads.keySet());
         set = ChunkRenderTypeSet.of(types);
         TYPE_SETS.put(types, set);
      }
      return set;
   }

   @Override
   public boolean useAmbientOcclusion() {
      return true;
   }

   @Override
   public boolean isGui3d() {
      return false;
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
   public TextureAtlasSprite getParticleIcon(ModelData data) {
      ShapeModels.RenderKey key = data.get(KEY);
      if (key != null) {
         return ShapeModels.mat(key.base()).sprite();
      }
      ShapeData shape = data.get(DATA);
      return shape != null ? ShapeModels.mat(shape.base()).sprite() : this.fallback.getParticleIcon();
   }

   @Override
   public ItemOverrides getOverrides() {
      return ItemOverrides.EMPTY;
   }

   @Override
   public ItemTransforms getTransforms() {
      return this.fallback.getTransforms();
   }
}
