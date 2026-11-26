package me.konsolas.aac.util;

import com.comphenix.protocol.wrappers.EnumWrappers.NativeGameMode;
import com.comphenix.protocol.wrappers.EnumWrappers.PlayerInfoAction;
import com.comphenix.protocol.wrappers.PlayerInfoData;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.comphenix.protocol.wrappers.WrappedDataWatcher;
import com.comphenix.protocol.wrappers.WrappedDataWatcher.Registry;
import com.comphenix.protocol.wrappers.WrappedDataWatcher.WrappedDataWatcherObject;
import com.comphenix.protocol.wrappers.WrappedGameProfile;
import com.comphenix.protocol.wrappers.WrappedWatchableObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import me.konsolas.aac.AAC;
import me.konsolas.aac.detectors.combat.Forcefield;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerEntityDestroy;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerEntityEquipment;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerEntityMetadata;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerEntityStatus;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerEntityTeleport;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerNamedEntitySpawn;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerPlayerInfo;
import me.konsolas.aac.util.general.RandomPlayerNameGenerator;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public class ForcefieldDecoyManager {
   private static boolean headPlayerInvisible = false;
   private static boolean useSidePlayers = true;
   private static boolean pastPlayerNames = true;
   private static boolean headTablist = true;
   private static double headPlayerHeight = 4.0;
   private static boolean noHeadPlayerLookingUp = true;
   private static boolean onlinePlayerNames = true;
   private static boolean invisibleOutsidePvp = true;
   private static boolean randomSprint = true;
   private static boolean equipArmour = true;
   private static boolean equipHeldItem = true;
   private static boolean sendDamagedAnimation = true;
   private final AAC plugin;
   private final Forcefield forcefield;
   private final int updateIntervalTicks = 3;
   private final int lifetimeTicks = 600;
   private BukkitTask tickTask;
   private int destroyTaskId;
   private PlayerIdentity headIdentity;
   private PlayerIdentity leftSideIdentity;
   private PlayerIdentity rightSideIdentity;
   private int hitCount;
   private final Map<Integer, Boolean> spawnedDecoys = new HashMap<>();
   private final UUID playerId;
   private boolean hasEquippedGear = false;
   private boolean headInvisibleState = false;
   private int headEntityId = -2147483647;
   private int leftSideEntityId = -2147483647;
   private int rightSideEntityId = -2147483647;
   private int elapsedTicks;
   private boolean usingOnlineName;

   public ForcefieldDecoyManager(AAC plugin, Player player, Forcefield forcefield) {
      this.plugin = plugin;
      this.playerId = player.getUniqueId();
      this.forcefield = forcefield;
      this.usingOnlineName = onlinePlayerNames;
   }

   public static void loadConfig(AAC plugin) {
      headPlayerInvisible = plugin.getConfig().getBoolean("forcefield.head_player_invisible");
      pastPlayerNames = plugin.getConfig().getBoolean("forcefield.past_player_names");
      useSidePlayers = plugin.getConfig().getBoolean("forcefield.use_side_players");
      headPlayerHeight = plugin.getConfig().getDouble("forcefield.head_player_height");
      noHeadPlayerLookingUp = plugin.getConfig().getBoolean("forcefield.no_head_player_looking_up");
      headTablist = plugin.getConfig().getBoolean("forcefield.head_tablist");
      onlinePlayerNames = plugin.getConfig().getBoolean("forcefield.online_player_names");
      invisibleOutsidePvp = plugin.getConfig().getBoolean("forcefield.invisible_outside_pvp");
      randomSprint = plugin.getConfig().getBoolean("forcefield.magic.random_sprint");
      equipArmour = plugin.getConfig().getBoolean("forcefield.magic.equip_armour");
      equipHeldItem = plugin.getConfig().getBoolean("forcefield.magic.equip_held_item");
      sendDamagedAnimation = plugin.getConfig().getBoolean("forcefield.magic.send_damaged_animation");
   }

   public boolean isSideDecoyId(int entityId) {
      return entityId == this.leftSideEntityId || entityId == this.rightSideEntityId;
   }

   public boolean isHeadDecoyId(int entityId) {
      return entityId == this.headEntityId;
   }

   private Player getPlayer() {
      return Bukkit.getPlayer(this.playerId);
   }

   public void spawn() {
      Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new SpawnDecoysTask(), AAC.random.nextInt(2));
   }

   private void scheduleNextTick() {
      this.tickTask = Bukkit.getScheduler().runTaskLaterAsynchronously(this.plugin, new DecoyTickTask(), this.updateIntervalTicks);
   }

   private void updateDecoys() {
      WrapperPlayServerEntityTeleport headTeleport = new WrapperPlayServerEntityTeleport();
      Player player = this.getPlayer();
      if (player == null) {
         this.forcefield.removeDecoys(this.playerId);
      } else {
         if ((!(player.getLocation().getPitch() < -30.0F) || !noHeadPlayerLookingUp) && AAC.random.nextInt(100) <= 85) {
            headTeleport.setPitch(AAC.random.nextFloat() * 80.0F);
            headTeleport.setYaw(AAC.random.nextFloat() * 359.0F);
            headTeleport.setX(player.getLocation().getX() + AAC.random.nextFloat());
            headTeleport.setY(player.getLocation().getY() + headPlayerHeight);
            headTeleport.setZ(player.getLocation().getZ() + AAC.random.nextFloat());
            headTeleport.setEntityID(this.headEntityId);
            headTeleport.sendPacket(player);
         } else {
            double angle = (int) player.getLocation().getYaw() + 270;
            double radians = Math.toRadians(angle);
            headTeleport.setPitch(AAC.random.nextFloat() * 80.0F);
            headTeleport.setYaw(AAC.random.nextFloat() * 359.0F);
            Vector behindPos = player.getLocation().add(3.4 * Math.cos(radians), 0.0, 3.4 * Math.sin(radians)).toVector();
            headTeleport.setX(behindPos.getX());
            headTeleport.setY(behindPos.getY());
            headTeleport.setZ(behindPos.getZ());
            headTeleport.setEntityID(this.headEntityId);
            headTeleport.sendPacket(player);
         }

         if ((this.plugin.combatTracker.isInCombat(player) || !invisibleOutsidePvp) && !headPlayerInvisible) {
            if (this.headInvisibleState) {
               this.headInvisibleState = false;
               createMetadataPacket(this.headEntityId, false, AAC.random.nextBoolean()).sendPacket(player);
            } else if (AAC.random.nextInt(100) > 90) {
               createMetadataPacket(this.headEntityId, false, AAC.random.nextBoolean()).sendPacket(player);
            }
         } else if (!this.headInvisibleState) {
            this.headInvisibleState = true;
            createMetadataPacket(this.headEntityId, true, AAC.random.nextBoolean()).sendPacket(player);
         } else if (AAC.random.nextInt(100) > 90) {
            createMetadataPacket(this.headEntityId, true, AAC.random.nextBoolean()).sendPacket(player);
         }

         if (useSidePlayers) {
            WrapperPlayServerEntityTeleport rightTeleport = new WrapperPlayServerEntityTeleport();
            double angle = (int) player.getLocation().getYaw() + 190;
            double radians = Math.toRadians(angle);
            rightTeleport.setPitch(AAC.random.nextInt(100) - 50);
            rightTeleport.setYaw(AAC.random.nextFloat() * 359.0F);
            Vector sidePos = player.getLocation().add(1.7 * Math.cos(radians), AAC.random.nextFloat() / 2.0F - 1.0F, 1.7 * Math.sin(radians)).toVector();
            rightTeleport.setX(sidePos.getX());
            rightTeleport.setY(sidePos.getY());
            rightTeleport.setZ(sidePos.getZ());
            rightTeleport.setEntityID(this.rightSideEntityId);
            rightTeleport.sendPacket(player);

            WrapperPlayServerEntityTeleport leftTeleport = new WrapperPlayServerEntityTeleport();
            angle = (int) player.getLocation().getYaw() + 10;
            radians = Math.toRadians(angle);
            leftTeleport.setPitch(AAC.random.nextInt(100) - 50);
            leftTeleport.setYaw(AAC.random.nextFloat() * 359.0F);
            sidePos = player.getLocation().add(1.7 * Math.cos(radians), AAC.random.nextFloat() / 2.0F - 1.0F, 1.7 * Math.sin(radians)).toVector();
            leftTeleport.setX(sidePos.getX());
            leftTeleport.setY(sidePos.getY());
            leftTeleport.setZ(sidePos.getZ());
            leftTeleport.setEntityID(this.leftSideEntityId);
            leftTeleport.sendPacket(player);
         }

         if ((!this.plugin.combatTracker.isInCombat(player) && invisibleOutsidePvp || headPlayerInvisible)
            && this.hasEquippedGear
            && (equipHeldItem || equipArmour)) {
            WrapperPlayServerEntityEquipment handPacket = new WrapperPlayServerEntityEquipment();
            WrapperPlayServerEntityEquipment bootsPacket = new WrapperPlayServerEntityEquipment();
            WrapperPlayServerEntityEquipment leggingsPacket = new WrapperPlayServerEntityEquipment();
            WrapperPlayServerEntityEquipment chestplatePacket = new WrapperPlayServerEntityEquipment();
            WrapperPlayServerEntityEquipment helmetPacket = new WrapperPlayServerEntityEquipment();
            handPacket.setEntityID(this.headEntityId);
            bootsPacket.setEntityID(this.headEntityId);
            leggingsPacket.setEntityID(this.headEntityId);
            chestplatePacket.setEntityID(this.headEntityId);
            helmetPacket.setEntityID(this.headEntityId);
            handPacket.setSlot(0);
            bootsPacket.setSlot(2);
            leggingsPacket.setSlot(3);
            chestplatePacket.setSlot(4);
            helmetPacket.setSlot(5);
            handPacket.setItem(new ItemStack(Material.AIR));
            bootsPacket.setItem(new ItemStack(Material.AIR));
            leggingsPacket.setItem(new ItemStack(Material.AIR));
            chestplatePacket.setItem(new ItemStack(Material.AIR));
            helmetPacket.setItem(new ItemStack(Material.AIR));
            if (equipHeldItem) {
               handPacket.sendPacket(player);
            }

            if (equipArmour) {
               bootsPacket.sendPacket(player);
               leggingsPacket.sendPacket(player);
               chestplatePacket.sendPacket(player);
               helmetPacket.sendPacket(player);
            }

            this.hasEquippedGear = false;
         }

         if (AAC.random.nextInt(100) < 7
            && (this.plugin.combatTracker.isInCombat(player) || !invisibleOutsidePvp)
            && !headPlayerInvisible
            && (equipHeldItem || equipArmour)) {
            WrapperPlayServerEntityEquipment handPacket = new WrapperPlayServerEntityEquipment();
            WrapperPlayServerEntityEquipment bootsPacket = new WrapperPlayServerEntityEquipment();
            WrapperPlayServerEntityEquipment leggingsPacket = new WrapperPlayServerEntityEquipment();
            WrapperPlayServerEntityEquipment chestplatePacket = new WrapperPlayServerEntityEquipment();
            WrapperPlayServerEntityEquipment helmetPacket = new WrapperPlayServerEntityEquipment();
            handPacket.setEntityID(this.headEntityId);
            bootsPacket.setEntityID(this.headEntityId);
            leggingsPacket.setEntityID(this.headEntityId);
            chestplatePacket.setEntityID(this.headEntityId);
            helmetPacket.setEntityID(this.headEntityId);
            handPacket.setSlot(0);
            bootsPacket.setSlot(2);
            leggingsPacket.setSlot(3);
            chestplatePacket.setSlot(4);
            helmetPacket.setSlot(5);
            handPacket.setItem(this.randomHeldItem());
            bootsPacket.setItem(this.randomBoots());
            leggingsPacket.setItem(this.randomLeggings());
            chestplatePacket.setItem(this.randomChestplate());
            helmetPacket.setItem(this.randomHelmet());
            if (equipHeldItem) {
               handPacket.sendPacket(player);
            }

            if (equipArmour) {
               bootsPacket.sendPacket(player);
               leggingsPacket.sendPacket(player);
               chestplatePacket.sendPacket(player);
               helmetPacket.sendPacket(player);
            }

            this.hasEquippedGear = true;
         }
      }
   }

   private ItemStack randomHeldItem() {
      switch (ThreadLocalRandom.current().nextInt(11)) {
         case 0:
         case 1:
            return new ItemStack(Material.WOOD_SWORD);
         case 2:
            return new ItemStack(Material.STONE_SWORD);
         case 3:
            return new ItemStack(Material.STICK);
         case 4:
         case 5:
         case 6:
            return new ItemStack(Material.IRON_SWORD);
         case 7:
            return new ItemStack(Material.DIAMOND_AXE);
         case 8:
            return new ItemStack(Material.DIAMOND_SWORD);
         case 9:
            return new ItemStack(Material.WOOD_AXE);
         case 10:
            return new ItemStack(Material.IRON_AXE);
         default:
            throw new AssertionError();
      }
   }

   private ItemStack randomBoots() {
      switch (ThreadLocalRandom.current().nextInt(9)) {
         case 0:
         case 1:
            return new ItemStack(Material.IRON_BOOTS);
         case 2:
            return new ItemStack(Material.DIAMOND_BOOTS);
         case 3:
            return new ItemStack(Material.LEATHER_BOOTS);
         case 4:
            return new ItemStack(Material.CHAINMAIL_BOOTS);
         case 5:
            return new ItemStack(Material.GOLD_BOOTS);
         case 6:
         case 7:
         case 8:
            return new ItemStack(Material.AIR);
         default:
            throw new AssertionError();
      }
   }

   private ItemStack randomLeggings() {
      switch (ThreadLocalRandom.current().nextInt(9)) {
         case 0:
         case 1:
            return new ItemStack(Material.IRON_LEGGINGS);
         case 2:
            return new ItemStack(Material.DIAMOND_LEGGINGS);
         case 3:
            return new ItemStack(Material.LEATHER_LEGGINGS);
         case 4:
            return new ItemStack(Material.CHAINMAIL_LEGGINGS);
         case 5:
            return new ItemStack(Material.GOLD_LEGGINGS);
         case 6:
         case 7:
         case 8:
            return new ItemStack(Material.AIR);
         default:
            throw new AssertionError();
      }
   }

   private ItemStack randomChestplate() {
      switch (ThreadLocalRandom.current().nextInt(9)) {
         case 0:
         case 1:
            return new ItemStack(Material.IRON_CHESTPLATE);
         case 2:
            return new ItemStack(Material.DIAMOND_CHESTPLATE);
         case 3:
            return new ItemStack(Material.LEATHER_CHESTPLATE);
         case 4:
            return new ItemStack(Material.CHAINMAIL_CHESTPLATE);
         case 5:
            return new ItemStack(Material.GOLD_CHESTPLATE);
         case 6:
         case 7:
         case 8:
            return new ItemStack(Material.AIR);
         default:
            throw new AssertionError();
      }
   }

   private ItemStack randomHelmet() {
      switch (ThreadLocalRandom.current().nextInt(9)) {
         case 0:
         case 1:
            return new ItemStack(Material.IRON_HELMET);
         case 2:
            return new ItemStack(Material.DIAMOND_HELMET);
         case 3:
            return new ItemStack(Material.LEATHER_HELMET);
         case 4:
            return new ItemStack(Material.CHAINMAIL_HELMET);
         case 5:
            return new ItemStack(Material.GOLD_HELMET);
         case 6:
            return new ItemStack(Material.PUMPKIN);
         case 7:
            return new ItemStack(Material.SKULL_ITEM);
         case 8:
            return new ItemStack(Material.AIR);
         default:
            throw new AssertionError();
      }
   }

   public void destroy() {
      this.forcefield.removeDecoys(this.playerId);
      Player player = this.getPlayer();
      if (player != null) {
         if (headTablist && !this.usingOnlineName) {
            createPlayerInfoPacket(PlayerInfoAction.REMOVE_PLAYER, pastPlayerNames, this.headIdentity).sendPacket(player);
         }

         this.despawnAllDecoys();
         this.tickTask.cancel();
         Bukkit.getServer().getScheduler().cancelTask(this.destroyTaskId);
      }
   }

   private Integer despawnAllDecoys() {
      Player player = this.getPlayer();
      for (Entry<Integer, Boolean> entry : this.spawnedDecoys.entrySet()) {
         if (player.isOnline()) {
            this.createDestroyPacket(entry.getKey()).sendPacket(player);
         }

         if (entry.getValue()) {
            this.hitCount++;
         }
      }

      this.spawnedDecoys.clear();
      return this.hitCount;
   }

   public int getHeadEntityId() {
      return this.headEntityId;
   }

   public static WrapperPlayServerNamedEntitySpawn createSpawnPacket(Vector position, boolean invisible, PlayerIdentity identity, Player viewer) {
      int entityId = generateEntityId(viewer);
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

   public static WrapperPlayServerPlayerInfo createPlayerInfoPacket(PlayerInfoAction action, boolean useIdentityName, PlayerIdentity identity) {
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

   public static WrapperPlayServerEntityMetadata createMetadataPacket(int entityId, boolean invisible, boolean sprinting) {
      WrappedWatchableObject flags = new WrappedWatchableObject(
         new WrappedDataWatcherObject(0, Registry.get(Byte.class)),
         (byte) ((invisible ? 32 : 0) | (randomSprint ? (sprinting ? 8 : 0) : 0))
      );
      WrappedWatchableObject health = new WrappedWatchableObject(
         new WrappedDataWatcherObject(7, Registry.get(Float.class)),
         AAC.random.nextInt(19) + 1.0F
      );
      WrapperPlayServerEntityMetadata packet = new WrapperPlayServerEntityMetadata();
      packet.setEntityID(entityId);
      List<WrappedWatchableObject> metadata = new ArrayList<>();
      metadata.add(flags);
      metadata.add(health);
      packet.setMetadata(metadata);
      return packet;
   }

   public static WrapperPlayServerEntityStatus createDamageStatusPacket(int entityId) {
      WrapperPlayServerEntityStatus packet = new WrapperPlayServerEntityStatus();
      packet.setEntityID(entityId);
      packet.setEntityStatus((byte) 2);
      return packet;
   }

   private static int generateEntityId(Player player) {
      return player.getEntityId() + 1073741823 + AAC.random.nextInt(10000);
   }

   private final class SpawnDecoysTask implements Runnable {
      @Override
      public void run() {
         Player player = ForcefieldDecoyManager.this.getPlayer();
         if (player != null) {
            if (onlinePlayerNames) {
               ForcefieldDecoyManager.this.headIdentity = PlayerIdentityPool.getInstance().randomOnlineIdentity(ForcefieldDecoyManager.this.playerId);
               if (ForcefieldDecoyManager.this.headIdentity == null) {
                  ForcefieldDecoyManager.this.usingOnlineName = false;
                  ForcefieldDecoyManager.this.headIdentity = PlayerIdentityPool.getInstance().randomOfflineIdentity(ForcefieldDecoyManager.this.playerId);
               }
            } else if (pastPlayerNames) {
               ForcefieldDecoyManager.this.headIdentity = PlayerIdentityPool.getInstance().randomOfflineIdentity(ForcefieldDecoyManager.this.playerId);
            } else {
               ForcefieldDecoyManager.this.headIdentity = PlayerIdentityPool.getInstance().createRandomIdentity();
            }

            WrapperPlayServerNamedEntitySpawn headSpawn = createSpawnPacket(
               player.getLocation().add(AAC.random.nextFloat() - 0.5, headPlayerHeight * 1.7, AAC.random.nextFloat() - 0.5).toVector(),
               headPlayerInvisible,
               ForcefieldDecoyManager.this.headIdentity,
               player
            );
            if (!ForcefieldDecoyManager.this.usingOnlineName) {
               createPlayerInfoPacket(PlayerInfoAction.ADD_PLAYER, pastPlayerNames, ForcefieldDecoyManager.this.headIdentity).sendPacket(player);
            }

            headSpawn.sendPacket(player);
            ForcefieldDecoyManager.this.spawnedDecoys.put(headSpawn.getEntityID(), false);
            if (!headTablist && !ForcefieldDecoyManager.this.usingOnlineName) {
               createPlayerInfoPacket(PlayerInfoAction.REMOVE_PLAYER, pastPlayerNames, ForcefieldDecoyManager.this.headIdentity).sendPacket(player);
            }

            ForcefieldDecoyManager.this.headEntityId = headSpawn.getEntityID();
            if (useSidePlayers) {
               if (pastPlayerNames) {
                  ForcefieldDecoyManager.this.leftSideIdentity = PlayerIdentityPool.getInstance().randomOfflineIdentity(player.getUniqueId());
               } else {
                  ForcefieldDecoyManager.this.leftSideIdentity = PlayerIdentityPool.getInstance().createRandomIdentity();
               }

               int angle = (int) player.getLocation().getYaw() + 10;
               double radians = Math.toRadians(angle);
               Vector leftPosition = player.getLocation().add(1.7 * Math.cos(radians), AAC.random.nextFloat() / 2.0F - 1.0F, 1.7 * Math.sin(radians)).toVector();
               WrapperPlayServerNamedEntitySpawn leftSpawn = createSpawnPacket(leftPosition, true, ForcefieldDecoyManager.this.leftSideIdentity, player);
               createPlayerInfoPacket(PlayerInfoAction.ADD_PLAYER, pastPlayerNames, ForcefieldDecoyManager.this.leftSideIdentity).sendPacket(player);
               leftSpawn.sendPacket(player);
               ForcefieldDecoyManager.this.spawnedDecoys.put(leftSpawn.getEntityID(), false);
               createPlayerInfoPacket(PlayerInfoAction.REMOVE_PLAYER, pastPlayerNames, ForcefieldDecoyManager.this.leftSideIdentity).sendPacket(player);
               ForcefieldDecoyManager.this.leftSideEntityId = leftSpawn.getEntityID();

               if (pastPlayerNames) {
                  ForcefieldDecoyManager.this.rightSideIdentity = PlayerIdentityPool.getInstance().randomOfflineIdentity(player.getUniqueId());
               } else {
                  ForcefieldDecoyManager.this.rightSideIdentity = PlayerIdentityPool.getInstance().createRandomIdentity();
               }

               angle = (int) player.getLocation().getYaw() + 170;
               radians = Math.toRadians(angle);
               Vector rightPosition = player.getLocation().add(1.7 * Math.cos(radians), AAC.random.nextFloat() / 2.0F - 1.0F, 1.7 * Math.sin(radians)).toVector();
               WrapperPlayServerNamedEntitySpawn rightSpawn = createSpawnPacket(rightPosition, true, ForcefieldDecoyManager.this.rightSideIdentity, player);
               createPlayerInfoPacket(PlayerInfoAction.ADD_PLAYER, pastPlayerNames, ForcefieldDecoyManager.this.rightSideIdentity).sendPacket(player);
               rightSpawn.sendPacket(player);
               ForcefieldDecoyManager.this.spawnedDecoys.put(rightSpawn.getEntityID(), false);
               createPlayerInfoPacket(PlayerInfoAction.REMOVE_PLAYER, pastPlayerNames, ForcefieldDecoyManager.this.rightSideIdentity).sendPacket(player);
               ForcefieldDecoyManager.this.rightSideEntityId = rightSpawn.getEntityID();
            }

            ForcefieldDecoyManager.this.destroyTaskId = Bukkit.getScheduler().scheduleSyncDelayedTask(
               ForcefieldDecoyManager.this.plugin,
               new DestroyDecoysTask(),
               ForcefieldDecoyManager.this.lifetimeTicks
            );
            ForcefieldDecoyManager.this.scheduleNextTick();
         }
      }
   }

   private final class DestroyDecoysTask implements Runnable {
      @Override
      public void run() {
         ForcefieldDecoyManager.this.destroy();
      }
   }

   private final class DecoyTickTask implements Runnable {
      @Override
      public void run() {
         ForcefieldDecoyManager.this.updateDecoys();
         ForcefieldDecoyManager.this.elapsedTicks += ForcefieldDecoyManager.this.updateIntervalTicks;
         if (ForcefieldDecoyManager.this.elapsedTicks < ForcefieldDecoyManager.this.lifetimeTicks - ForcefieldDecoyManager.this.updateIntervalTicks) {
            ForcefieldDecoyManager.this.scheduleNextTick();
         }
      }
   }
}
