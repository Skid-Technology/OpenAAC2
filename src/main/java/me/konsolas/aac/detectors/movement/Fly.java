package me.konsolas.aac.detectors.movement;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.util.general.ElytraUtil;
import me.konsolas.aac.util.ground.GroundUtil;
import net.jodah.expiringmap.ExpirationPolicy;
import net.jodah.expiringmap.ExpiringMap;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class Fly extends Detector implements MoveListener {
   private double maxJumpHeight = 1.4;
   private double slimeJumpAllowance = 60.0;
   private double knockbackAllowance = 3.1;
   private double velocityMultiplier = 1.2;
   private double excessHeightAllowance = 0.8;
   private double naturalDamageAllowance = 2.1;
   private boolean teleportOnViolation = true;
   private final Map<UUID, Double> allowedJumpHeights = new ConcurrentHashMap<>();
   private final Set<UUID> flightExemptions = new HashSet<>();
   private final Set<UUID> slimeBouncingPlayers = new HashSet<>();
   private final ExpiringMap<UUID, Boolean> setbackCooldowns;
   private final Set<UUID> levitatingPlayers = new HashSet<>();

   public Fly(AAC plugin) {
      super(plugin);
      this.maxJumpHeight = this.plugin.getConfig().getDouble("fly.max_jump", this.maxJumpHeight);
      this.slimeJumpAllowance = this.plugin.getConfig().getDouble("fly.slime_allow", this.slimeJumpAllowance);
      this.knockbackAllowance = this.plugin.getConfig().getDouble("fly.knockback_allow", this.knockbackAllowance);
      this.velocityMultiplier = this.plugin.getConfig().getDouble("fly.velocity_multiplier", this.velocityMultiplier);
      this.excessHeightAllowance = this.plugin.getConfig().getDouble("fly.allow", this.excessHeightAllowance);
      this.naturalDamageAllowance = this.plugin.getConfig().getDouble("fly.natural_allow", this.naturalDamageAllowance);
      this.teleportOnViolation = this.plugin.getConfig().getBoolean("fly.teleport", this.teleportOnViolation);
      this.scheduledTaskIds.add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ViolationDecayTask(), 20L, 50L));
      this.setbackCooldowns = ExpiringMap.builder()
         .expiration(300L, TimeUnit.MILLISECONDS)
         .expirationPolicy(ExpirationPolicy.CREATED)
         .build();
   }

   public boolean hasSetbackCooldown(Player player) {
      return this.setbackCooldowns.containsKey(player.getUniqueId());
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      Player player = event.getPlayer();
      return !player.isDead()
         && !this.flightExemptions.contains(player.getUniqueId())
         && !player.getGameMode().equals(GameMode.SPECTATOR)
         && !ElytraUtil.isGliding(player)
         && !player.getAllowFlight()
         && player.getVehicle() == null;
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      Player player = event.getPlayer();
      UUID playerId = player.getUniqueId();
      int jumpAmplifier = -1;
      if (player.hasPotionEffect(PotionEffectType.JUMP)) {
         for (PotionEffect effect : player.getActivePotionEffects()) {
            if (effect.getType().equals(PotionEffectType.JUMP)) {
               jumpAmplifier = effect.getAmplifier();
            }
         }
      }

      if (this.slimeBouncingPlayers.contains(playerId) && fromOnGround) {
         this.slimeBouncingPlayers.remove(playerId);
      }

      if (!this.allowedJumpHeights.containsKey(playerId)) {
         this.allowedJumpHeights.put(playerId, this.maxJumpHeight);
      }

      if (this.plugin.combatTracker.wasRecentlyDamaged(player) && this.allowedJumpHeights.get(playerId) < this.knockbackAllowance) {
         DamageCause lastCause = this.plugin.combatTracker.getLastDamageCause(player);
         if (lastCause == DamageCause.ENTITY_ATTACK || lastCause == DamageCause.PROJECTILE) {
            this.allowedJumpHeights.put(playerId, this.knockbackAllowance);
         } else if (this.allowedJumpHeights.get(playerId) < this.naturalDamageAllowance) {
            this.allowedJumpHeights.put(playerId, this.naturalDamageAllowance);
         }
      }

      if (jumpAmplifier > -1) {
         double boostedJumpHeight = Math.pow(jumpAmplifier + 1 + 4.2, 2.0) / 16.0 + this.maxJumpHeight;
         double currentAllowed = this.allowedJumpHeights.get(playerId);
         this.allowedJumpHeights.put(playerId, boostedJumpHeight > currentAllowed ? boostedJumpHeight : currentAllowed);
      }

      if (GroundUtil.isNearBounceBlock(player)) {
         this.allowedJumpHeights.put(playerId, this.slimeJumpAllowance);
         this.slimeBouncingPlayers.add(playerId);
      }

      if (this.slimeBouncingPlayers.contains(playerId)) {
         if (fromOnGround) {
            this.slimeBouncingPlayers.remove(playerId);
         }

         this.allowedJumpHeights.put(playerId, this.slimeJumpAllowance);
      }

      if (player.hasPotionEffect(PotionEffectType.LEVITATION)) {
         boolean wasLevitating = this.levitatingPlayers.contains(playerId);
         double levitationAllowance = 0.0;

         for (PotionEffect effect : player.getActivePotionEffects()) {
            if (effect.getType().equals(PotionEffectType.LEVITATION)) {
               levitationAllowance = (effect.getAmplifier() + 2) * 0.06;
            }
         }

         this.allowedJumpHeights.put(playerId, wasLevitating ? levitationAllowance : this.maxJumpHeight);
      } else {
         this.levitatingPlayers.remove(playerId);
      }

      double heightAboveGround = event.getTo().getY() - this.plugin.setbackManager.getSafeLocation(player).getY();
      double excessHeight = heightAboveGround - this.allowedJumpHeights.get(playerId);
      if (excessHeight > 0.0) {
         this.plugin
            .logger
            .logPlayerDebug(
               player,
               "(Fly) PlayerMoveEvent from "
                  + event.getFrom().getX()
                  + "x"
                  + event.getFrom().getY()
                  + "y"
                  + event.getFrom().getZ()
                  + "z to "
                  + event.getTo().getX()
                  + "x"
                  + event.getTo().getY()
                  + "y"
                  + event.getTo().getZ()
                  + "z ground[u:"
                  + this.plugin.setbackManager.getSafeLocation(player).getY()
                  + "] height[t:"
                  + this.allowedJumpHeights.get(playerId)
                  + ",r:"
                  + heightAboveGround
                  + "]"
            );
         if (this.recordViolation(playerId, 1, HackType.FLY, player.getName() + " failed Fly: tried to jump too high (" + heightAboveGround + " blocks)")
            && (excessHeight > this.excessHeightAllowance || this.getViolationLevel(player) > 2)
            && this.teleportOnViolation) {
            this.setbackCooldowns.putIfAbsent(playerId, false);
            this.setbackCooldowns.resetExpiration(playerId);
            float fallDistance = player.getFallDistance();
            event.setTo(this.plugin.setbackManager.getSafeLocation(player));
            player.setFallDistance(fallDistance);
         }
      }
   }

   @EventHandler
   public void onPlayerVelocity(PlayerVelocityEvent event) {
      if (!(event.getVelocity().getY() <= 0.0)) {
         Player player = event.getPlayer();
         UUID playerId = player.getUniqueId();
         if (!this.allowedJumpHeights.containsKey(playerId)) {
            this.allowedJumpHeights.put(playerId, this.maxJumpHeight);
         }

         double predictedHeight = this.predictJumpHeight(event.getVelocity().getY());
         double currentHeight = player.getLocation().getY() - this.plugin.setbackManager.getSafeLocation(player).getY();
         if (predictedHeight + currentHeight > this.allowedJumpHeights.get(playerId)) {
            this.allowedJumpHeights.put(playerId, (predictedHeight + currentHeight) * this.velocityMultiplier);
         }

         this.plugin
            .logger
            .logPlayerDebug(
               player,
               "(Fly) PlayerVelocityEvent velocityY[r:"
                  + event.getVelocity().getY()
                  + "] newHeight[u:"
                  + this.allowedJumpHeights.get(playerId)
                  + "]"
            );
      }
   }

   private double predictJumpHeight(double initialVelocityY) {
      double totalHeight = 0.0;
      double verticalSpeed = 0.0;
      int tick = 0;

      do {
         totalHeight += verticalSpeed;
         verticalSpeed = (initialVelocityY + 4.0) * StrictMath.exp(-0.02 * tick) - 4.0;
         tick++;
      } while (verticalSpeed > 0.0);

      return totalHeight;
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onJoin(PlayerJoinEvent event) {
      Player player = event.getPlayer();
      UUID playerId = player.getUniqueId();
      this.violationLevels.put(playerId, 0);
      this.allowedJumpHeights.put(playerId, this.maxJumpHeight);
      Bukkit.getPluginManager().callEvent(new PlayerVelocityEvent(player, player.getVelocity()));
   }

   @Override
   public void destroy() {
      super.destroy();
   }

   public void clearCaches() {
      this.slimeBouncingPlayers.clear();
      this.allowedJumpHeights.clear();
      this.setbackCooldowns.clear();
      this.flightExemptions.clear();
   }

   private class ViolationDecayTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            Fly.this.decreaseViolationLevel(player.getUniqueId(), 1);
         }
      }
   }
}
