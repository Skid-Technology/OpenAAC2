package me.konsolas.aac.util.ground;

import java.util.HashSet;
import java.util.Set;
import me.konsolas.aac.util.BlockCache;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

public class GroundUtil {
   public static boolean isSolidFullBlock(Block block) {
      switch (block.getType()) {
         case BARRIER:
         case BEACON:
         case BEDROCK:
         case BOOKSHELF:
         case BRICK:
         case BURNING_FURNACE:
         case CLAY:
         case CLAY_BRICK:
         case COAL_BLOCK:
         case COAL_ORE:
         case COBBLESTONE:
         case COMMAND:
         case DIAMOND_BLOCK:
         case DIAMOND_ORE:
         case DIRT:
         case DISPENSER:
         case DOUBLE_STEP:
         case DOUBLE_STONE_SLAB2:
         case DROPPER:
         case EMERALD_BLOCK:
         case EMERALD_ORE:
         case FURNACE:
         case GLASS:
         case GLOWING_REDSTONE_ORE:
         case GLOWSTONE:
         case GOLD_BLOCK:
         case GOLD_ORE:
         case GRASS:
         case GRAVEL:
         case HARD_CLAY:
         case HAY_BLOCK:
         case HUGE_MUSHROOM_1:
         case HUGE_MUSHROOM_2:
         case ICE:
         case IRON_BLOCK:
         case IRON_ORE:
         case JACK_O_LANTERN:
         case JUKEBOX:
         case LAPIS_BLOCK:
         case LAPIS_ORE:
         case LEAVES:
         case LEAVES_2:
         case LOG:
         case LOG_2:
         case MOB_SPAWNER:
         case MOSSY_COBBLESTONE:
         case MYCEL:
         case NETHERRACK:
         case NETHER_BRICK:
         case NETHER_BRICK_ITEM:
         case NOTE_BLOCK:
         case OBSIDIAN:
         case PACKED_ICE:
         case PISTON_BASE:
         case PISTON_STICKY_BASE:
         case PRISMARINE:
         case PUMPKIN:
         case QUARTZ_BLOCK:
         case QUARTZ_ORE:
         case REDSTONE_BLOCK:
         case REDSTONE_LAMP_OFF:
         case REDSTONE_LAMP_ON:
         case REDSTONE_ORE:
         case RED_SANDSTONE:
         case SAND:
         case SANDSTONE:
         case SEA_LANTERN:
         case SLIME_BLOCK:
         case SMOOTH_BRICK:
         case SNOW_BLOCK:
         case SPONGE:
         case STAINED_CLAY:
         case STAINED_GLASS:
         case STONE:
         case TNT:
         case WOOD:
         case WOOD_DOUBLE_STEP:
         case WOOL:
         case WORKBENCH:
         case ENDER_STONE:
         case PURPUR_BLOCK:
         case PURPUR_PILLAR:
         case PURPUR_DOUBLE_SLAB:
         case END_BRICKS:
         case FROSTED_ICE:
         case MAGMA:
         case RED_NETHER_BRICK:
         case BONE_BLOCK:
         case NETHER_WART_BLOCK:
            return true;
         default:
            return false;
      }
   }

   public static boolean isStandableBlock(Block block) {
      if (block.getRelative(BlockFace.UP).getType() == Material.CARPET) {
         return true;
      }

      if (block.getType().isBlock() && block.getType() != Material.AIR) {
         switch (block.getType()) {
            case BARRIER:
            case BEACON:
            case BEDROCK:
            case BOOKSHELF:
            case BRICK:
            case BURNING_FURNACE:
            case CLAY:
            case COAL_BLOCK:
            case COAL_ORE:
            case COBBLESTONE:
            case COMMAND:
            case DIAMOND_BLOCK:
            case DIAMOND_ORE:
            case DIRT:
            case DISPENSER:
            case DOUBLE_STEP:
            case DOUBLE_STONE_SLAB2:
            case DROPPER:
            case EMERALD_BLOCK:
            case EMERALD_ORE:
            case FURNACE:
            case GLASS:
            case GLOWING_REDSTONE_ORE:
            case GLOWSTONE:
            case GOLD_BLOCK:
            case GOLD_ORE:
            case GRASS:
            case GRAVEL:
            case HARD_CLAY:
            case HAY_BLOCK:
            case HUGE_MUSHROOM_1:
            case HUGE_MUSHROOM_2:
            case ICE:
            case IRON_BLOCK:
            case IRON_ORE:
            case JACK_O_LANTERN:
            case JUKEBOX:
            case LAPIS_BLOCK:
            case LAPIS_ORE:
            case LEAVES:
            case LEAVES_2:
            case LOG:
            case LOG_2:
            case MOB_SPAWNER:
            case MOSSY_COBBLESTONE:
            case MYCEL:
            case NETHERRACK:
            case NETHER_BRICK:
            case NOTE_BLOCK:
            case OBSIDIAN:
            case PACKED_ICE:
            case PISTON_BASE:
            case PISTON_STICKY_BASE:
            case PRISMARINE:
            case PUMPKIN:
            case QUARTZ_BLOCK:
            case QUARTZ_ORE:
            case REDSTONE_BLOCK:
            case REDSTONE_LAMP_OFF:
            case REDSTONE_LAMP_ON:
            case REDSTONE_ORE:
            case RED_SANDSTONE:
            case SAND:
            case SANDSTONE:
            case SEA_LANTERN:
            case SLIME_BLOCK:
            case SMOOTH_BRICK:
            case SNOW_BLOCK:
            case SPONGE:
            case STAINED_CLAY:
            case STAINED_GLASS:
            case STONE:
            case TNT:
            case WOOD:
            case WOOD_DOUBLE_STEP:
            case WOOL:
            case WORKBENCH:
            case ENDER_STONE:
            case PURPUR_BLOCK:
            case PURPUR_PILLAR:
            case PURPUR_DOUBLE_SLAB:
            case END_BRICKS:
            case FROSTED_ICE:
            case MAGMA:
            case RED_NETHER_BRICK:
            case BONE_BLOCK:
            case NETHER_WART_BLOCK:
            case BED_BLOCK:
            case PISTON_EXTENSION:
            case PISTON_MOVING_PIECE:
            case STEP:
            case WOOD_STAIRS:
            case CHEST:
            case SOIL:
            case WOODEN_DOOR:
            case COBBLESTONE_STAIRS:
            case IRON_DOOR_BLOCK:
            case CACTUS:
            case FENCE:
            case SOUL_SAND:
            case CAKE_BLOCK:
            case TRAP_DOOR:
            case MONSTER_EGGS:
            case IRON_FENCE:
            case THIN_GLASS:
            case MELON_BLOCK:
            case FENCE_GATE:
            case BRICK_STAIRS:
            case SMOOTH_STAIRS:
            case NETHER_FENCE:
            case NETHER_BRICK_STAIRS:
            case ENCHANTMENT_TABLE:
            case BREWING_STAND:
            case CAULDRON:
            case ENDER_PORTAL_FRAME:
            case DRAGON_EGG:
            case WOOD_STEP:
            case SANDSTONE_STAIRS:
            case ENDER_CHEST:
            case SPRUCE_WOOD_STAIRS:
            case BIRCH_WOOD_STAIRS:
            case JUNGLE_WOOD_STAIRS:
            case COBBLE_WALL:
            case ANVIL:
            case TRAPPED_CHEST:
            case DAYLIGHT_DETECTOR:
            case HOPPER:
            case QUARTZ_STAIRS:
            case STAINED_GLASS_PANE:
            case ACACIA_STAIRS:
            case DARK_OAK_STAIRS:
            case IRON_TRAPDOOR:
            case RED_SANDSTONE_STAIRS:
            case STONE_SLAB2:
            case SPRUCE_FENCE_GATE:
            case BIRCH_FENCE_GATE:
            case JUNGLE_FENCE_GATE:
            case DARK_OAK_FENCE_GATE:
            case ACACIA_FENCE_GATE:
            case SPRUCE_FENCE:
            case BIRCH_FENCE:
            case JUNGLE_FENCE:
            case DARK_OAK_FENCE:
            case ACACIA_FENCE:
            case DAYLIGHT_DETECTOR_INVERTED:
            case SPRUCE_DOOR:
            case BIRCH_DOOR:
            case JUNGLE_DOOR:
            case ACACIA_DOOR:
            case DARK_OAK_DOOR:
            case LADDER:
            case VINE:
            case WATER_LILY:
            case SKULL:
            case FLOWER_POT:
            case END_ROD:
            case CHORUS_PLANT:
            case CHORUS_FLOWER:
            case PURPUR_SLAB:
            case PURPUR_STAIRS:
            case END_GATEWAY:
            case GRASS_PATH:
               return true;
            case CLAY_BRICK:
            case NETHER_BRICK_ITEM:
            default:
               return false;
         }
      } else {
         return false;
      }
   }

   public static boolean isSolidSupportBlock(Block block) {
      return isNotUnpaddedFence(block) && isStandableBlock(block);
   }

   public static boolean isSupportOrLiquid(Block block) {
      return block.getType() == Material.LAVA
         || block.getType() == Material.STATIONARY_LAVA
         || block.getType() == Material.STATIONARY_WATER
         || block.getType() == Material.WATER
         || isSolidSupportBlock(block);
   }

   public static boolean isSlabOrLowBlock(Material material) {
      if (material.equals(Material.STEP)) {
         return true;
      } else if (material.equals(Material.WOOD_STEP)) {
         return true;
      } else if (material.equals(Material.DAYLIGHT_DETECTOR)) {
         return true;
      } else if (material.equals(Material.STONE_SLAB2)) {
         return true;
      } else {
         return material.equals(Material.WATER_LILY) ? true : material.equals(Material.SKULL);
      }
   }

   public static boolean isStairs(Material material) {
      return material == Material.ACACIA_STAIRS
         || material == Material.BIRCH_WOOD_STAIRS
         || material == Material.BRICK_STAIRS
         || material == Material.COBBLESTONE_STAIRS
         || material == Material.DARK_OAK_STAIRS
         || material == Material.JUNGLE_WOOD_STAIRS
         || material == Material.NETHER_BRICK_STAIRS
         || material == Material.QUARTZ_STAIRS
         || material == Material.RED_SANDSTONE_STAIRS
         || material == Material.SANDSTONE_STAIRS
         || material == Material.SMOOTH_STAIRS
         || material == Material.SPRUCE_WOOD_STAIRS
         || material == Material.WOOD_STAIRS;
   }

   public static boolean isStepOrStairs(Material material) {
      return isSlabOrLowBlock(material) || isStairs(material);
   }

   public static boolean isFenceOrWall(Material material) {
      return material == Material.FENCE
         || material == Material.FENCE_GATE
         || material == Material.ACACIA_FENCE
         || material == Material.BIRCH_FENCE
         || material == Material.DARK_OAK_FENCE
         || material == Material.JUNGLE_FENCE
         || material == Material.NETHER_FENCE
         || material == Material.SPRUCE_FENCE
         || material == Material.ACACIA_FENCE_GATE
         || material == Material.BIRCH_FENCE_GATE
         || material == Material.JUNGLE_FENCE_GATE
         || material == Material.DARK_OAK_FENCE_GATE
         || material == Material.SPRUCE_FENCE_GATE
         || material == Material.COBBLE_WALL;
   }

   public static boolean isNotUnpaddedFence(Block block) {
      return !isFenceOrWall(block.getType()) || block.getRelative(BlockFace.UP).getType() == Material.CARPET;
   }

   @SuppressWarnings("deprecation")
   public static boolean isOnGround(Location location) {
      BlockCache cache = new BlockCache(location);
      if (location.getBlock().isLiquid()
         || location.clone().add(0.0, 1.0, 0.0).getBlock().isLiquid()
         || location.clone().add(0.0, 1.7, 0.0).getBlock().isLiquid()
         || location.clone().add(0.0, 2.5, 0.0).getBlock().isLiquid()) {
         return true;
      }

      if (location.clone().getBlock().getType() == Material.WEB && location.getY() % 1.0 != 0.0) {
         return false;
      }

      if (isSupportOrLiquid(cache.getNegativeOffsetBlock(0.0, 0.1, 0.3))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(0.3, 0.1, 0.0))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(0.0, 0.1, -0.3))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(-0.3, 0.1, 0.0))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(-0.3, 0.1, -0.3))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(-0.3, 0.1, 0.3))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(0.3, 0.1, -0.3))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(0.3, 0.1, 0.3))) {
         return true;
      }

      if (!isSolidSupportBlock(location.clone().subtract(0.0, 0.2, 0.0).getBlock()) && !isSolidSupportBlock(location.getBlock())) {
         boolean hasSupportBelow = isSupportOrLiquid(location.clone().subtract(0.0, 0.6, 0.0).getBlock());
         if ((!isFenceOrWall(cache.getNegativeOffsetMaterial(0.0, 0.6, 0.3))
               || isFenceOrWall(cache.getNegativeOffsetMaterial(0.0, 0.3, 0.3)) && !hasSupportBelow)
            && (!isFenceOrWall(cache.getNegativeOffsetMaterial(0.3, 0.6, 0.0))
               || isFenceOrWall(cache.getNegativeOffsetMaterial(0.3, 0.3, 0.0)) && !hasSupportBelow)
            && (!isFenceOrWall(cache.getNegativeOffsetMaterial(0.0, 0.6, -0.3))
               || isFenceOrWall(cache.getNegativeOffsetMaterial(0.0, 0.3, -0.3)) && !hasSupportBelow)
            && (!isFenceOrWall(cache.getNegativeOffsetMaterial(-0.3, 0.6, 0.0))
               || isFenceOrWall(cache.getNegativeOffsetMaterial(-0.3, 0.3, 0.0)) && !hasSupportBelow)
            && (!isFenceOrWall(cache.getNegativeOffsetMaterial(-0.3, 0.6, -0.3))
               || isFenceOrWall(cache.getNegativeOffsetMaterial(-0.3, 0.3, -0.3)) && !hasSupportBelow)
            && (!isFenceOrWall(cache.getNegativeOffsetMaterial(-0.3, 0.6, 0.3))
               || isFenceOrWall(cache.getNegativeOffsetMaterial(-0.3, 0.3, 0.3)) && !hasSupportBelow)
            && (!isFenceOrWall(cache.getNegativeOffsetMaterial(0.3, 0.6, -0.3))
               || isFenceOrWall(cache.getNegativeOffsetMaterial(0.3, 0.3, -0.3)) && !hasSupportBelow)
            && (!isFenceOrWall(cache.getNegativeOffsetMaterial(0.3, 0.6, 0.0))
               || isFenceOrWall(cache.getNegativeOffsetMaterial(0.3, 0.3, 0.3)) && !hasSupportBelow)) {
            Block lowBlock = findHighestSnowOrRedstoneBlock(cache);
            double fractionalY = location.getY();
            int blockY = (int) fractionalY;
            fractionalY -= blockY;
            if (lowBlock != null) {
               if (lowBlock.getType() == Material.SNOW) {
                  byte snowLayers = lowBlock.getData();
                  if (snowLayers > 0 && fractionalY - 0.1 < snowLayers * 0.125) {
                     return true;
                  }
               } else if (isRedstoneComponent(lowBlock.getType()) && fractionalY - 0.1 < 0.125) {
                  return true;
               }
            }

            return location.clone().subtract(0.0, 0.6, 0.0).getBlock().getType() == Material.COBBLE_WALL
               && isFenceOrWall(location.getBlock().getType())
               && location.getBlock().getType() != Material.COBBLE_WALL;
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public static boolean isNearGroundWide(Location location) {
      BlockCache cache = new BlockCache(location);
      return isSupportOrLiquid(cache.getNegativeOffsetBlock(0.0, 0.1, 0.5))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(0.5, 0.1, 0.0))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(0.0, 0.1, -0.5))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(-0.5, 0.1, 0.0))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(-0.5, 0.1, -0.5))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(-0.5, 0.1, 0.5))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(0.5, 0.1, -0.5))
         || isSupportOrLiquid(cache.getNegativeOffsetBlock(0.5, 0.1, 0.5));
   }

   @SuppressWarnings("deprecation")
   private static Block findHighestSnowOrRedstoneBlock(BlockCache cache) {
      Set<Block> blocks = new HashSet<>();
      blocks.add(cache.getOffsetBlock(0.0, -0.1, 0.3));
      blocks.add(cache.getOffsetBlock(0.3, -0.1, 0.0));
      blocks.add(cache.getOffsetBlock(0.0, -0.1, -0.3));
      blocks.add(cache.getOffsetBlock(-0.3, -0.1, 0.0));
      blocks.add(cache.getOffsetBlock(-0.3, -0.1, -0.3));
      blocks.add(cache.getOffsetBlock(-0.3, -0.1, 0.3));
      blocks.add(cache.getOffsetBlock(0.3, -0.1, -0.3));
      blocks.add(cache.getOffsetBlock(0.3, -0.1, 0.3));
      blocks.add(cache.getOffsetBlock(0.0, -0.1, 0.0));
      Block highest = null;
      byte highestLevel = -1;

      for (Block block : blocks) {
         if (block.getType() == Material.SNOW) {
            byte data = block.getData();
            if (data > highestLevel) {
               highestLevel = data;
               highest = block;
            }
         }
      }

      for (Block block : blocks) {
         if (isRedstoneComponent(block.getType()) && 1 > highestLevel) {
            highestLevel = 1;
            highest = block;
         }
      }

      return highest;
   }

   public static boolean isClimbable(Player player) {
      return player.getLocation().getBlock().getType().equals(Material.LADDER)
         || player.getLocation().getBlock().getType().equals(Material.VINE);
   }

   public static boolean isInLiquid(Player player) {
      return player.getLocation().getBlock().isLiquid()
         || player.getLocation().getBlock().getRelative(BlockFace.UP).isLiquid();
   }

   public static boolean isRedstoneComponent(Material material) {
      switch (material) {
         case DIODE_BLOCK_OFF:
         case DIODE_BLOCK_ON:
         case REDSTONE_COMPARATOR_OFF:
         case REDSTONE_COMPARATOR_ON:
            return true;
         default:
            return false;
      }
   }

   public static boolean isNearBounceBlock(Player player) {
      BlockCache cache = new BlockCache(player.getLocation());
      return isBounceBlock(cache.getNegativeOffsetBlock(0.0, -1.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, -1.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, -1.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, -1.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, -1.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, -1.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, -1.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, -1.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, 0.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 0.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, 0.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 0.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 0.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 0.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 0.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 0.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, 1.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 1.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, 1.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 1.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 1.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 1.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 1.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 1.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, 2.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 2.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, 2.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 2.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 2.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 2.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 2.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 2.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, 3.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 3.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, 3.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 3.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 3.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 3.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 3.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 3.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, 4.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 4.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.0, 4.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 4.0, 0.0))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 4.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(-0.4, 4.0, 0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 4.0, -0.4))
         || isBounceBlock(cache.getNegativeOffsetBlock(0.4, 4.0, 0.4))
         || cache.getNegativeOffsetBlock(0.0, -1.0, 0.0).getType().equals(Material.SLIME_BLOCK)
         || cache.getOriginBlock().getType().equals(Material.SLIME_BLOCK)
         || cache.getNegativeOffsetBlock(0.0, 1.0, 0.0).getType().equals(Material.SLIME_BLOCK)
         || cache.getNegativeOffsetBlock(0.0, 2.0, 0.0).getType().equals(Material.SLIME_BLOCK);
   }

   public static boolean isBounceBlock(Block block) {
      return block.getType() == Material.SLIME_BLOCK || block.getType() == Material.PISTON_MOVING_PIECE;
   }
}
