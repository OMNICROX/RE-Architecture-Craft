package gtnharch.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Whether a shader pack of Iris or Oculus shades blocks by the sun itself. The game's own light and dark by direction is
 * left out then, and the shading that curved and sloped faces bring along has to be left out as well: with both, every
 * slope came out darker than the full block next to it. Packs that ask for the old lighting keep it, here too.
 */
public final class ShaderShading {
   private static final String[] SETTINGS = {
      "net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings",
      "net.irisshaders.iris.block_rendering.BlockRenderingSettings",
      "net.coderbot.iris.block_rendering.BlockRenderingSettings"
   };
   private static final Object API, INSTANCE;
   private static final Method IN_USE, NO_SHADING, SEPARATE_AO;

   static {
      Object api = null, settings = null;
      Method inUse = null, noShading = null, separateAo = null;
      try {
         Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
         api = c.getMethod("getInstance").invoke(null);
         inUse = c.getMethod("isShaderPackInUse");
      } catch (Throwable t) {
         inUse = null;
      }
      for (int i = 0; inUse != null && noShading == null && i < SETTINGS.length; i++) {
         try {
            Class<?> c = Class.forName(SETTINGS[i]);
            Field f = c.getField("INSTANCE");
            settings = f.get(null);
            noShading = c.getMethod("shouldDisableDirectionalShading");
            separateAo = c.getMethod("shouldUseSeparateAo");
         } catch (Throwable t) {
            noShading = null;
         }
      }
      API = api;
      INSTANCE = settings;
      IN_USE = inUse;
      NO_SHADING = noShading;
      SEPARATE_AO = separateAo;
   }

   private ShaderShading() {
   }

   /** asked for every shape a chunk is built with; Iris rebuilds the chunks when the setting changes */
   public static boolean active() {
      if (IN_USE == null) {
         return false;
      }
      try {
         // the setting itself where it can be read: while a pack is being reloaded the other says no for a moment, and a
         // chunk built in that moment would keep the wrong shading
         return (Boolean) (NO_SHADING != null ? NO_SHADING.invoke(INSTANCE) : IN_USE.invoke(API));
      } catch (Throwable t) {
         return false;
      }
   }

   /** whether the pack wants the soft corner shadows apart from the colour */
   public static boolean separateAo() {
      try {
         return SEPARATE_AO != null && (Boolean) SEPARATE_AO.invoke(INSTANCE);
      } catch (Throwable t) {
         return false;
      }
   }
}
