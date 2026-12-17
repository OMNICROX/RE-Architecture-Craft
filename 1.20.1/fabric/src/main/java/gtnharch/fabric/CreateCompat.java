package gtnharch.fabric;

import com.simibubi.create.api.contraption.transformable.MovedBlockTransformerRegistries;
import com.simibubi.create.api.schematic.nbt.SafeNbtWriterRegistry;
import com.simibubi.create.api.schematic.requirement.SchematicRequirementRegistries;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeItems;
import java.lang.reflect.Field;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Create's contraptions turn shapes and have to know their outline, and its Schematicannon prints shapes with their form and material.
 * The cannon has to take the very shape for that: by itself it goes by the item alone, and a shape of dirt would pay for one of diamond.
 * So it only gets to know form and material here, once the payment is settled, and not from Create's block tag safe_nbt: without this
 * class (a Create from before 6.0) it prints plain stone roof tiles.
 */
final class CreateCompat {
   private CreateCompat() {
   }

   /** call when Create is installed and the blocks are registered */
   static void init() {
      try {
         SchematicRequirementRegistries.BLOCKS.register(GtnhArch.SHAPE.get(), (state, be) ->
            be instanceof ShapeBE shape ? new ItemRequirement(new Shape(ShapeItems.fromData(shape.data(), state.getValue(ShapeBlock.GLOW)))) : ItemRequirement.INVALID);
         SafeNbtWriterRegistry.REGISTRY.register(GtnhArch.SHAPE_BE.get(), (be, tag) -> tag.merge(be.saveWithFullMetadata()));
         // contraptions: on an upright axle the block state turns and the shape with it, on a lying one only we know how
         MovedBlockTransformerRegistries.BLOCK_TRANSFORMERS.register(GtnhArch.SHAPE.get(), (state, t) -> {
            BlockState mirrored = t.mirror == null ? state : state.mirror(t.mirror);
            return t.rotationAxis == Direction.Axis.Y && t.rotation != null ? mirrored.rotate(t.rotation) : mirrored;
         });
         MovedBlockTransformerRegistries.BLOCK_ENTITY_TRANSFORMERS.register(GtnhArch.SHAPE_BE.get(), (be, t) -> {
            if (be instanceof ShapeBE shape && t.rotationAxis != null && t.rotationAxis != Direction.Axis.Y && t.rotation != null && t.rotation != Rotation.NONE) {
               shape.setData(shape.data().turned(matrix(t)));
            }
         });
         Class<?> world = Class.forName("com.simibubi.create.content.contraptions.ContraptionWorld");
         Field contraption = world.getDeclaredField("contraption");
         contraption.setAccessible(true);
         ShapeBlock.ELSEWHERE = (level, pos) -> {
            if (!world.isInstance(level)) {
               return null;
            }
            try {
               StructureTemplate.StructureBlockInfo block = ((Contraption) contraption.get(level)).getBlocks().get(pos);
               return block == null || block.nbt() == null || !(block.state().getBlock() instanceof ShapeBlock) ? null : ShapeBE.readData(block.nbt(), block.state());
            } catch (IllegalAccessException e) {
               return null;
            }
         };
      } catch (LinkageError | RuntimeException | ReflectiveOperationException e) {
         org.slf4j.LoggerFactory.getLogger("gtnh_arch").warn("This version of Create is not fully supported: {}", e.toString());
      }
   }

   private static int[][] matrix(StructureTransform t) {
      Direction[] to = {t.rotateFacing(Direction.EAST), t.rotateFacing(Direction.UP), t.rotateFacing(Direction.SOUTH)};
      int[][] m = new int[3][3];
      for (int c = 0; c < 3; c++) {
         m[0][c] = to[c].getStepX();
         m[1][c] = to[c].getStepY();
         m[2][c] = to[c].getStepZ();
      }
      return m;
   }

   private static final class Shape extends ItemRequirement.StackRequirement {
      Shape(ItemStack stack) {
         super(stack, ItemRequirement.ItemUseType.CONSUME);
      }

      @Override
      public boolean matches(ItemStack other) {
         return ShapeItems.sameShape(this.stack, other);
      }

      /** the same question for what lies in a chest */
      @Override
      public boolean matches(ItemVariant other) {
         return this.matches(other.toStack());
      }
   }
}
