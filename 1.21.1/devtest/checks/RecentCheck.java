import gtnharch.geom.Recent;
import java.util.concurrent.atomic.*;

/** Runs without the game: the cache keeps what is in use, forgets the rest, stays in its size, and holds with many threads. */
public class RecentCheck {
   public static void main(String[] a) throws Exception {
      int bad = 0;
      AtomicInteger made = new AtomicInteger();
      Recent<Integer, String> r = new Recent<>(100);
      for (int i = 0; i < 100000; i++) {
         r.computeIfAbsent(i, k -> "v" + k);
         if (!r.computeIfAbsent(7, k -> { made.incrementAndGet(); return "v7"; }).equals("v7")) bad++;
         if (r.size() > 200) bad++;
      }
      if (made.get() != 1) { bad++; System.out.println("in use, yet made " + made); }
      made.set(0);
      r.clear();
      for (int round = 0; round < 50; round++) for (int i = 0; i < 100; i++) r.computeIfAbsent(i, k -> { made.incrementAndGet(); return "x"; });
      if (made.get() != 100) { bad++; System.out.println("a full half in use was made " + made + " times"); }
      AtomicLong wrong = new AtomicLong();
      Thread[] t = new Thread[8];
      for (int n = 0; n < t.length; n++) {
         int seed = n;
         t[n] = new Thread(() -> {
            java.util.Random rnd = new java.util.Random(seed);
            for (int i = 0; i < 500000; i++) {
               int k = rnd.nextInt(400);
               if (!("v" + k).equals(CHECK.computeIfAbsent(k, x -> "v" + x))) wrong.incrementAndGet();
               if (CHECK.size() > 216) wrong.incrementAndGet();
               if (i % 5000 == 0) CHECK.clear();
            }
         });
         t[n].start();
      }
      for (Thread x : t) x.join();
      if (wrong.get() != 0) { bad++; System.out.println(wrong + " wrong with threads"); }
      System.out.println(bad == 0 ? "ALL OK" : "WRONG " + bad);
      System.exit(bad == 0 ? 0 : 1);
   }
   static final Recent<Integer, String> CHECK = new Recent<>(100);
}
