package me.konsolas.aac.util.movement;

import me.konsolas.aac.util.general.NumberUtil;

public class VerticalMotionModel {
   public static boolean isValidVerticalMotion(
      double deltaY,
      boolean fromOnGround,
      boolean toOnGround,
      boolean hasActiveVelocity,
      double velocityY,
      long velocityAgeTicks,
      double previousDeltaY,
      double tolerance,
      int jumpBoostLevel,
      int levitationLevel
   ) {
      double predictedDeltaY = predictNextDeltaY(previousDeltaY);
      double jumpDeltaY = jumpBoostLevel > 0 ? jumpBoostLevel / 10.0 + 0.42 : 0.42;
      if (levitationLevel > 0) {
         return fromOnGround && deltaY > 0.0
            ? true
            : isWithinTolerance(deltaY, predictLevitationDeltaY(previousDeltaY, levitationLevel), tolerance);
      }

      if (!hasActiveVelocity) {
         if (fromOnGround) {
            return isWithinUpperBound(deltaY, jumpDeltaY, tolerance);
         } else {
            return toOnGround
               ? isWithinLowerBound(deltaY, predictedDeltaY, tolerance)
               : isWithinTolerance(deltaY, predictedDeltaY, tolerance);
         }
      } else if (velocityAgeTicks < 5L) {
         return isWithinUpperBound(velocityY < 0.05 ? 0.05 : velocityY, predictedDeltaY, tolerance);
      } else {
         return velocityAgeTicks < 100L
            ? isWithinUpperBound(deltaY, predictedDeltaY, tolerance)
            : isWithinTolerance(deltaY, predictedDeltaY, tolerance);
      }
   }

   public static boolean isWithinUpperBound(double actual, double expected, double tolerance) {
      return actual < expected + tolerance / 2.0;
   }

   public static boolean isWithinLowerBound(double actual, double expected, double tolerance) {
      return actual > expected - tolerance / 2.0;
   }

   public static boolean isWithinTolerance(double actual, double expected, double tolerance) {
      return NumberUtil.approximatelyEqual(actual, expected, tolerance);
   }

   public static double predictNextDeltaY(double previousDeltaY) {
      previousDeltaY -= 0.08;
      return previousDeltaY * 0.98;
   }

   public static double predictLevitationDeltaY(double previousDeltaY, int levitationLevel) {
      if (levitationLevel > 127) {
         previousDeltaY -= (255 - levitationLevel) * 0.005;
         previousDeltaY = previousDeltaY < -((255 - levitationLevel) * 0.05) ? -((255 - levitationLevel) * 0.05) : previousDeltaY;
         previousDeltaY *= 0.98;
      } else {
         previousDeltaY += levitationLevel * 0.005;
         previousDeltaY = previousDeltaY > levitationLevel * 0.05 ? levitationLevel * 0.05 : previousDeltaY;
         previousDeltaY *= 0.98;
      }

      return previousDeltaY;
   }

   public static double predictSlimeBounceDeltaY(double impactVelocity) {
      return Math.abs(impactVelocity * 1.5);
   }
}
