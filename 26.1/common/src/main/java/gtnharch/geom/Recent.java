package gtnharch.geom;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Finished things that are kept for the next time, for every thread. When it is full it forgets what nobody asked for
 * lately and keeps the rest: there are two halves, and a full new half takes the place of the old one. Whatever is asked
 * for in the old half moves to the new one. (Forgetting everything at once made big builds work out every shape again
 * and again.) Holds between one and two times the given number. The same file in every version.
 */
public final class Recent<K, V> {
   private final int half;
   private volatile Halves<K, V> halves = new Halves<>(new ConcurrentHashMap<>(), Map.of());

   private record Halves<K, V>(Map<K, V> fresh, Map<K, V> old) {
   }

   public Recent(int half) {
      this.half = half;
   }

   public V computeIfAbsent(K key, Function<? super K, ? extends V> make) {
      Halves<K, V> h = this.halves;
      V v = h.fresh.get(key);
      if (v != null) {
         return v;
      }
      V kept = h.old.get(key);
      if (kept != null) {
         v = h.fresh.putIfAbsent(key, kept);
         v = v == null ? kept : v;
      } else {
         v = h.fresh.computeIfAbsent(key, make);
      }
      if (h.fresh.size() >= this.half) {
         this.turn(h);
      }
      return v;
   }

   private synchronized void turn(Halves<K, V> full) {
      // only once, however many threads saw it full; a clear in between wins
      if (this.halves == full) {
         this.halves = new Halves<>(new ConcurrentHashMap<>(), full.fresh);
      }
   }

   public synchronized void clear() {
      this.halves = new Halves<>(new ConcurrentHashMap<>(), Map.of());
   }

   /** how many are kept, those in both halves counted twice */
   public int size() {
      Halves<K, V> h = this.halves;
      return h.fresh.size() + h.old.size();
   }
}
