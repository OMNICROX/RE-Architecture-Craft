package gtnharch;

import gtnharch.geom.CarpGen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ShapeBE extends BlockEntity {
   /**
    * @param data how the shape stands
    * @param turn the {@link ShapeBlock#turnOf turn} its block state had then
    */
   private record Held(ShapeData data, int turn) {
      /** most shapes of a big build look like many others: those share one of these (one per hash, so it can't grow) */
      private static final Held[] SHARED = new Held[1 << 14];

      static Held of(ShapeData data, int turn) {
         Held held = new Held(data, turn);
         int hash = held.hashCode();
         int at = (hash ^ hash >>> 15) & SHARED.length - 1;
         Held was = SHARED[at];
         if (held.equals(was)) {
            return was;
         }
         SHARED[at] = held;
         return held;
      }
   }

   private static final String TURN = "Turned";
   /** as {@link #TURN}: the data says how the shape stands, whatever the block state says */
   private static final byte AS_IT_STANDS = -1;
   private volatile boolean told;
   private static final Held NEW = new Held(new ShapeData(0, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), null, ""), 0);
   private volatile Held held = NEW;
   private static final java.util.concurrent.atomic.AtomicReferenceFieldUpdater<ShapeBE, Held> HELD =
      java.util.concurrent.atomic.AtomicReferenceFieldUpdater.newUpdater(ShapeBE.class, Held.class, "held");

   private record Taken(Held held, int level, long time) {
   }

   /**
    * What the client took away lately. It breaks a block before it has the server's word, and when the server does not agree
    * (a claim, spawn protection, out of reach) the game puts the block back, but a new one: every shape became a stone roof tile.
    */
   private static final java.util.Map<BlockPos, Taken> TAKEN = new java.util.LinkedHashMap<>() {
      @Override
      protected boolean removeEldestEntry(java.util.Map.Entry<BlockPos, Taken> eldest) {
         return this.size() > 256;
      }
   };

   /** whether it got its shape from a tag while it stood in the world already (an item's, as it is placed), which its neighbours do not hear of */
   private boolean untold;

   public ShapeBE(BlockPos var1, BlockState var2) {
      this(GtnhArch.SHAPE_BE.get(), var1, var2);
   }

   /** for a loader's own subclass registered under the same type */
   protected ShapeBE(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos var1, BlockState var2) {
      super(type, var1, var2);
   }

   @Override
   public void setLevel(net.minecraft.world.level.Level level) {
      super.setLevel(level);
      if (level.isClientSide() && this.held == NEW) {
         synchronized (TAKEN) {
            Taken taken = TAKEN.remove(this.worldPosition);
            if (taken != null && taken.level == System.identityHashCode(level) && System.currentTimeMillis() - taken.time < 10000L) {
               this.held = taken.held;
               this.told = true;
            }
         }
      }
      LodMaterials.update(this);
   }

   @Override
   public void setRemoved() {
      LodMaterials.remove(this);
      if (this.level != null && this.level.isClientSide() && this.held != NEW) {
         synchronized (TAKEN) {
            TAKEN.put(this.worldPosition, new Taken(this.held, System.identityHashCode(this.level), System.currentTimeMillis()));
         }
      }
      super.setRemoved();
   }

   @Override
   public void clearRemoved() {
      super.clearRemoved();
      LodMaterials.update(this);
   }

   /**
    * The shape as it stands. Structures, schematics and the like turn and mirror block states only; the block entity comes
    * along as it was. So when the state has turned since the data was written, the shape turns after it.
    */
   public ShapeData data() {
      Held now = this.held;
      int turn = ShapeBlock.turnOf(this.getBlockState());
      if (turn != now.turn) {
         Held turned = Held.of(now.data.turned(now.turn, turn), turn);
         // chunks are drawn on other threads: what was loaded or set meanwhile stays
         HELD.compareAndSet(this, now, turned);
         now = turned;
      }
      return now.data;
   }

   /** false on a client that was never told what this shape looks like: it shows as plain stone then */
   public boolean hasData() {
      return this.told;
   }

   @Override
   public void setBlockState(BlockState state) {
      boolean turns = ShapeBlock.turnOf(state) != ShapeBlock.turnOf(this.getBlockState());
      super.setBlockState(state);
      if (turns && this.level != null && this.level.isClientSide()) {
         gtnharch.platform.Platform.get().shapeDataChanged(this);
      }
   }

   public void setData(ShapeData var1) {
      this.told = true;
      ShapeData was = this.data();
      this.held = Held.of(var1, ShapeBlock.turnOf(this.getBlockState()));
      LodMaterials.update(this);
      this.setChanged();
      if (this.level != null) {
         if (this.level.isClientSide()) {
            gtnharch.platform.Platform.get().shapeDataChanged(this);
         }

         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
         if (this.level instanceof net.minecraft.server.level.ServerLevel && (this.untold || !was.sameOutline(var1))) {
            this.untold = false;
            // the game tells the neighbours about new block states only: fences that join it, torches that hang on it
            this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock(), null);
            this.getBlockState().updateNeighbourShapes(this.level, this.worldPosition, 2);
         }
      }
   }

   @Override
   protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
      super.loadAdditional(input);
      CompoundTag var1 = ValueBridge.read(input, "i:Shape", "b:side", "b:turn", "b:offsetX", "i:Disconnected", "c:Base", "c:Secondary",
         "c:Panels", "a:Boxes", "i:Data", "b:Turned");
      this.told |= var1.contains("Shape");
      this.held = Held.of(readData(var1, this.getBlockState()), ShapeBlock.turnOf(this.getBlockState()));
      this.untold |= this.level != null;
      if (this.level != null && this.level.isClientSide()) {
         gtnharch.platform.Platform.get().shapeDataChanged(this);
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 8);
      }

      LodMaterials.update(this);
   }

   /** the {@link ShapeBlock#turnOf turn} of the block state a saved shape had */
   static int turnOf(CompoundTag tag) {
      return Math.max(0, tag.getByteOr(TURN, (byte) 0));
   }

   /** how a saved shape stands when its block has this state (see {@link #data}) */
   public static ShapeData readData(CompoundTag tag, BlockState state) {
      int from = tag.getByteOr(TURN, (byte) 0), to = ShapeBlock.turnOf(state);
      ShapeData data = readData(tag);
      return from < 0 || from == to ? data : data.turned(from & 7, to);
   }

   /** a shape's data from the tag a block entity is saved in */
   public static ShapeData readData(CompoundTag var1) {
      BlockState var2 = readState(var1, "Base");
      if (var2 == null) {
         var2 = Blocks.STONE.defaultBlockState();
      }

      BlockState var3 = readState(var1, "Secondary");
      // commands and other programs write what they like
      return new ShapeData(
         var1.getIntOr("Shape", 0), Math.floorMod(var1.getByteOr("side", (byte) 0), 6), Math.floorMod(var1.getByteOr("turn", (byte) 0), 4), Math.max(-8, Math.min(8, var1.getByteOr("offsetX", (byte) 0))),
         var1.getIntOr("Disconnected", 0) & 63, var2, var3, readExtra(var1), Panels.read(var1)
      );
   }

   /** what shapes from 200 on have besides their number: the boxes of a detail block, the number of a carpenter's block */
   static String readExtra(CompoundTag tag) {
      int shape = tag.getIntOr("Shape", 0);
      if (shape == 202) {
         return CarpGen.tidy(tag.getIntArray("Boxes").orElse(new int[0]));
      }
      return shape >= 200 && tag.contains("Data") ? Integer.toString(tag.getIntOr("Data", 0)) : "";
   }

   /** {@link #writeData} for a block whose state may have been turned already: the shape is to stand just like this */
   public static void writeFixed(ShapeData data, CompoundTag tag) {
      writeData(data, tag);
      tag.putByte(TURN, AS_IT_STANDS);
   }

   /** the other way round: everything {@link #readData} needs */
   public static void writeData(ShapeData var2, CompoundTag var1) {
      var1.putInt("Shape", var2.shape());
      var1.putByte("side", (byte)var2.side());
      var1.putByte("turn", (byte)var2.turn());
      if (var2.offX() != 0) {
         var1.putByte("offsetX", (byte)var2.offX());
      }

      if (var2.disc() != 0) {
         var1.putInt("Disconnected", var2.disc());
      }

      var1.put("Base", NbtUtils.writeBlockState(var2.base()));
      if (var2.sec() != null) {
         var1.put("Secondary", NbtUtils.writeBlockState(var2.sec()));
      }

      var2.panels().write(var1);
      if (var2.shape() == 202) {
         var1.putIntArray("Boxes", CarpGen.parse(var2.extra()));
      } else if (var2.shape() >= 200 && !var2.extra().isEmpty()) {
         var1.putInt("Data", CarpGen.parse(var2.extra())[0]);
      }
   }

   /** a block from a tag; null when there is none, or it is of a mod that is gone, or its name is none at all */
   static BlockState readState(CompoundTag var0, String var1) {
      if (!var0.contains(var1)) {
         return null;
      } else {
         try {
            BlockState var2 = StateNbt.read(var0.getCompoundOrEmpty(var1));
            return var2.isAir() ? null : var2;
         } catch (RuntimeException e) {
            return null;
         }
      }
   }

   @Override
   protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
      super.saveAdditional(output);
      CompoundTag var1 = new CompoundTag();
      writeData(this.data(), var1);
      if (this.held.turn != 0) {
         var1.putByte(TURN, (byte) this.held.turn);
      }
      ValueBridge.write(output, var1);
   }

   @Override
   public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
      return this.saveWithoutMetadata(registries);
   }

   // BlockEntity.getUpdatePacket: this source uses SRG names, so it must be spelled getUpdatePacket or the server never sends
   // a shape's data to clients after a change (new shapes then show as stone until the chunk reloads)
   @Override
   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }
}
