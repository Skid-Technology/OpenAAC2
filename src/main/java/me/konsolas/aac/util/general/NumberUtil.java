package me.konsolas.aac.util.general;

public class NumberUtil {
   public static boolean approximatelyEqual(double value, double target, double tolerance) {
      return value + tolerance > target && value - tolerance < target;
   }

   public static double multiplyRepeatedly(double base, double factor, int count) {
      for (int i = 0; i < count; i++) {
         base *= factor;
      }

      return base;
   }
}
