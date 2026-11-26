package me.konsolas.aac.detectors.combat;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.DamageListener;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.heuristics.combat.AccuracyHeuristic;
import me.konsolas.aac.heuristics.combat.AimbotHeuristic;
import me.konsolas.aac.heuristics.combat.ReachHeuristic;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayClientUseEntity;
import me.konsolas.aac.util.CombatDecoyPair;
import me.konsolas.aac.util.DecoyResultCallback;
import me.konsolas.aac.util.EntityTargetCategories;
import org.bukkit.Bukkit;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public final class KillauraCombined extends Detector implements DamageListener {
   private int npcCheckChance = 100;
   private int npcCheckDelayTicks = 8;
   private double minimumCheckDistance = 2.7;
   private int npcViolationMultiplier = 6;
   private int combatSuspensionTicks = 12;
   private boolean randomNpcType = true;
   private final Map<UUID, CombatDecoyPair> activeNpcChecks = new HashMap<>();
   private final Set<UUID> suspendedCombatPlayers = new HashSet<>();
   private final AimbotHeuristic aimbotHeuristic;
   private final ReachHeuristic reachHeuristic;
   private final AccuracyHeuristic accuracyHeuristic;
   private int aimbotThreshold = 80;
   private int reachThreshold = 80;
   private int accuracyThreshold = 80;

   public KillauraCombined(AAC plugin) {
      super(plugin);
      this.npcCheckChance = this.plugin.getConfig().getInt("killaura.npc.check_chance", this.npcCheckChance);
      this.npcCheckDelayTicks = this.plugin.getConfig().getInt("killaura.npc.check_delay", this.npcCheckDelayTicks);
      this.minimumCheckDistance = this.plugin.getConfig().getDouble("killaura.npc.min_dist", this.minimumCheckDistance);
      this.npcViolationMultiplier = this.plugin.getConfig().getInt("killaura.npc.npc_multiplier", this.npcViolationMultiplier);
      this.combatSuspensionTicks = this.plugin.getConfig().getInt("killaura.npc.suspended_combat_time", this.combatSuspensionTicks);
      this.randomNpcType = this.plugin.getConfig().getBoolean("killaura.random_type", this.randomNpcType);
      this.aimbotThreshold = this.plugin.getConfig().getInt("killaura.aimbot", this.aimbotThreshold);
      this.reachThreshold = this.plugin.getConfig().getInt("killaura.reach", this.reachThreshold);
      this.accuracyThreshold = this.plugin.getConfig().getInt("killaura.accuracy", this.accuracyThreshold);
      this.scheduledTaskIds.add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new KillAuraViolationDecayTask(), 100L, 60L));
      CombatDecoyPair.loadConfig(this.plugin);
      KillAuraPacketListener listener = new KillAuraPacketListener(this.plugin, WrapperPlayClientUseEntity.TYPE);
      this.packetListeners.add(listener);
      ProtocolLibrary.getProtocolManager().addPacketListener(listener);
      this.aimbotHeuristic = new AimbotHeuristic(this.plugin);
      this.reachHeuristic = new ReachHeuristic(this.plugin);
      this.accuracyHeuristic = new AccuracyHeuristic(this.plugin);
      Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new KillAuraHeuristicScanTask(), 31L, 29L);
   }

   @Override
   public boolean shouldProcessDamage(EntityDamageByEntityEvent event) {
      return event.getDamager().getType() == EntityType.PLAYER
         && EntityTargetCategories.isKillauraTarget(event.getEntity().getType())
         && !this.activeNpcChecks.containsKey(event.getDamager().getUniqueId())
         && !(event.getDamager().getLocation().distance(event.getEntity().getLocation()) < this.minimumCheckDistance);
   }

   @Override
   public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
      if (AAC.random.nextInt(100) < this.npcCheckChance) {
         Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new StartKillAuraDecoyTask(event), this.npcCheckDelayTicks);
      }
   }

   private EntityType chooseRandomNpcType() {
      switch (AAC.random.nextInt(6)) {
         case 0:
            return EntityType.PLAYER;
         case 1:
            return EntityType.VILLAGER;
         case 2:
            return EntityType.ZOMBIE;
         case 3:
            return EntityType.SKELETON;
         case 4:
            return EntityType.PIG_ZOMBIE;
         case 5:
            return EntityType.WITCH;
         default:
            throw new AssertionError();
      }
   }

   @Override
   public void onPlayerQuit(PlayerQuitEvent event) {
      super.onPlayerQuit(event);
      UUID playerId = event.getPlayer().getUniqueId();
      if (this.activeNpcChecks.containsKey(playerId)) {
         this.activeNpcChecks.get(playerId).destroy();
         this.activeNpcChecks.remove(playerId);
      }
   }

   @Override
   public void onPlayerKick(PlayerKickEvent event) {
      super.onPlayerKick(event);
      UUID playerId = event.getPlayer().getUniqueId();
      if (this.activeNpcChecks.containsKey(playerId)) {
         this.activeNpcChecks.get(playerId).destroy();
         this.activeNpcChecks.remove(playerId);
      }
   }

   @Override
   public void destroy() {
      super.destroy();
      this.aimbotHeuristic.destroy();
   }

   private final class KillAuraViolationDecayTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            KillauraCombined.this.decreaseViolationLevel(player.getUniqueId(), 1);
         }
      }
   }

   private final class KillAuraPacketListener extends PacketAdapter {
      private KillAuraPacketListener(Plugin plugin, PacketType... packetTypes) {
         super(plugin, packetTypes);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         if (event.getPacketType() == WrapperPlayClientUseEntity.TYPE
            && KillauraCombined.this.suspendedCombatPlayers.contains(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
         }
      }
   }

   private final class KillAuraHeuristicScanTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            if (!KillauraCombined.this.plugin.checkManager.isBypassed(player)) {
               int aimbotProbability = KillauraCombined.this.aimbotHeuristic.getProbability(player);
               if (aimbotProbability > KillauraCombined.this.aimbotThreshold) {
                  KillauraCombined.this.recordViolation(
                     player.getUniqueId(),
                     aimbotProbability / 5 + 2,
                     HackType.KILLAURA,
                     player.getName() + " failed KillauraCombined: (AimbotHeuristic) Chance of hacking = " + aimbotProbability
                  );
               }

               int reachProbability = KillauraCombined.this.reachHeuristic.getProbability(player);
               if (reachProbability > KillauraCombined.this.reachThreshold) {
                  KillauraCombined.this.recordViolation(
                     player.getUniqueId(),
                     reachProbability / 5 + 2,
                     HackType.KILLAURA,
                     player.getName() + " failed KillauraCombined: (ReachHeuristic) Chance of hacking = " + reachProbability
                  );
               }

               int accuracyProbability = KillauraCombined.this.accuracyHeuristic.getProbability(player);
               if (accuracyProbability > KillauraCombined.this.accuracyThreshold) {
                  KillauraCombined.this.recordViolation(
                     player.getUniqueId(),
                     accuracyProbability / 5 + 2,
                     HackType.KILLAURA,
                     player.getName() + " failed KillauraCombined: (AccuracyHeuristic) Chance of hacking = " + accuracyProbability
                  );
               }
            }
         }
      }
   }

   private final class StartKillAuraDecoyTask implements Runnable {
      private final EntityDamageByEntityEvent damageEvent;

      private StartKillAuraDecoyTask(EntityDamageByEntityEvent damageEvent) {
         this.damageEvent = damageEvent;
      }

      @Override
      public void run() {
         Player attacker = (Player)this.damageEvent.getDamager();
         if (attacker.isOnline()) {
            CombatDecoyPair decoys = new CombatDecoyPair(
               KillauraCombined.this.plugin, attacker, this.damageEvent.getEntity(), new KillAuraDecoyCallback(attacker)
            );
            KillauraCombined.this.activeNpcChecks.put(attacker.getUniqueId(), decoys);
            if (KillauraCombined.this.randomNpcType) {
               decoys.spawn(KillauraCombined.this.chooseRandomNpcType());
            } else if (EntityTargetCategories.isPrimaryCombatTarget(this.damageEvent.getEntity().getType())) {
               decoys.spawn(this.damageEvent.getEntity().getType());
            } else {
               decoys.spawn(EntityType.PLAYER);
            }
         }
      }
   }

   private final class KillAuraDecoyCallback implements DecoyResultCallback {
      private final Player attacker;

      private KillAuraDecoyCallback(Player attacker) {
         this.attacker = attacker;
      }

      @Override
      public void onDecoyResult(int decoyHits, int targetHits) {
         UUID attackerId = this.attacker.getUniqueId();
         if (targetHits > 0) {
            KillauraCombined.this.recordViolation(
               attackerId,
               KillauraCombined.this.npcViolationMultiplier,
               HackType.KILLAURA,
               this.attacker.getName() + " failed Killaura: attacked through another player"
            );
            KillauraCombined.this.suspendedCombatPlayers.add(attackerId);
            Bukkit.getServer()
               .getScheduler()
               .scheduleSyncDelayedTask(
                  KillauraCombined.this.plugin, new ExpireKillAuraCooldownTask(attackerId), KillauraCombined.this.combatSuspensionTicks
               );
         } else {
            KillauraCombined.this.decreaseViolationLevel(attackerId, 1);
         }

         KillauraCombined.this.activeNpcChecks.remove(attackerId);
      }
   }

   private final class ExpireKillAuraCooldownTask implements Runnable {
      private final UUID playerId;

      private ExpireKillAuraCooldownTask(UUID playerId) {
         this.playerId = playerId;
      }

      @Override
      public void run() {
         KillauraCombined.this.suspendedCombatPlayers.remove(this.playerId);
      }
   }
}
