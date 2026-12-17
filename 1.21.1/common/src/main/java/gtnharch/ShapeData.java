package gtnharch;

import gtnharch.geom.CarpGen;
import gtnharch.geom.Turns;
import net.minecraft.world.level.block.state.BlockState;

public record ShapeData(int shape, int side, int turn, int offX, int disc, BlockState base, BlockState sec, String extra, Panels panels) {
   public ShapeData(int shape, int side, int turn, int offX, int disc, BlockState base, BlockState sec, String extra) {
      this(shape, side, turn, offX, disc, base, sec, extra, Panels.NONE);
   }

   public ShapeData withPanels(Panels p) {
      return new ShapeData(this.shape, this.side, this.turn, this.offX, this.disc, this.base, this.sec, this.extra, p);
   }

   /** whether it fills the same part of the block as the other one, going by how it is made */
   boolean sameOutline(ShapeData o) {
      return this.shape == o.shape && this.side == o.side && this.turn == o.turn && this.offX == o.offX && this.extra.equals(o.extra);
   }

   /** the same shape with a block's worth of looks only: what an item of it keeps, without how it was turned */
   public ShapeData upright() {
      return new ShapeData(this.shape, 0, 0, 0, 0, this.base, this.sec, this.extra, this.panels);
   }

   /** the shape after its building is turned clockwise (seen from above) by a quarter */
   public ShapeData clockwise() {
      return this.turned(Turns.CLOCKWISE);
   }

   /** the shape after the block is turned, see {@link Turns} */
   public ShapeData turned(int[][] by) {
      int to = this.shape < 200 ? Turns.sideTurn(this.side, this.turn, by) : this.side * 4 + this.turn;
      return new ShapeData(this.shape, to / 4, to % 4, this.offX, this.turnedDisc(by), this.base, this.sec, this.turnedExtra(by), this.panels);
   }

   /** the shape after its building is mirrored, east and west changing places */
   public ShapeData mirrored() {
      if (this.shape >= 200) {
         return new ShapeData(this.shape, this.side, this.turn, this.offX, this.turnedDisc(Turns.MIRROR), this.base, this.sec, this.turnedExtra(Turns.MIRROR), this.panels);
      }
      int to = Turns.sideTurnMirrored(this.shape, this.side, this.turn);
      int[][] plane = Turns.plane(this.shape);
      Panels moved = this.panels;
      if (!moved.isEmpty()) {
         moved = Panels.NONE;
         for (int i = 0; i < 6; i++) {
            if (this.panels.get(i) != null) {
               moved = moved.with(Turns.direction(i, plane), this.panels.get(i));
            }
         }
      }
      return new ShapeData(Turns.counterpart(this.shape), to / 4, to % 4, plane[0][0] < 0 ? -this.offX : this.offX, this.turnedDisc(Turns.MIRROR), this.base, this.sec, this.extra, moved);
   }

   /** the shape when the {@link ShapeBlock#turnOf turn} of its block state changes */
   ShapeData turned(int from, int to) {
      ShapeData d = this;
      for (int i = from & 3; i > 0 && i < 4; i++) {
         d = d.clockwise();
      }
      if (((from ^ to) & 4) != 0) {
         d = d.mirrored();
      }
      for (int i = 0; i < (to & 3); i++) {
         d = d.clockwise();
      }
      return d;
   }

   /** the sides it does not connect to */
   private int turnedDisc(int[][] by) {
      int out = 0;
      for (int d = 0; d < 6; d++) {
         if ((this.disc & 1 << d) != 0) {
            out |= 1 << Turns.direction(d, by);
         }
      }
      return out;
   }

   private String turnedExtra(int[][] by) {
      int[] n = CarpGen.parse(this.extra);
      if (n.length == 0) {
         return this.extra;
      }
      if (this.shape != 202) {
         return this.shape < 200 ? this.extra : Integer.toString(this.shape == 200 ? Turns.slope(n[0], by) : Turns.collapsible(n[0], by));
      }
      StringBuilder out = new StringBuilder();
      for (int i : Turns.boxes(n, by)) {
         out.append(out.length() == 0 ? "" : ",").append(i);
      }
      return out.toString();
   }

   public boolean connectionEnabled(int var1) {
      return (this.disc & 1 << var1) == 0;
   }
}
