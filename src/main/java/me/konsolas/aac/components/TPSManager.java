package me.konsolas.aac.components;

import java.util.HashSet;
import java.util.Set;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.util.TPS;
import org.bukkit.Bukkit;

public class TPSManager {
   private final AAC plugin;
   private final Set<HackType> managedChecks = new HashSet<>();

   public TPSManager(AAC plugin) {
      this.plugin = plugin;

      for (HackType hackType : HackType.values()) {
         if (this.plugin.getConfig().getBoolean(hackType.getName() + ".enabled")) {
            this.managedChecks.add(hackType);
         }
      }

      Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new LagCompensationTask(), 20L, 13L);
   }

   private final class LagCompensationTask implements Runnable {
      @Override
      public void run() {
         double tps = TPS.getTps();
         if (tps > 18.5) {
            for (HackType hackType : TPSManager.this.managedChecks) {
               TPSManager.this.plugin.checkManager.enableCheck(hackType, true);
            }
         } else {
            TPSManager.this.plugin.logger.log("(TPSManager) TPS dropped to " + tps);
            if (tps < 17.5) {
               TPSManager.this.plugin.checkManager.disableCheck(HackType.BADPACKETS, true);
            }

            if (tps < 17.0) {
               TPSManager.this.plugin.checkManager.disableCheck(HackType.FIGHTSPEED, true);
               TPSManager.this.plugin.checkManager.disableCheck(HackType.REACH, true);
               TPSManager.this.plugin.checkManager.disableCheck(HackType.ANGLE, true);
            } else if (tps < 16.0) {
               TPSManager.this.plugin.checkManager.disableCheck(HackType.NORMALMOVEMENTS, true);
            } else if (tps < 13.0) {
               TPSManager.this.plugin.logger.log("(TPSManager) TPS is critical");
               TPSManager.this.plugin.checkManager.disableCheck(HackType.FLY, true);
               TPSManager.this.plugin.checkManager.disableCheck(HackType.GLIDE, true);
            } else if (tps < 10.0) {
               TPSManager.this.plugin.checkManager.disableCheck(HackType.FORCEFIELD, true);
               TPSManager.this.plugin.checkManager.disableCheck(HackType.SPEED, true);
            }
         }
      }
   }
}
