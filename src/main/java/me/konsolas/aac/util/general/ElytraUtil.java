package me.konsolas.aac.util.general;

import java.lang.reflect.Method;
import org.bukkit.entity.Player;

public class ElytraUtil {
   private static Method getHandleMethod;
   private static Method isGlidingMethod;

   public static boolean isGliding(Player player) {
      try {
         if (getHandleMethod == null) {
            getHandleMethod = player.getClass().getDeclaredMethod("getHandle");
            getHandleMethod.setAccessible(true);
         }

         Object entityPlayer = getHandleMethod.invoke(player);
         if (isGlidingMethod == null) {
            isGlidingMethod = entityPlayer.getClass().getSuperclass().getSuperclass().getDeclaredMethod("cG");
            isGlidingMethod.setAccessible(true);
         }

         return (Boolean) isGlidingMethod.invoke(entityPlayer);
      } catch (Exception e) {
         e.printStackTrace();
         return false;
      }
   }
}
