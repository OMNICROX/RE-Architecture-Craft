package gtnharch.forge.mixin;

import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/**
 * The mixins into another mod: only used when it is installed, and only all together. A version of it that works
 * differently one day gets none of them (a missing target would stop the game, and half of them would lose items). Each
 * mod has its own mixin config and its own subclass of this as plugin.
 */
public abstract class OptionalMixins implements IMixinConfigPlugin {
   private final String modId, prefix;
   private final String[][] needed;
   private Boolean fits;

   /**
    * @param modId  the mod these mixins are for
    * @param prefix what the class names in needed start with
    * @param needed class, method, and a call in it that a mixin hooks into or "". A method is a name, with "(arguments)" where
    *               they matter; a call is "Lowner;name(arguments)result" just as the mixin has it, so that a changed one means "not
    *               supported" (a hook that finds nothing stops the game). "one|other" when either will do
    */
   protected OptionalMixins(String modId, String prefix, String[][] needed) {
      this.modId = modId;
      this.prefix = prefix;
      this.needed = needed;
   }

   private synchronized boolean fits() {
      if (fits == null) {
         fits = false;
         if (LoadingModList.get().getModFileById(this.modId) != null) {
            String missing = missing();
            fits = missing == null;
            if (!fits) {
               LoggerFactory.getLogger("gtnh_arch").warn("This version of {} is not supported ({}), it will not know the shapes", this.modId, missing);
            }
         }
      }
      return fits;
   }

   private String missing() {
      for (String[] need : this.needed) {
         boolean found = false;
         try {
            for (MethodNode m : MixinService.getService().getBytecodeProvider().getClassNode(this.prefix + need[0]).methods) {
               if (is(need[1], "", m.name, m.desc)) {
                  found |= need[2].isEmpty();
                  for (AbstractInsnNode i : m.instructions) {
                     found |= i instanceof MethodInsnNode call && is(need[2], call.owner, call.name, call.desc);
                  }
               }
            }
         } catch (ClassNotFoundException | java.io.IOException | RuntimeException e) {
            return need[0] + ": " + e;
         }
         if (!found) {
            return need[0] + "." + need[1] + (need[2].isEmpty() ? "" : " > " + need[2]);
         }
      }
      return null;
   }

   private static boolean is(String need, String owner, String name, String desc) {
      for (String one : need.split("\\|")) {
         if (one.startsWith("L") ? ("L" + owner + ";" + name + desc).startsWith(one) : one.contains("(") ? (name + desc).startsWith(one) : one.equals(name)) {
            return true;
         }
      }
      return false;
   }

   @Override
   public void onLoad(String mixinPackage) {
   }

   @Override
   public String getRefMapperConfig() {
      return null;
   }

   @Override
   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      return fits();
   }

   @Override
   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   @Override
   public List<String> getMixins() {
      return null;
   }

   @Override
   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }

   @Override
   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
