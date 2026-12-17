package gtnharch.devtest;

import com.zurrtum.create.content.schematics.requirement.ItemRequirement;
import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import gtnharch.ShapeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Dev-only check, printed on start with -Pcreate (Create Fly): what Create's cannon takes for a shape. */
final class CreateTest {
   private CreateTest() {
   }

   static void run(net.minecraft.server.level.ServerLevel level) {
      contraption(level);
      BlockState state = GtnhArch.SHAPE.get().defaultBlockState();
      ShapeData diamond = new ShapeData(91, 0, 2, 0, 0, Blocks.DIAMOND_BLOCK.defaultBlockState(), null, "");
      ShapeBE be = GtnhArch.SHAPE_BE.get().create(BlockPos.ZERO, state);
      be.setData(diamond);
      ItemRequirement need = ItemRequirement.of(state, be);
      boolean right = need.getRequiredItems().size() == 1 && need.getRequiredItems().get(0).matches(ShapeItems.fromData(diamond, false));
      boolean wrong = need.getRequiredItems().stream().anyMatch(r -> r.matches(ShapeItems.shape(91, Blocks.DIRT.defaultBlockState(), 1, false)));
      net.minecraft.nbt.CompoundTag print = com.zurrtum.create.foundation.utility.BlockHelper.prepareBlockEntityData(level, state, be);
      boolean kept = print != null && diamond.equals(ShapeBE.readData(print, state));
      System.out.println("[guards] " + (right && !wrong && kept ? "ok   " : "FAIL ") + "Create: takes the right shape " + right + ", a wrong one " + wrong + ", keeps the data " + kept);
   }

   /** a roof moved by a contraption: its outline while moving, and how it stands after landing, for each axis */
   private static void contraption(net.minecraft.server.level.ServerLevel level) {
      BlockPos p = new BlockPos(24, -60, 8);
      BlockState state = GtnhArch.SHAPE.get().defaultBlockState();
      level.setBlock(p, state, 3);
      ShapeBE be = (ShapeBE) level.getBlockEntity(p);
      ShapeData roof = new ShapeData(1, 0, 1, 0, 0, Blocks.STONE.defaultBlockState(), null, "");
      be.setData(roof);
      com.zurrtum.create.content.contraptions.Contraption c = new com.zurrtum.create.content.contraptions.bearing.BearingContraption();
      c.getBlocks().put(BlockPos.ZERO, new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo(BlockPos.ZERO, state, be.saveWithFullMetadata(level.registryAccess())));
      c.bounds = new net.minecraft.world.phys.AABB(BlockPos.ZERO);
      net.minecraft.world.level.BlockGetter world;
      try {
         world = (net.minecraft.world.level.BlockGetter) Class.forName("com.zurrtum.create.content.contraptions.ContraptionWorld").getConstructors()[0].newInstance(level, c);
      } catch (ReflectiveOperationException e) {
         throw new RuntimeException(e);
      }
      boolean outline = !net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(gtnharch.ShapeBlock.shapeFor(roof),
         state.getCollisionShape(world, BlockPos.ZERO), net.minecraft.world.phys.shapes.BooleanOp.NOT_SAME);
      System.out.println("[guards] " + (outline ? "ok   " : "FAIL ") + "Create: a moving shape has its own outline");
      for (net.minecraft.core.Direction.Axis axis : net.minecraft.core.Direction.Axis.values()) {
         for (net.minecraft.world.level.block.Rotation r : net.minecraft.world.level.block.Rotation.values()) {
            com.zurrtum.create.content.contraptions.StructureTransform t = new com.zurrtum.create.content.contraptions.StructureTransform(BlockPos.ZERO, axis, r, net.minecraft.world.level.block.Mirror.NONE);
            level.setBlock(p, state, 3);
            be = (ShapeBE) level.getBlockEntity(p);
            be.setData(roof);
            level.setBlock(p, t.apply(state), 3);
            t.apply(be);
            int off = 0;
            java.util.List<net.minecraft.world.phys.AABB> a = gtnharch.ShapeBlock.shapeFor(roof).toAabbs(), b = gtnharch.ShapeBlock.shapeFor(be.data()).toAabbs();
            for (int i = 0; i < 4096; i++) {
               net.minecraft.world.phys.Vec3 v = new net.minecraft.world.phys.Vec3((i / 256 + 0.5) / 16, (i / 16 % 16 + 0.5) / 16, (i % 16 + 0.5) / 16);
               net.minecraft.world.phys.Vec3 w = t.applyWithoutOffset(v);
               off += a.stream().anyMatch(x -> x.contains(v)) == b.stream().anyMatch(x -> x.contains(w)) ? 0 : 1;
            }
            System.out.println("[guards] " + (off <= 60 ? "ok   " : "FAIL ") + "Create: turned around " + axis + " by " + r + ", " + off + " cells off");
         }
      }
      level.removeBlock(p, false);
   }
}
