package gtnharch.forge.mixin;

/** Building Gadgets 2 */
public final class Bg2Mixins extends OptionalMixins {
   private static final String[][] NEEDED = {
      {"util.BuildingUtils", "removeStacksFromInventory", ""}, {"util.BuildingUtils", "countItemStacks", ""}, {"util.BuildingUtils", "giveItemToPlayer", ""},
      {"util.GadgetUtils", "getDropsForBlockState", ""}, {"util.GadgetUtils", "getDropsForBlockStateGadget", ""}, {"util.GadgetUtils", "getItemForBlock", ""},
      {"util.FakeRenderingWorld", "getBlockStateWithoutReal", ""}, {"util.modes.BaseMode", "isExchangingValid", ""}, {"util.datatypes.StatePos", "getTag", ""},
      {"util.datatypes.StatePos", "rotate90Degrees", ""}, {"common.events.ServerTickHandler", "addToMap", ""},
      {"common.events.ServerTickHandler", "undoDestroy", "setRenderData"}, {"common.events.ServerBuildList", "addToBuiltList", ""},
      {"common.blockentities.RenderBlockBE", "setRenderData", ""}, {"common.worlddata.BG2Data", "getCopyPasteListAsNBTMap", ""},
      {"common.worlddata.BG2Data", "addToCopyPaste", ""}, {"common.worlddata.BG2Data", "popUndoList", ""}, {"common.worlddata.BG2Data", "statePosListToNBTMapArray", ""},
      {"common.worlddata.BG2Data", "statePosListFromNBTMapArray", ""}, {"common.items.GadgetBuilding", "onShiftAction", ""},
      {"common.items.GadgetExchanger", "onShiftAction", ""}, {"common.items.GadgetExchanger", "undo", ""}, {"common.items.GadgetCopyPaste", "buildAndStore", ""},
      {"client.renderer.VBORenderer", "generateRender",
         "Lcom/direwolf20/buildinggadgets2/util/FakeRenderingWorld;getBlockStateWithoutReal(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"},
      {"client.renderer.VBORenderer", "generateRender",
         "Lnet/minecraft/client/resources/model/BakedModel;getRenderTypes(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/util/RandomSource;Lnet/minecraftforge/client/model/data/ModelData;)Lnet/minecraftforge/client/ChunkRenderTypeSet;"},
      {"common.events.ServerTickHandler", "build",
         "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;|Lnet/minecraft/world/level/block/state/BlockState;m_60819_("},
      {"common.events.ServerTickHandler", "exchange",
         "Ljava/lang/Object;equals(Ljava/lang/Object;)Z"},
      {"common.events.ServerTickHandler", "exchange",
         "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;|Lnet/minecraft/world/level/block/state/BlockState;m_60819_("},
      {"common.events.ServerTickHandler", "remove",
         "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;|Lnet/minecraft/world/level/block/state/BlockState;m_60819_("},
      {"common.network.packets.PacketUpdateTemplateManager", "copyData",
         "Lcom/direwolf20/buildinggadgets2/common/worlddata/BG2Data;addToCopyPaste(Ljava/util/UUID;Ljava/util/ArrayList;)V"},
      {"util.BuildingUtils", "build",
         "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;|Lnet/minecraft/world/level/block/state/BlockState;m_60819_("},
      {"util.BuildingUtils", "exchange",
         "Ljava/lang/Object;equals(Ljava/lang/Object;)Z"},
      {"util.BuildingUtils", "exchange",
         "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;|Lnet/minecraft/world/level/block/state/BlockState;m_60819_("}
   };

   public Bg2Mixins() {
      super("buildinggadgets2", "com.direwolf20.buildinggadgets2.", NEEDED);
   }
}
