package me.konsolas.aac;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.DamageListener;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.util.ground.GroundUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class CheckManager implements Listener {
   private final Map<HackType, Detector> checks = new HashMap<>();
   private final List<HackType> disabledChecks = new ArrayList<>();
   private final Set<UUID> bypassedPlayers = new HashSet<>();
   private final Map<UUID, Long> bypassRefreshTimes = new HashMap<>();
   private final AAC plugin;
   private long currentTick = 0L;

   public CheckManager(AAC plugin) {
      this.plugin = plugin;

      for (HackType hackType : HackType.values()) {
         this.checks.put(hackType, null);
      }

      Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new TickTask(this), 1L, 1L);
   }

   public boolean enableCheck(HackType hackType, boolean respectDisabled) {
      if (this.checks.get(hackType) != null) {
         return false;
      }

      if (respectDisabled) {
         if (this.disabledChecks.contains(hackType)) {
            return false;
         }
      } else {
         this.disabledChecks.remove(hackType);
      }

      Class<?> detectorClass;
      try {
         detectorClass = Class.forName("me.konsolas.aac.detectors." + hackType);
      } catch (ClassNotFoundException ex) {
         this.plugin.logger.log("Failed to initialize " + hackType.getName() + " (class not found)");
         return false;
      }

      Constructor<?> constructor = null;
      for (Constructor<?> candidate : detectorClass.getDeclaredConstructors()) {
         constructor = candidate;
         if (constructor.getParameterTypes().length == 1) {
            break;
         }
      }

      if (constructor == null) {
         throw new RuntimeException("Could not get valid constuctor");
      }

      Detector detector;
      try {
         constructor.setAccessible(true);
         detector = (Detector) constructor.newInstance(this.plugin);
      } catch (Exception ex) {
         this.plugin.logger.log("Failed to initialize " + hackType.getName() + " (instance creation failed)");
         ex.printStackTrace();
         return false;
      }

      this.checks.put(hackType, detector);
      Bukkit.getServer().getPluginManager().registerEvents(detector, this.plugin);
      this.plugin.logger.log("(CheckManager) Enabled check " + hackType);
      return true;
   }

   public boolean disableCheck(HackType hackType, boolean temporary) {
      if (!this.isCheckEnabled(hackType)) {
         return false;
      }

      if (!temporary) {
         this.disabledChecks.add(hackType);
      }

      Detector detector = this.checks.get(hackType);
      detector.destroy();
      HandlerList.unregisterAll(detector);
      this.checks.put(hackType, null);
      this.plugin.logger.log("(CheckManager) Disabled check " + hackType);
      return true;
   }

   public void disableAllChecks() {
      for (HackType hackType : HackType.values()) {
         if (this.isCheckEnabled(hackType)) {
            this.plugin.getLogger().info("(CheckManager) Disabling check " + hackType);
            this.disableCheck(hackType, false);
         } else {
            this.plugin.getLogger().info("(CheckManager) Check " + hackType + " is not enabled");
         }
      }
   }

   public void enableAllChecks() {
      for (HackType hackType : HackType.values()) {
         this.enableCheck(hackType, true);
      }
   }

   public Detector getCheck(HackType hackType) {
      return this.checks.get(hackType);
   }

   public boolean isCheckEnabled(HackType hackType) {
      return this.checks.get(hackType) != null;
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onPlayerKick(PlayerKickEvent event) {
      for (HackType hackType : HackType.values()) {
         if (this.isCheckEnabled(hackType)) {
            this.getCheck(hackType).onPlayerKick(event);
         }
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onPlayerJoin(PlayerJoinEvent event) {
      for (HackType hackType : HackType.values()) {
         if (this.isCheckEnabled(hackType)) {
            this.getCheck(hackType).onPlayerJoin(event);
         }
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onPlayerQuit(PlayerQuitEvent event) {
      for (HackType hackType : HackType.values()) {
         if (this.isCheckEnabled(hackType)) {
            this.getCheck(hackType).onPlayerQuit(event);
         }
      }
   }

   @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
   public void onPlayerMove(PlayerMoveEvent event) {
      boolean bypassed = this.isBypassed(event.getPlayer());
      boolean fromOnGround = GroundUtil.isOnGround(event.getFrom());
      boolean toOnGround = GroundUtil.isOnGround(event.getTo());
      this.plugin.playerStateTracker.updateGroundState(event, fromOnGround, toOnGround);

      for (HackType hackType : HackType.values()) {
         if (this.isCheckEnabled(hackType)) {
            Detector detector = this.getCheck(hackType);
            if (detector instanceof MoveListener) {
               MoveListener listener = (MoveListener) detector;
               if (listener.shouldProcessMove(event) && !bypassed) {
                  listener.onPlayerMove(event, fromOnGround, toOnGround);
               }
            }
         }
      }

      if (this.plugin.setbackManager.shouldProcessMove(event) && !bypassed) {
         this.plugin.setbackManager.onPlayerMove(event, fromOnGround, toOnGround);
      }
   }

   @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
   public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
      boolean bypassed = event.getDamager().hasPermission("AAC.bypass") || event.getEntity().hasPermission("AAC.bypass");

      for (HackType hackType : HackType.values()) {
         if (this.isCheckEnabled(hackType)) {
            Detector detector = this.getCheck(hackType);
            if (detector instanceof DamageListener) {
               DamageListener listener = (DamageListener) detector;
               if (listener.shouldProcessDamage(event) && !bypassed) {
                  listener.onEntityDamageByEntity(event);
               }
            }
         }
      }
   }

   public boolean isBypassed(Player player) {
      UUID playerId = player.getUniqueId();
      Long nextRefresh = this.bypassRefreshTimes.get(playerId);
      if (nextRefresh == null) {
         this.bypassRefreshTimes.put(playerId, 0L);
         nextRefresh = 0L;
      }

      if (System.currentTimeMillis() < nextRefresh) {
         return this.bypassedPlayers.contains(playerId);
      }

      boolean bypassed = player.hasPermission("AAC.bypass");
      if (bypassed) {
         this.bypassedPlayers.add(playerId);
      } else {
         this.bypassedPlayers.remove(playerId);
      }

      this.bypassRefreshTimes.put(playerId, System.currentTimeMillis() + AAC.random.nextInt(20000) + 20000L);
      return bypassed;
   }

   public void clearBypassCache() {
      this.bypassRefreshTimes.clear();
      this.bypassedPlayers.clear();
   }

   private static final class TickTask implements Runnable {
      private final CheckManager checkManager;

      private TickTask(CheckManager checkManager) {
         this.checkManager = checkManager;
      }

      @Override
      public void run() {
         this.checkManager.currentTick++;

         for (HackType hackType : HackType.values()) {
            if (this.checkManager.isCheckEnabled(hackType)) {
               this.checkManager.getCheck(hackType).updateTick(this.checkManager.currentTick);
            }
         }
      }
   }
}
