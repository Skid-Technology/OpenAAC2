package me.konsolas.aac.util;

import org.bukkit.entity.EntityType;

public class EntityTargetCategories {
   public static boolean isReachTarget(EntityType type) {
      switch (type) {
         case PLAYER:
         case VILLAGER:
         case ZOMBIE:
         case PIG_ZOMBIE:
         case SKELETON:
         case WITCH:
         case SNOWMAN:
         case BLAZE:
         case CREEPER:
         case CHICKEN:
         case ENDERMAN:
         case SILVERFISH:
         case ENDERMITE:
         case RABBIT:
         case BAT:
         case WOLF:
            return true;
         default:
            return false;
      }
   }

   public static boolean isKillauraTarget(EntityType type) {
      switch (type) {
         case PLAYER:
         case VILLAGER:
         case ZOMBIE:
         case PIG_ZOMBIE:
         case SKELETON:
         case WITCH:
         case SNOWMAN:
         case BLAZE:
         case CREEPER:
         case CHICKEN:
         case ENDERMAN:
            return true;
         default:
            return false;
      }
   }

   public static boolean isPrimaryCombatTarget(EntityType type) {
      switch (type) {
         case PLAYER:
         case VILLAGER:
         case ZOMBIE:
         case PIG_ZOMBIE:
         case SKELETON:
         case WITCH:
         case SNOWMAN:
            return true;
         default:
            return false;
      }
   }

   public static boolean isKnockbackSource(EntityType type) {
      switch (type) {
         case PRIMED_TNT:
            return false;
         default:
            return true;
      }
   }
}
