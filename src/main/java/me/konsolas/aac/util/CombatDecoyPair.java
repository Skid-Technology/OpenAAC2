package me.konsolas.aac.util;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.events.PacketListener;
import com.comphenix.protocol.wrappers.EnumWrappers.EntityUseAction;
import com.comphenix.protocol.wrappers.EnumWrappers.NativeGameMode;
import com.comphenix.protocol.wrappers.EnumWrappers.PlayerInfoAction;
import com.comphenix.protocol.wrappers.PlayerInfoData;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.comphenix.protocol.wrappers.WrappedDataWatcher;
import com.comphenix.protocol.wrappers.WrappedDataWatcher.Registry;
import com.comphenix.protocol.wrappers.WrappedDataWatcher.WrappedDataWatcherObject;
import com.comphenix.protocol.wrappers.WrappedGameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import me.konsolas.aac.AAC;
import me.konsolas.aac.detectors.combat.Angle;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayClientUseEntity;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerEntityDestroy;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerEntityTeleport;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerNamedEntitySpawn;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerPlayerInfo;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerSpawnEntityLiving;
import me.konsolas.aac.util.general.NumberUtil;
import me.konsolas.aac.util.general.RandomPlayerNameGenerator;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public class CombatDecoyPair {
   private static int ticksSpawned = 5;
   private static double maxDiff = 0.1;
   private static double maxReach = 5.0;
   private static int percentDistance = 80;
   private static double minDist = 2.7;
   private static int listenDelay = 2;
   private PlayerIdentity leftIdentity;
   private PlayerIdentity rightIdentity;
   private boolean callbackNotified = false;
   private final UUID playerId;
   private final Entity target;
   private final AAC plugin;
   private final DecoyResultCallback callback;
   private final PacketListener packetListener;
   private int decoyHits = 0;
   private int targetHits = 0;
   private BukkitTask tickTask;
   private int registerListenerTaskId;
   private int ticksElapsed;
   private int leftEntityId;
   private int rightEntityId;

   public CombatDecoyPair(AAC plugin, Player player, Entity target, DecoyResultCallback callback) {
      this.callback = callback;
      this.plugin = plugin;
      this.playerId = player.getUniqueId();
      this.target = target;
      this.packetListener = new DecoyUseEntityListener(plugin, WrapperPlayClientUseEntity.TYPE);
   }

   public static void loadConfig(AAC plugin) {
      ticksSpawned = plugin.getConfig().getInt("killaura.npc.ticks_spawned", ticksSpawned);
      maxDiff = plugin.getConfig().getDouble("killaura.npc.max_diff", maxDiff);
      maxReach = plugin.getConfig().getDouble("killaura.npc.max_reach", maxReach);
      percentDistance = plugin.getConfig().getInt("killaura.npc.percent_distance", percentDistance);
      minDist = plugin.getConfig().getDouble("killaura.npc.min_dist", minDist);
      listenDelay = plugin.getConfig().getInt("killaura.npc.listen_delay", listenDelay);
   }

   public void spawn(EntityType entityType) {
      if (entityType == EntityType.PLAYER) {
         this.spawnPlayerDecoys();
      } else {
         this.spawnMobDecoys(entityType);
      }
   }

   private void spawnPlayerDecoys() {
      Player player = this.getPlayer();
      if (player != null) {
         this.leftIdentity = PlayerIdentityPool.getInstance().createRandomIdentity();
         Vector leftPos = this.calculateDecoyPosition(
            player.getLocation().toVector(),
            this.getTarget().getLocation().toVector(),
            percentDistance,
            DecoySide.LEFT
         );
         leftPos.setY(leftPos.getY() + 0.15);
         WrapperPlayServerNamedEntitySpawn leftSpawn = this.createPlayerSpawnPacket(leftPos, true, this.leftIdentity);
         this.createPlayerInfoPacket(PlayerInfoAction.ADD_PLAYER, false, this.leftIdentity).sendPacket(player);
         leftSpawn.sendPacket(player);
         this.leftEntityId = leftSpawn.getEntityID();
         this.createPlayerInfoPacket(PlayerInfoAction.REMOVE_PLAYER, false, this.leftIdentity).sendPacket(player);

         this.rightIdentity = PlayerIdentityPool.getInstance().createRandomIdentity();
         Vector rightPos = this.calculateDecoyPosition(
            player.getLocation().toVector(),
            this.getTarget().getLocation().toVector(),
            percentDistance,
            DecoySide.RIGHT
         );
         rightPos.setY(rightPos.getY() + 0.15);
         WrapperPlayServerNamedEntitySpawn rightSpawn = this.createPlayerSpawnPacket(rightPos, true, this.rightIdentity);
         this.createPlayerInfoPacket(PlayerInfoAction.ADD_PLAYER, false, this.rightIdentity).sendPacket(player);
         rightSpawn.sendPacket(player);
         this.rightEntityId = rightSpawn.getEntityID();
         this.createPlayerInfoPacket(PlayerInfoAction.REMOVE_PLAYER, false, this.rightIdentity).sendPacket(player);

         this.registerListenerTaskId = Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new RegisterListenerTask(), listenDelay);
         this.scheduleNextTick();
      }
   }

   private void spawnMobDecoys(EntityType entityType) {
      Player player = this.getPlayer();
      if (player != null) {
         Vector leftPos = this.calculateDecoyPosition(
            player.getLocation().toVector(),
            this.getTarget().getLocation().toVector(),
            percentDistance,
            DecoySide.LEFT
         );
         leftPos.setY(leftPos.getY() + 0.15);
         WrapperPlayServerSpawnEntityLiving leftSpawn = new WrapperPlayServerSpawnEntityLiving();
         leftSpawn.setType(entityType);
         leftSpawn.setEntityID(this.generateEntityId(player));
         leftSpawn.setX(leftPos.getX());
         leftSpawn.setY(leftPos.getY());
         leftSpawn.setZ(leftPos.getZ());
         WrappedDataWatcher leftWatcher = new WrappedDataWatcher();
         leftWatcher.setObject(new WrappedDataWatcherObject(0, Registry.get(Byte.class)), (byte) 32);
         leftWatcher.setObject(new WrappedDataWatcherObject(7, Registry.get(Float.class)), ThreadLocalRandom.current().nextInt(19) + 1.0F);
         leftSpawn.setMetadata(leftWatcher);
         this.leftEntityId = leftSpawn.getEntityID();
         leftSpawn.sendPacket(player);

         Vector rightPos = this.calculateDecoyPosition(
            player.getLocation().toVector(),
            this.getTarget().getLocation().toVector(),
            percentDistance,
            DecoySide.RIGHT
         );
         rightPos.setY(rightPos.getY() + 0.15);
         WrapperPlayServerSpawnEntityLiving rightSpawn = new WrapperPlayServerSpawnEntityLiving();
         rightSpawn.setType(entityType);
         rightSpawn.setEntityID(this.generateEntityId(player));
         rightSpawn.setX(rightPos.getX());
         rightSpawn.setY(rightPos.getY());
         rightSpawn.setZ(rightPos.getZ());
         WrappedDataWatcher rightWatcher = new WrappedDataWatcher();
         rightWatcher.setObject(new WrappedDataWatcherObject(0, Registry.get(Byte.class)), (byte) 32);
         rightWatcher.setObject(new WrappedDataWatcherObject(7, Registry.get(Float.class)), ThreadLocalRandom.current().nextInt(19) + 1.0F);
         rightSpawn.setMetadata(rightWatcher);
         this.rightEntityId = rightSpawn.getEntityID();
         rightSpawn.sendPacket(player);

         this.registerListenerTaskId = Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new RegisterListenerTask(), listenDelay);
         this.scheduleNextTick();
      }
   }

   private void updatePositions() {
      Player player = this.getPlayer();
      Entity targetEntity = this.getTarget();
      if (player != null && targetEntity != null) {
         try {
            if (player.getLocation().distance(targetEntity.getLocation()) < minDist) {
               this.destroy();
            }
         } catch (IllegalArgumentException e) {
            this.destroy();
         }

         WrapperPlayServerEntityTeleport leftTeleport = new WrapperPlayServerEntityTeleport();
         leftTeleport.setPitch(AAC.random.nextFloat() * 80.0F);
         leftTeleport.setYaw(AAC.random.nextFloat() * 359.0F);
         Vector leftPos = this.calculateDecoyPosition(
            player.getLocation().toVector(),
            targetEntity.getLocation().toVector(),
            percentDistance,
            DecoySide.LEFT
         );
         leftTeleport.setX(leftPos.getX());
         leftTeleport.setY(leftPos.getY() + 0.1);
         leftTeleport.setZ(leftPos.getZ());
         leftTeleport.setEntityID(this.leftEntityId);
         leftTeleport.sendPacket(player);

         WrapperPlayServerEntityTeleport rightTeleport = new WrapperPlayServerEntityTeleport();
         rightTeleport.setPitch(AAC.random.nextFloat() * 80.0F);
         rightTeleport.setYaw(AAC.random.nextFloat() * 359.0F);
         Vector rightPos = this.calculateDecoyPosition(
            player.getLocation().toVector(),
            targetEntity.getLocation().toVector(),
            percentDistance,
            DecoySide.RIGHT
         );
         rightTeleport.setX(rightPos.getX());
         rightTeleport.setY(rightPos.getY() + 0.1);
         rightTeleport.setZ(rightPos.getZ());
         rightTeleport.setEntityID(this.rightEntityId);
         rightTeleport.sendPacket(player);
      }
   }

   private void scheduleNextTick() {
      this.tickTask = Bukkit.getScheduler().runTaskLaterAsynchronously(this.plugin, new DecoyTickTask(), 1L);
   }

   private Vector calculateDecoyPosition(Vector playerPos, Vector targetPos, double distancePercent, DecoySide side) {
      Vector direction = targetPos.clone().subtract(playerPos);
      double distance = direction.length();
      direction = direction.normalize().multiply(distance * (distancePercent / 100.0));
      Vector midpoint = playerPos.clone().add(direction);
      Vector perpendicular = playerPos.clone().subtract(targetPos);
      Vector original = perpendicular.clone();
      if (side == DecoySide.LEFT) {
         perpendicular.setX(-original.getZ());
         perpendicular.setZ(original.getX());
      } else {
         perpendicular.setZ(-original.getX());
         perpendicular.setX(original.getZ());
      }

      perpendicular.normalize();
      return midpoint.add(perpendicular.multiply(0.3));
   }

   public void destroy() {
      Player player = this.getPlayer();
      if (player == null) {
         this.tickTask.cancel();
         Bukkit.getServer().getScheduler().cancelTask(this.registerListenerTaskId);
         ProtocolLibrary.getProtocolManager().removePacketListener(this.packetListener);
         this.finishCallback();
      } else {
         this.createDestroyPacket(this.leftEntityId).sendPacket(player);
         this.createDestroyPacket(this.rightEntityId).sendPacket(player);
         this.tickTask.cancel();
         Bukkit.getServer().getScheduler().cancelTask(this.registerListenerTaskId);
         ProtocolLibrary.getProtocolManager().removePacketListener(this.packetListener);
         this.finishCallback();
      }
   }

   private void finishCallback() {
      if (!this.callbackNotified) {
         this.callback.onDecoyResult(this.decoyHits, this.targetHits);
         this.callbackNotified = true;
      }
   }

   private WrapperPlayServerNamedEntitySpawn createPlayerSpawnPacket(Vector position, boolean invisible, PlayerIdentity identity) {
      int entityId = this.generateEntityId(this.getPlayer());
      WrapperPlayServerNamedEntitySpawn packet = new WrapperPlayServerNamedEntitySpawn();
      packet.setEntityID(entityId);
      packet.setPosition(position);
      packet.setPlayerUUID(identity.getUniqueId());
      packet.setYaw(AAC.random.nextInt() % 360);
      packet.setPitch(AAC.random.nextInt() % 100 - 50.0F);
      WrappedDataWatcher watcher = new WrappedDataWatcher();
      watcher.setObject(new WrappedDataWatcherObject(0, Registry.get(Byte.class)), (byte) (invisible ? 32 : 0));
      watcher.setObject(new WrappedDataWatcherObject(7, Registry.get(Float.class)), ThreadLocalRandom.current().nextInt(19) + 1.0F);
      packet.setMetadata(watcher);
      return packet;
   }

   private WrapperPlayServerPlayerInfo createPlayerInfoPacket(PlayerInfoAction action, boolean useIdentityName, PlayerIdentity identity) {
      WrapperPlayServerPlayerInfo packet = new WrapperPlayServerPlayerInfo();
      packet.setAction(action);
      WrappedGameProfile profile = new WrappedGameProfile(
         identity.getUniqueId(),
         useIdentityName ? identity.getName() : RandomPlayerNameGenerator.generateName()
      );
      PlayerInfoData data = new PlayerInfoData(
         profile,
         1,
         NativeGameMode.SURVIVAL,
         WrappedChatComponent.fromText(useIdentityName ? identity.getName() : RandomPlayerNameGenerator.generateName())
      );
      List<PlayerInfoData> entries = new ArrayList<>();
      entries.add(data);
      packet.setData(entries);
      return packet;
   }

   private WrapperPlayServerEntityDestroy createDestroyPacket(int entityId) {
      WrapperPlayServerEntityDestroy packet = new WrapperPlayServerEntityDestroy();
      packet.setEntityIds(new int[]{entityId});
      return packet;
   }

   private int generateEntityId(Player player) {
      return player.getEntityId() + 1073741823 + AAC.random.nextInt(100000);
   }

   private Player getPlayer() {
      return Bukkit.getPlayer(this.playerId);
   }

   private Entity getTarget() {
      return this.target;
   }

   private enum DecoySide {
      LEFT,
      RIGHT
   }

   private final class DecoyUseEntityListener extends PacketAdapter {
      private DecoyUseEntityListener(Plugin plugin, PacketType... types) {
         super(plugin, types);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         try {
            if (event.getPacketType() == WrapperPlayClientUseEntity.TYPE) {
               WrapperPlayClientUseEntity packet = new WrapperPlayClientUseEntity(event.getPacket());
               Player player = CombatDecoyPair.this.getPlayer();
               if (packet.getAction() == EntityUseAction.ATTACK && event.getPlayer().getUniqueId().equals(player.getUniqueId())) {
                  int targetId = packet.getTargetID();
                  Entity targetEntity = CombatDecoyPair.this.getTarget();
                  if (targetId == CombatDecoyPair.this.leftEntityId || targetId == CombatDecoyPair.this.rightEntityId) {
                     CombatDecoyPair.this.decoyHits++;
                     double dotProduct = Angle.getLookDotProduct(player.getLocation(), targetEntity.getLocation());

                     try {
                        if (NumberUtil.approximatelyEqual(dotProduct, 1.0, maxDiff)
                           && player.getLocation().add(0.0, 1.0, 0.0).distance(targetEntity.getLocation()) < maxReach) {
                           packet.setTargetID(targetEntity.getEntityId());
                        } else {
                           event.setCancelled(true);
                        }
                     } catch (IllegalArgumentException e) {
                        CombatDecoyPair.this.destroy();
                     }
                  } else if (targetId == targetEntity.getEntityId()) {
                     CombatDecoyPair.this.targetHits++;
                     event.setCancelled(true);
                  }
               }
            }
         } catch (NullPointerException e) {
            CombatDecoyPair.this.destroy();
         }
      }
   }

   private final class RegisterListenerTask implements Runnable {
      @Override
      public void run() {
         ProtocolLibrary.getProtocolManager().addPacketListener(CombatDecoyPair.this.packetListener);
      }
   }

   private final class DecoyTickTask implements Runnable {
      @Override
      public void run() {
         CombatDecoyPair.this.updatePositions();
         CombatDecoyPair.this.ticksElapsed++;
         if (CombatDecoyPair.this.ticksElapsed < ticksSpawned) {
            CombatDecoyPair.this.scheduleNextTick();
         } else {
            CombatDecoyPair.this.destroy();
         }
      }
   }
}
