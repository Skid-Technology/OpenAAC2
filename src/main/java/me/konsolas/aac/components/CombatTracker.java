package me.konsolas.aac.components;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import me.konsolas.aac.AAC;
import net.jodah.expiringmap.ExpirationPolicy;
import net.jodah.expiringmap.ExpiringMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class CombatTracker implements Listener {
   private int combatDurationTicks = 50;
   private boolean punishCombatLoggers = true;
   private final ExpiringMap<UUID, UUID> combatPartners;
   private final List<UUID> punishedLoggers = new ArrayList<>();
   private final ExpiringMap<UUID, Boolean> recentDamage;
   private final Map<UUID, DamageCause> lastDamageCauses = new HashMap<>();
   private final JavaPlugin plugin;

   public CombatTracker(JavaPlugin plugin) {
      this.plugin = plugin;
      this.combatDurationTicks = this.plugin.getConfig().getInt("combat_time", this.combatDurationTicks);
      this.punishCombatLoggers = this.plugin.getConfig().getBoolean("kill_loggers", this.punishCombatLoggers);
      this.combatPartners = ExpiringMap.builder()
         .expirationPolicy(ExpirationPolicy.CREATED)
         .expiration(this.combatDurationTicks * 50L, TimeUnit.MILLISECONDS)
         .build();
      this.recentDamage = ExpiringMap.builder()
         .expirationPolicy(ExpirationPolicy.CREATED)
         .expiration(3000L, TimeUnit.MILLISECONDS)
         .build();
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
      if (event.getDamager().getType() == EntityType.PLAYER) {
         this.combatPartners.put(event.getDamager().getUniqueId(), event.getEntity().getUniqueId());
         this.combatPartners.resetExpiration(event.getDamager().getUniqueId());
      }

      if (event.getEntity().getType() == EntityType.PLAYER) {
         this.combatPartners.put(event.getEntity().getUniqueId(), event.getDamager().getUniqueId());
         this.combatPartners.resetExpiration(event.getEntity().getUniqueId());
      }
   }

   @EventHandler
   public synchronized void onEntityDamage(EntityDamageEvent event) {
      if (event.getEntity().getType() == EntityType.PLAYER) {
         this.recentDamage.put(event.getEntity().getUniqueId(), true);
         this.recentDamage.resetExpiration(event.getEntity().getUniqueId());
         this.lastDamageCauses.put(event.getEntity().getUniqueId(), event.getCause());
      }
   }

   public boolean isInCombat(Player player) {
      return this.combatPartners.containsKey(player.getUniqueId());
   }

   public synchronized boolean wasRecentlyDamaged(Player player) {
      return this.recentDamage.containsKey(player.getUniqueId());
   }

   public synchronized DamageCause getLastDamageCause(Player player) {
      return this.lastDamageCauses.get(player.getUniqueId());
   }

   @EventHandler
   public void onPlayerQuit(PlayerQuitEvent event) {
      if (this.punishCombatLoggers && this.combatPartners.containsKey(event.getPlayer().getUniqueId())) {
         Bukkit.broadcastMessage(
            AAC.messagePrefix + ((AAC) this.plugin).messages.getMessage("logging_broadcast").replace("{player}", event.getPlayer().getName())
         );
         event.getPlayer().setHealth(0.0);
         this.punishedLoggers.add(event.getPlayer().getUniqueId());
         this.combatPartners.remove(event.getPlayer().getUniqueId());
      }
   }

   @EventHandler
   public void onPlayerJoin(PlayerJoinEvent event) {
      if (this.punishCombatLoggers && this.punishedLoggers.contains(event.getPlayer().getUniqueId())) {
         event.getPlayer().sendMessage(AAC.messagePrefix + ((AAC) this.plugin).messages.getMessage("killed_for_logging"));
      }

      this.punishedLoggers.remove(event.getPlayer().getUniqueId());
   }
}
