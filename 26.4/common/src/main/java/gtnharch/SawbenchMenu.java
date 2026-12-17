package gtnharch;

import gtnharch.geom.ShapeTable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.state.BlockState;

public class SawbenchMenu extends AbstractContainerMenu {
   public static final int W = 242;
   public static final int H = 224;
   public static final int PAGE_BUTTON = 64;
   final Container material;
   final ResultContainer result = new ResultContainer();
   final ContainerData data;
   final SawbenchBE be;
   final Player player;

   /** client side; the sawbench's position comes with the open-menu packet */
   public SawbenchMenu(int var1, Inventory var2, net.minecraft.core.BlockPos pos) {
      this(var1, var2, new SimpleContainer(1), new SimpleContainerData(2), null);
   }

   public SawbenchMenu(int var1, Inventory var2, SawbenchBE var3) {
      this(var1, var2, var3.material, var3.data, var3);
   }

   SawbenchMenu(int var1, Inventory var2, final Container var3, ContainerData var4, SawbenchBE var5) {
      super(GtnhArch.SAWBENCH_MENU.get(), var1);
      this.material = var3;
      this.data = var4;
      this.be = var5;
      this.player = var2.player;
      this.addSlot(new Slot(var3, 0, 12, 19, Slot.Section.INPUT) {
         @Override
         public void setChanged() {
            super.setChanged();
            SawbenchMenu.this.slotsChanged(var3);
         }
      });
      this.addSlot(new Slot(this.result, 0, 12, 57, Slot.Section.RESULT) {
         @Override
         public boolean mayPlace(ItemStack var1) {
            return false;
         }

         @Override
         public void onTake(Player var1, ItemStack var2) {
            var3.removeItem(0, SawbenchMenu.this.materialMultiple());
            SawbenchMenu.this.updateResult();
            super.onTake(var1, var2);
         }

         @Override
         public boolean mayPickup(Player var1) {
            return !this.getItem().isEmpty();
         }
      });

      for (int var6 = 0; var6 < 3; var6++) {
         for (int var7 = 0; var7 < 9; var7++) {
            this.addSlot(new Slot(var2, var7 + var6 * 9 + 9, 8 + var7 * 18, 143 + var6 * 18, Slot.Section.INVENTORY));
         }
      }

      for (int var8 = 0; var8 < 9; var8++) {
         this.addSlot(new Slot(var2, var8, 8 + var8 * 18, 200, Slot.Section.HOTBAR));
      }

      this.addDataSlots(var4);
      this.updateResult();
   }

   public int page() {
      return this.data.get(0);
   }

   public int slotInPage() {
      return this.data.get(1);
   }

   public boolean isDetail() {
      return this.page() == Detail.PAGE;
   }

   public int detailCode() {
      int var1 = this.slotInPage();
      return this.isDetail() && var1 >= 0 && var1 < Detail.ENTRIES.length ? Detail.ENTRIES[var1] : -1;
   }

   public int selectedShape() {
      int var1 = this.page();
      if (var1 >= 0 && var1 < ShapeTable.PAGES.length) {
         int var2 = this.slotInPage();
         return var2 >= 0 && var2 < ShapeTable.PAGES[var1].length ? ShapeTable.PAGES[var1][var2] : -1;
      } else {
         return -1;
      }
   }

   public static boolean acceptable(Block var0) {
      if (!(var0 instanceof TransparentBlock) && !(var0 instanceof StainedGlassBlock) && !(var0 instanceof SlabBlock)) {
         BlockState var1 = var0.defaultBlockState();
         if (var1.hasBlockEntity()) {
            return false;
         } else {
            try {
               return Block.isShapeFullBlock(var1.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
            } catch (Exception var3) {
               return false;
            }
         }
      } else {
         return true;
      }
   }

   public static boolean emitsLight(BlockState var0) {
      try {
         return var0.getLightEmission() > 0;
      } catch (Exception var2) {
         return false;
      }
   }

   boolean slabInput() {
      ItemStack var1 = this.material.getItem(0);
      if (var1.getItem() instanceof BlockItem var2 && var2.getBlock() instanceof SlabBlock) {
         return true;
      }

      return false;
   }

   public int materialMultiple() {
      if (this.isDetail()) {
         return this.detailCode() >= 0 ? 1 : 0;
      } else {
         int var1 = this.selectedShape();
         if (var1 < 0) {
            return 0;
         } else {
            byte var10000;
            label22: {
               ItemStack var2 = this.material.getItem(0);
               if (var2.getItem() instanceof BlockItem var4 && var4.getBlock() instanceof SlabBlock) {
                  var10000 = 2;
                  break label22;
               }

               var10000 = 1;
            }

            byte var3 = var10000;
            return var3 * ShapeTable.USED[var1];
         }
      }
   }

   public int resultMultiple() {
      if (this.isDetail()) {
         int var2 = this.detailCode();
         return var2 < 0 ? 0 : Math.max(1, Detail.made(var2) / (this.slabInput() ? 2 : 1));
      } else {
         int var1 = this.selectedShape();
         return var1 < 0 ? 0 : ShapeTable.MADE[var1];
      }
   }

   /** what the bench makes of the material in it now */
   private ItemStack sawn() {
      ItemStack var1 = ItemStack.EMPTY;
      if (this.isDetail()) {
         ItemStack var6 = this.material.getItem(0);
         int var7 = this.detailCode();
         if (var7 >= 0 && !var6.isEmpty() && var6.getItem() instanceof BlockItem var8 && acceptable(var8.getBlock())) {
            BlockState var11 = var8.getBlock().defaultBlockState();
            var1 = Detail.stack(var7, var11, this.resultMultiple());
         }
      } else {
         int var2 = this.selectedShape();
         ItemStack var3 = this.material.getItem(0);
         if (var2 >= 0
            && !var3.isEmpty()
            && var3.getItem() instanceof BlockItem var4
            && acceptable(var4.getBlock())
            && var3.getCount() >= this.materialMultiple()) {
            BlockState var9 = var4.getBlock().defaultBlockState();
            if (var2 == 60) {
               var1 = ShapeItems.cladding(var9, ShapeTable.MADE[var2]);
            } else {
               var1 = ShapeItems.shape(var2, var9, ShapeTable.MADE[var2], emitsLight(var9));
            }
         }
      }

      return var1;
   }

   void updateResult() {
      this.result.setItem(0, this.sawn());
      super.broadcastChanges();
   }

   /** the bench is everybody's: another player may have taken the material or picked another shape */
   @Override
   public void broadcastChanges() {
      if (this.be != null) {
         this.result.setItem(0, this.sawn());
      }

      super.broadcastChanges();
   }

   /** a double click gathers what lies around, it does not saw */
   @Override
   public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
      return slot.container != this.result && super.canTakeItemForPickAll(stack, slot);
   }

   @Override
   public void slotsChanged(Container var1) {
      super.slotsChanged(var1);
      this.updateResult();
   }

   /** the material is the bench's own: another player may have taken it since this menu worked out its result */
   @Override
   public void clicked(int slot, int button, net.minecraft.world.inventory.ContainerInput type, Player player) {
      this.updateResult();
      super.clicked(slot, button, type, player);
   }

   @Override
   public boolean clickMenuButton(Player var1, int var2) {
      if (var2 >= 64) {
         int var3 = var2 - 64;
         if (var3 < 0 || var3 > Detail.PAGE) {
            return false;
         }

         this.data.set(0, var3);
      } else {
         int var5 = this.page();
         if (var5 < 0 || var5 > Detail.PAGE) {
            return false;
         }

         int var4 = var5 == Detail.PAGE ? Detail.ENTRIES.length : ShapeTable.PAGES[var5].length;
         if (var2 < 0 || var2 >= var4) {
            return false;
         }

         this.data.set(1, var2);
      }

      if (this.be != null) {
         this.be.setChanged();
      }

      this.updateResult();
      return true;
   }

   @Override
   public ItemStack quickMoveStack(Player var1, int var2) {
      Slot var3 = this.slots.get(var2);
      if (!var3.hasItem()) {
         return ItemStack.EMPTY;
      } else {
         ItemStack var4 = var3.getItem();
         ItemStack var5 = var4.copy();
         if (var2 == 1) {
            if (!this.moveItemStackTo(var4, 2, 38, true)) {
               return ItemStack.EMPTY;
            } else {
               var3.onQuickCraft(var4, var5);
               var3.onTake(var1, var4);
               if (!var4.isEmpty()) {
                  // only a part of it fitted into the inventory
                  var1.drop(var4, false, net.minecraft.util.Prediction.PREDICTED);
               }

               return var5;
            }
         } else {
            if (var2 == 0) {
               if (!this.moveItemStackTo(var4, 2, 38, false)) {
                  return ItemStack.EMPTY;
               }
            } else if (!this.moveItemStackTo(var4, 0, 1, false)) {
               return ItemStack.EMPTY;
            }

            if (var4.isEmpty()) {
               var3.set(ItemStack.EMPTY);
            } else {
               var3.setChanged();
            }

            return var5;
         }
      }
   }

   @Override
   public boolean stillValid(Player var1) {
      return this.be == null || !this.be.isRemoved() && var1.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(this.be.getBlockPos())) < 64.0;
   }
}
