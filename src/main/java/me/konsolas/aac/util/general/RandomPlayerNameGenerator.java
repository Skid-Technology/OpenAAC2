package me.konsolas.aac.util.general;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class RandomPlayerNameGenerator {
   private static final List<Alphabet> LETTERS = Collections.unmodifiableList(Arrays.asList(Alphabet.values()));
   private static final Random RANDOM = new Random();

   public static String generateName() {
      int length = 3 + RANDOM.nextInt(4);
      StringBuilder builder = new StringBuilder();

      while (length > 0) {
         length--;
         builder.append(randomLetter());
      }

      builder.append(RANDOM.nextInt(999999));
      return builder.toString();
   }

   private static String randomLetter() {
      return LETTERS.get(RANDOM.nextInt(LETTERS.size())).name();
   }

   private enum Alphabet {
      a,
      b,
      c,
      d,
      e,
      f,
      g,
      h,
      i,
      j,
      k,
      l,
      m,
      n,
      o,
      p,
      q,
      r,
      s,
      t,
      u,
      v,
      w,
      x,
      y,
      z
   }
}
