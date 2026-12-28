package gtnharch.mixin.worlds;

import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Minecraft 26.1 copies each chunk section's see-through faces through a 2 MB buffer and crashes the game when one
 * section has more (Minecraft 26.2 has no such limit). A section packed with glass curves and spheres gets there: about
 * 87,000 see-through faces. Rounded glass builds would crash the game every time the chunk is drawn, so the buffer is
 * 16 MB here (14 MB more memory, once).
 */
@Mixin(SectionRenderDispatcher.class)
public abstract class SectionBufferMixin {
   @ModifyConstant(method = "lambda$new$0", constant = @Constant(intValue = 2097152), require = 0)
   private static int gtnharch$biggerStaging(int size) {
      org.slf4j.LoggerFactory.getLogger("gtnh_arch").info("See-through faces of a chunk section may take 16 MB (Minecraft 26.1 allows 2 MB)");
      return 16 * 1024 * 1024;
   }

}
