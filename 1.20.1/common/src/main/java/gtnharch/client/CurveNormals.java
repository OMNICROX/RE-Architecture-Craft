package gtnharch.client;

import java.util.Arrays;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

/**
 * Round shapes under shader packs. A curve is made of many small flat faces, and each corner of them knows which way the
 * curve looks there. Oculus and Iris work out one direction for a whole face instead and give it to all four corners, so
 * a column showed every strip it is made of. Once they have written a face of a shape, the corners get their own
 * directions back. The faces wait here in the order they are drawn in; a face that is not the next one is left alone.
 */
public final class CurveNormals {
   private static final class Waiting {
      /** x, y, z of each corner, and where it looks to (three signed bytes; the fifth number says if they differ) */
      float[] pos = new float[12 * 64];
      int[] normal = new int[5 * 64];
      int next, end;
      final int[][] at = new int[4][3];
   }

   private static final ThreadLocal<Waiting> WAITING = ThreadLocal.withInitial(Waiting::new);
   private static boolean said;

   /** for the tests: curved faces that got their corners back, and faces that came in another order than expected */
   public static final java.util.concurrent.atomic.LongAdder GIVEN = new java.util.concurrent.atomic.LongAdder(), LEFT = new java.util.concurrent.atomic.LongAdder();

   private CurveNormals() {
   }

   /** a block begins, or with {@code more} another part of the same block */
   public static void begin(boolean more) {
      Waiting w = WAITING.get();
      if (!more || w.next == w.end) {
         w.next = w.end = 0;
      }
   }

   /** the next face to be drawn, in the game's own layout, from corner {@code first} on */
   public static void add(int[] vertices, int first) {
      Waiting w = WAITING.get();
      if (w.end * 12 == w.pos.length) {
         w.pos = Arrays.copyOf(w.pos, w.pos.length * 2);
         w.normal = Arrays.copyOf(w.normal, w.normal.length * 2);
      }
      int p = w.end * 12, n = w.end * 5;
      boolean curved = false, all = true;
      for (int i = 0; i < 4; i++) {
         int v = (first + i & 3) * 8;
         for (int k = 0; k < 3; k++) {
            w.pos[p + i * 3 + k] = Float.intBitsToFloat(vertices[v + k]);
         }
         int one = vertices[v + 7] & 0xFFFFFF;
         w.normal[n + i] = one;
         all &= one != 0;
         curved |= one != w.normal[n];
      }
      w.normal[n + 4] = all && curved ? 1 : 0;
      w.end++;
   }

   /** four corners of 40 bytes have been written up to {@code to}; {@code wide}: places in 20 bits (Iris) instead of 16 (Oculus) */
   public static void written(long to, boolean wide, Vector3f face) {
      Waiting w = WAITING.get();
      if (w.next == w.end) {
         return;
      }
      long start = to - 160L;
      for (int i = 0; i < 4; i++) {
         long v = start + i * 40L;
         for (int k = 0; k < 3; k++) {
            w.at[i][k] = wide ? (MemoryUtil.memGetInt(v) >> k * 10 & 1023) << 10 | MemoryUtil.memGetInt(v + 4L) >> k * 10 & 1023
               : MemoryUtil.memGetShort(v + k * 2L) & 0xFFFF;
         }
      }
      float steps = wide ? 32768.0F : 2048.0F;
      int turn = -1, found = w.next;
      // normally the next one; a face that never came must not cost the rest of the shape
      for (; found < w.end && found < w.next + 4 && turn < 0; found++) {
         turn = turn(w, found * 12, steps);
      }
      if (turn < 0) {
         LEFT.increment();
         return;
      }
      w.next = found;
      int n = (found - 1) * 5;
      if (w.normal[n + 4] == 0) {
         return;
      }
      GIVEN.increment();
      for (int i = 0; i < 4; i++) {
         int one = w.normal[n + (i + turn & 3)];
         float x = (byte) one, y = (byte) (one >> 8), z = (byte) (one >> 16);
         if (x * face.x + y * face.y + z * face.z > 38.0F) {
            MemoryUtil.memPutInt(start + i * 40L + 28L, one);
         }
      }
      if (!said) {
         said = true;
         org.slf4j.LoggerFactory.getLogger("gtnh_arch").info("Round shapes keep their smooth shading in shader packs");
      }
   }

   /** the corner of a waiting face that was written first, or -1 if it is another face */
   private static int turn(Waiting w, int p, float steps) {
      for (int k = 0; k < 4; k++) {
         boolean same = true;
         for (int i = 1; i < 4 && same; i++) {
            for (int axis = 0; axis < 3; axis++) {
               float want = (w.pos[p + (i + k & 3) * 3 + axis] - w.pos[p + k * 3 + axis]) * steps;
               same &= Math.abs(w.at[i][axis] - w.at[0][axis] - want) <= 3.0F;
            }
         }
         if (same) {
            return k;
         }
      }
      return -1;
   }
}
