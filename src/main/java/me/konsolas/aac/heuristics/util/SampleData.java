package me.konsolas.aac.heuristics.util;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;

public class SampleData<T extends Number> {
   private final Deque<T> samples;
   private final int capacity;

   public SampleData(int capacity) {
      this.capacity = capacity;
      this.samples = new ArrayDeque<>(capacity);
   }

   public void add(T sample) {
      if (this.samples.size() >= this.capacity) {
         this.samples.poll();
      }

      this.samples.add(sample);
   }

   public Collection<T> getSamples() {
      return this.samples;
   }

   public double getAverage() {
      double sum = 0.0;

      for (T sample : this.samples) {
         sum += sample.doubleValue();
      }

      return sum / this.samples.size();
   }

   public void clear() {
      this.samples.clear();
   }
}
