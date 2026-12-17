package gtnharch.compat;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.addon.harvest.HarvestToolProvider;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.JadeIds;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** What Jade shows of a shape. Only Jade loads this class. */
@WailaPlugin
public class JadeCompat implements IWailaPlugin {
   static final Identifier UID = Identifier.fromNamespaceAndPath("gtnh_arch", "materials");
   static final Identifier TOOL = Identifier.fromNamespaceAndPath("gtnh_arch", "harvest_tool");
   private static IWailaClientRegistration client;

   /** the title is the name of the shape's item, not of the block they all share */
   @Override
   public void register(IWailaCommonRegistration var1) {
      var1.blockOperations().pick(var1.blockOperations().map(GtnhArch.SHAPE.get().defaultBlockState()));
   }

   @Override
   public void registerClient(IWailaClientRegistration var1) {
      client = var1;
      var1.registerBlockComponent(JadeCompat.Materials.INSTANCE, ShapeBlock.class);
      var1.registerBlockComponent(JadeCompat.Tool.INSTANCE, ShapeBlock.class);
   }

   public static enum Materials implements IBlockComponentProvider {
      INSTANCE;

      public void appendTooltip(ITooltip var1, BlockAccessor var2, IPluginConfig var3) {
         if (var2.getBlockEntity() instanceof ShapeBE var4) {
            ShapeData var6 = var4.data();
            if (var6 != null && var6.base() != null) {
               var1.add(
                  Component.literal("Imitating: ").withStyle(ChatFormatting.GRAY).append(var6.base().getBlock().getName().withStyle(ChatFormatting.WHITE))
               );
               if (!var6.panels().isEmpty()) {
                  int count = 0;
                  for (int pi = 0; pi < 6; pi++) {
                     count += var6.panels().get(pi) != null ? 1 : 0;
                  }
                  var1.add(Component.literal("+ " + count + (count == 1 ? " face panel" : " face panels")).withStyle(ChatFormatting.DARK_GRAY));
               }

               if (var6.sec() != null) {
                  var1.add(
                     Component.literal("+ ").withStyle(ChatFormatting.DARK_GRAY).append(var6.sec().getBlock().getName().withStyle(ChatFormatting.GRAY))
                  );
               }
            }
         }
      }

      public Identifier getUid() {
         return JadeCompat.UID;
      }
   }

   /**
    * Jade's line with the right tool. Jade looks at the block state only, which all shapes share, so its own line shows the
    * same tool for every one of them: it gives way to what Jade shows for the material.
    */
   public static enum Tool implements IBlockComponentProvider {
      INSTANCE;

      @Override
      public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
         BlockState material = ShapeBlock.minedAs(accessor.getLevel(), accessor.getPosition(), accessor.getPlayer());
         if (material == null || !config.get(JadeIds.MC_HARVEST_TOOL)) {
            return;
         }
         tooltip.remove(JadeIds.MC_HARVEST_TOOL);
         try {
            HarvestToolProvider.INSTANCE.appendTooltip(tooltip, client.blockAccessor().from(accessor).blockState(material).build(), config);
         } catch (LinkageError e) {
            // not a part of Jade's API: a version that has it somewhere else shows no tool for shapes
         }
      }

      @Override
      public Identifier getUid() {
         return TOOL;
      }

      /** no switch of its own: Jade's turns both off */
      @Override
      public boolean isRequired() {
         return true;
      }

      /** after Jade's own line, which comes at 8000 */
      @Override
      public int getDefaultPriority() {
         return 8001;
      }
   }
}
