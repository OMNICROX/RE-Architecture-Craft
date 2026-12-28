package gtnharch;

import java.util.List;
import java.util.function.Supplier;

/**
 * The client options (config/gtnh_arch-client.toml). Each loader reads the file its own way and sets the
 * {@link Source}; until then the defaults apply. The comments for each option live with the loaders' readers.
 */
public final class ArchConfig {
   public static final boolean DEFAULT_EMISSION_MAPS = true;
   public static final boolean DEFAULT_SHADER_LIGHT = true;
   public static final String DEFAULT_MATCH_LIGHTS = "same_mod";
   public static final List<String> MATCH_LIGHTS_VALUES = List.of("off", "same_mod", "any");
   public static final int DEFAULT_EMISSION_STRENGTH = 200;
   public static final List<String> DEFAULT_EMISSION_SKIP = List.of("minecraft");

   private static volatile Source source = new Source() {
   };

   public static final Supplier<Boolean> EMISSION_MAPS = () -> source.emissionMaps();
   public static final Supplier<Boolean> SHADER_LIGHT = () -> source.shaderLight();
   public static final Supplier<String> MATCH_LIGHTS = () -> source.matchLights();
   public static final Supplier<Integer> EMISSION_STRENGTH = () -> source.emissionStrength();
   public static final Supplier<List<? extends String>> EMISSION_SKIP = () -> source.emissionSkip();

   private ArchConfig() {
   }

   public static void setSource(Source s) {
      source = s;
   }

   /** the file may have changed: read it again where the loader does not do that itself */
   public static void refresh() {
      source.refresh();
   }

   public interface Source {
      default void refresh() {
      }

      default boolean emissionMaps() {
         return DEFAULT_EMISSION_MAPS;
      }

      default boolean shaderLight() {
         return DEFAULT_SHADER_LIGHT;
      }

      default String matchLights() {
         return DEFAULT_MATCH_LIGHTS;
      }

      default int emissionStrength() {
         return DEFAULT_EMISSION_STRENGTH;
      }

      default List<? extends String> emissionSkip() {
         return DEFAULT_EMISSION_SKIP;
      }
   }
}
