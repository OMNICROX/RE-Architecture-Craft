import gtnharch.ArchConfig;
import gtnharch.ConfigFile;
import java.nio.file.*;
import java.util.List;

/** Runs without the game: gtnh_arch-client.toml is made, read, read again, and survives nonsense. Same file in every version. */
public class ConfigCheck {
   static int bad, n;

   static void eq(String what, Object want, Object got) {
      n++;
      if (!want.equals(got)) {
         bad++;
         System.out.println("WRONG " + what + ": wanted " + want + ", got " + got);
      }
   }

   public static void main(String[] a) throws Exception {
      for (boolean maps : new boolean[]{true, false}) {
         Path d = Files.createTempDirectory("cfg").resolve("config"), f = d.resolve("gtnh_arch-client.toml");
         ConfigFile c = new ConfigFile(d, maps);
         String made = Files.readString(f);
         eq("maps option in file", maps, made.contains("generateEmissionMaps"));
         eq("defaults", "true same_mod [minecraft] 200 true", c.shaderLight() + " " + c.matchLights() + " " + c.emissionSkip() + " " + c.emissionStrength() + " " + c.emissionMaps());
         eq("reading its own file changes nothing", made, again(d, f, maps));
         Files.writeString(f, made.replace("ShaderLights = true", "ShaderLights = false").replace("\"same_mod\"", "\"any\" # note").replace("[\"minecraft\"]", "[\n  \"a#b\", 'c',\n]"));
         String mine = Files.readString(f);
         eq("not read before asked", true, c.shaderLight());
         ArchConfig.setSource(c);
         ArchConfig.refresh();
         eq("changed", "false any [a#b, c]", c.shaderLight() + " " + c.matchLights() + " " + c.emissionSkip());
         eq("player's file left alone", mine, Files.readString(f));
         Files.writeString(f, "[shaders]\r\nlightPiecesAreShaderLights = false\r\n");
         c.refresh();
         eq("missing options added, value kept", "false same_mod", c.shaderLight() + " " + c.matchLights());
         eq("written back", true, Files.readString(f).contains("ShaderLights = false") && Files.readString(f).contains("matchUnlistedLights"));
         String broken = "lightPiecesAreShaderLights = maybe\nmatchUnlistedLights = 7\nskipNamespaces = \"x\"\nemissionStrength = 900\ngenerateEmissionMaps=\n= = =\n[[[";
         Files.writeString(f, broken);
         c.refresh();
         eq("nonsense gives defaults", "true same_mod [minecraft] 200 true", c.shaderLight() + " " + c.matchLights() + " " + c.emissionSkip() + " " + c.emissionStrength() + " " + c.emissionMaps());
         eq("nonsense file left alone", broken, Files.readString(f));
         Files.writeString(f, "matchUnlistedLights = \"off\"\nlightPiecesAreShaderLights = false\nskipNamespaces = []\ngenerateEmissionMaps = false\nemissionStrength = 1\n");
         c.refresh();
         Files.delete(f);
         c.refresh();
         eq("deleted file comes back with the values in use", "false off []", c.shaderLight() + " " + c.matchLights() + " " + c.emissionSkip());
         eq("and is there", true, Files.exists(f));
      }
      // the file Forge 1.20.1 writes
      Path d = Files.createTempDirectory("forge");
      Files.writeString(d.resolve("gtnh_arch-client.toml"), "\n[shaders]\n\t#text = with equals\n\tgenerateEmissionMaps = false\n\t#Range: 1 ~ 254\n\temissionStrength = 50\n\tskipNamespaces = [\"minecraft\", \"x\"]\n\tlightPiecesAreShaderLights = false\n\t#Allowed Values: off, same_mod, any\n\tmatchUnlistedLights = \"off\"\n\n");
      ConfigFile c = new ConfigFile(d, true);
      eq("Forge's file", "false 50 [minecraft, x] false off", c.emissionMaps() + " " + c.emissionStrength() + " " + c.emissionSkip() + " " + c.shaderLight() + " " + c.matchLights());
      System.out.println(bad == 0 ? "ALL OK " + n : bad + " of " + n + " WRONG");
      System.exit(bad == 0 ? 0 : 1);
   }

   static String again(Path d, Path f, boolean maps) throws Exception {
      new ConfigFile(d, maps);
      return Files.readString(f);
   }
}
