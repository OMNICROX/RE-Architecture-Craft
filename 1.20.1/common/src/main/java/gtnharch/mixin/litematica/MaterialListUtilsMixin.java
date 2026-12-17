package gtnharch.mixin.litematica;

import fi.dy.masa.litematica.materials.MaterialListUtils;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.container.LitematicaBlockStateContainer;
import gtnharch.ShapeBE;
import gtnharch.client.Schematics;
import java.util.Collection;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** the material list of a schematic file */
@Mixin(value = MaterialListUtils.class, remap = false)
public abstract class MaterialListUtilsMixin {
   @Redirect(method = "createMaterialListFor*", at = @At(value = "INVOKE",
      target = "Lfi/dy/masa/litematica/schematic/container/LitematicaBlockStateContainer;get"))
   private static BlockState gtnharch$count(LitematicaBlockStateContainer blocks, int x, int y, int z, LitematicaSchematic schematic, Collection<String> regions) {
      BlockState state = blocks.get(x, y, z);
      if (Schematics.isShape(state)) {
         for (String region : regions) {
            if (schematic.getSubRegionContainer(region) == blocks) {
               Map<BlockPos, CompoundTag> tags = schematic.getBlockEntityMapForRegion(region);
               CompoundTag tag = tags == null ? null : tags.get(new BlockPos(x, y, z));
               return tag == null ? state : Schematics.count(ShapeBE.readData(tag, state), state);
            }
         }
      }
      return state;
   }
}
