package gtnharch;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * config/gtnh_arch-client.toml, read without a config library: the same names, comments and defaults as the file Forge
 * 1.20.1 writes, so one file fits every version. A value that makes no sense counts as its default (and is logged); a
 * file with options missing is written again with the values it had. Read at the start and again whenever a shader pack
 * or the resources are loaded. The same file in every version.
 */
public final class ConfigFile implements ArchConfig.Source {
   private static final Logger LOG = LoggerFactory.getLogger("gtnh_arch");
   private static final Pattern STRING = Pattern.compile("\"([^\"]*)\"|'([^']*)'");

   private final Path file;
   /** whether this version makes emission maps: otherwise their options are not in the file */
   private final boolean maps;
   private volatile Values now = new Values(ArchConfig.DEFAULT_EMISSION_MAPS, ArchConfig.DEFAULT_EMISSION_STRENGTH,
      ArchConfig.DEFAULT_EMISSION_SKIP, ArchConfig.DEFAULT_SHADER_LIGHT, ArchConfig.DEFAULT_MATCH_LIGHTS);
   private String last;

   private record Values(boolean maps, int strength, List<String> skip, boolean light, String match) {
   }

   public ConfigFile(Path folder, boolean maps) {
      this.file = folder.resolve("gtnh_arch-client.toml");
      this.maps = maps;
      this.refresh();
   }

   @Override
   public synchronized void refresh() {
      try {
         String text = Files.exists(this.file) ? Files.readString(this.file) : "";
         if (text.equals(this.last)) {
            return;
         }
         Map<String, String> found = parse(text);
         Values d = this.now;
         if (this.last == null || !text.isEmpty()) {
            d = new Values(
               bool(found, "generateEmissionMaps", ArchConfig.DEFAULT_EMISSION_MAPS),
               number(found, "emissionStrength", ArchConfig.DEFAULT_EMISSION_STRENGTH, 1, 254),
               list(found, "skipNamespaces", ArchConfig.DEFAULT_EMISSION_SKIP),
               bool(found, "lightPiecesAreShaderLights", ArchConfig.DEFAULT_SHADER_LIGHT),
               choice(found, "matchUnlistedLights", ArchConfig.DEFAULT_MATCH_LIGHTS, ArchConfig.MATCH_LIGHTS_VALUES));
         }
         this.now = d;
         this.last = text;
         List<String> wanted = this.maps
            ? List.of("generateEmissionMaps", "emissionStrength", "skipNamespaces", "lightPiecesAreShaderLights", "matchUnlistedLights")
            : List.of("skipNamespaces", "lightPiecesAreShaderLights", "matchUnlistedLights");
         if (!found.keySet().containsAll(wanted)) {
            String fresh = this.write(d);
            Files.createDirectories(this.file.getParent());
            Files.writeString(this.file, fresh);
            this.last = fresh;
         }
      } catch (IOException | RuntimeException e) {
         LOG.warn("Could not read or write {}, the options stay as they are: {}", this.file, e.toString());
      }
   }

   /** the options by name, values as they stand in the file; section names don't matter, there is only one */
   static Map<String, String> parse(String text) {
      Map<String, String> out = new LinkedHashMap<>();
      String open = null;
      StringBuilder value = new StringBuilder();
      for (String raw : text.split("\\R")) {
         String line = uncomment(raw).trim();
         if (open == null) {
            int eq = line.indexOf('=');
            if (line.startsWith("[") || eq < 1) {
               continue;
            }
            open = line.substring(0, eq).trim();
            value.setLength(0);
            line = line.substring(eq + 1).trim();
         }
         value.append(line);
         // a list may run over several lines
         if (value.length() > 0 && value.charAt(0) == '[' && value.charAt(value.length() - 1) != ']') {
            continue;
         }
         out.put(open, value.toString());
         open = null;
      }
      return out;
   }

   private static String uncomment(String line) {
      char quote = 0;
      for (int i = 0; i < line.length(); i++) {
         char c = line.charAt(i);
         if (quote != 0) {
            quote = c == quote ? 0 : quote;
         } else if (c == '"' || c == '\'') {
            quote = c;
         } else if (c == '#') {
            return line.substring(0, i);
         }
      }
      return line;
   }

   private static boolean bool(Map<String, String> found, String key, boolean def) {
      String v = found.get(key);
      return v == null ? def : v.equals("true") || !v.equals("false") && wrong(key, v, def);
   }

   private static int number(Map<String, String> found, String key, int def, int min, int max) {
      String v = found.get(key);
      if (v == null) {
         return def;
      }
      try {
         int n = Integer.parseInt(v);
         return n < min || n > max ? wrong(key, v, def) : n;
      } catch (NumberFormatException e) {
         return wrong(key, v, def);
      }
   }

   private static String choice(Map<String, String> found, String key, String def, List<String> allowed) {
      String v = found.get(key);
      if (v == null) {
         return def;
      }
      Matcher m = STRING.matcher(v);
      String s = m.matches() ? m.group(1) != null ? m.group(1) : m.group(2) : v;
      return allowed.contains(s) ? s : wrong(key, v, def);
   }

   private static List<String> list(Map<String, String> found, String key, List<String> def) {
      String v = found.get(key);
      if (v == null) {
         return def;
      }
      if (!v.startsWith("[") || !v.endsWith("]")) {
         return wrong(key, v, def);
      }
      List<String> out = new ArrayList<>();
      Matcher m = STRING.matcher(v);
      while (m.find()) {
         out.add(m.group(1) != null ? m.group(1) : m.group(2));
      }
      return List.copyOf(out);
   }

   private static <T> T wrong(String key, String value, T def) {
      LOG.warn("gtnh_arch-client.toml: {} = {} is not possible, using {}", key, value, def);
      return def;
   }

   private String write(Values v) {
      StringBuilder s = new StringBuilder();
      s.append("# RE:Architecture Craft, client options. Read again when a shader pack or the resources are loaded (F3+T).\n\n[shaders]\n");
      if (this.maps) {
         s.append("\t# Make a LabPBR emission map (<texture>_s.png) for the textures of light blocks whose mod ships none, so shader\n");
         s.append("\t# packs that read LabPBR light them in their own colour. Maps from a resource pack or the mod itself always win.\n");
         s.append("\tgenerateEmissionMaps = ").append(v.maps).append('\n');
         s.append("\t# Emission written into generated maps for a block of light level 15 (1 = faint, 254 = full); dimmer blocks get less.\n");
         s.append("\temissionStrength = ").append(v.strength).append('\n');
      }
      s.append("\t# Mods (by mod id) whose lamps are left alone").append(this.maps ? " and get no emission maps" : "").append(". Shader packs already know vanilla lights.\n");
      s.append("\tskipNamespaces = [");
      for (int i = 0; i < v.skip.size(); i++) {
         s.append(i > 0 ? ", " : "").append('"').append(v.skip.get(i)).append('"');
      }
      s.append("]\n");
      s.append("\t# true: a glowing shape is the lamp it is cut from to shader packs with coloured light, so it casts that lamp's colour.\n");
      s.append("\t# false: the light pieces still glow and light their surroundings, in the pack's default colour.\n");
      s.append("\tlightPiecesAreShaderLights = ").append(v.light).append('\n');
      s.append("\t# Shader packs give coloured light only to the lamps on their own list. A full-block lamp that is not on it can be\n");
      s.append("\t# passed on as a listed lamp with the closest colour.\n");
      s.append("\t# same_mod: only as a listed lamp of the same mod. any: as any listed lamp, vanilla ones too. off: never.\n");
      s.append("\t# A lamp inside a shape always takes the closest listed lamp of any mod, unless this is off.\n");
      s.append("\tmatchUnlistedLights = \"").append(v.match).append("\"\n");
      return s.toString();
   }

   @Override
   public boolean emissionMaps() {
      return this.now.maps;
   }

   @Override
   public boolean shaderLight() {
      return this.now.light;
   }

   @Override
   public String matchLights() {
      return this.now.match;
   }

   @Override
   public int emissionStrength() {
      return this.now.strength;
   }

   @Override
   public List<? extends String> emissionSkip() {
      return this.now.skip;
   }
}
