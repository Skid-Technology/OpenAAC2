package me.konsolas.aac.util.blocks;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class BlockUtil {
   public static long calculateBreakTimeTicks(Material material, Player player) {
      int hasteLevel = 0;
      int miningFatigueLevel = 0;

      for (PotionEffect effect : player.getActivePotionEffects()) {
         if (effect.getType().equals(PotionEffectType.SLOW_DIGGING)) {
            miningFatigueLevel = effect.getAmplifier() + 1;
         } else if (effect.getType().equals(PotionEffectType.FAST_DIGGING)) {
            hasteLevel = effect.getAmplifier() + 1;
         }
      }

      try {
         return calculateBreakTimeTicks(
            material,
            new MiningTool(player.getInventory().getItemInMainHand()),
            new MiningPotionEffects(hasteLevel, miningFatigueLevel),
            false
         );
      } catch (NullPointerException e) {
         return 0L;
      }
   }

   public static int getHasteLevel(Player player) {
      for (PotionEffect effect : player.getActivePotionEffects()) {
         if (effect.getType().equals(PotionEffectType.FAST_DIGGING)) {
            return effect.getAmplifier() + 1;
         }
      }

      return 0;
   }

   public static long calculateBreakTimeTicks(Material material, MiningTool tool, MiningPotionEffects effects, boolean underwaterOrAirborne) {
      if (BlockData.getHardness(material) == Double.POSITIVE_INFINITY) {
         return 2147483647L;
      }

      double baseTicks = BlockData.getHardness(material) * (canHarvest(material, tool) ? 30 : 100);
      double speed = 1.0;
      if (isEffectiveTool(material, tool)) {
         switch (tool.getToolTier()) {
            case WOOD:
               speed = 2.0;
               break;
            case GOLD:
               speed = 12.0;
               break;
            case STONE:
               speed = 4.0;
               break;
            case IRON:
               speed = 6.0;
               break;
            case DIAMOND:
               speed = 8.0;
               break;
            case NA:
               speed = 1.0;
               break;
         }

         if (tool.getToolType() == ToolType.SHEARS) {
            speed = 15.0;
         }

         if (tool.getEfficiencyLevel() != 0) {
            speed += Math.pow(tool.getEfficiencyLevel(), 2.0) + 1.0;
         }

         if (underwaterOrAirborne) {
            speed /= 5.0;
         }
      } else {
         speed = 1.0;
      }

      if (effects.getHasteLevel() > 0) {
         speed += speed * (effects.getHasteLevel() * 0.2);
      }

      if (effects.getMiningFatigueLevel() > 0) {
         switch (effects.getMiningFatigueLevel()) {
            case 1:
               speed *= 0.3;
               break;
            case 2:
               speed *= 0.09;
               break;
            case 3:
               speed *= 0.0027;
               break;
            default:
               speed *= 8.1E-4;
         }
      }

      return (int) (baseTicks / speed);
   }

   public static boolean canHarvest(Material material, MiningTool tool) {
      return BlockData.getPreferredTool(material) == tool.getToolType()
            && ToolTier.isRightLevel(BlockData.getRequiredTier(material), tool.getToolTier())
         ? true
         : BlockData.getRequiredTier(material) == ToolTier.NA || BlockData.canBreakByHand(material);
   }

   public static boolean isEffectiveTool(Material material, MiningTool tool) {
      return canHarvest(material, tool);
   }

   public static boolean isTransparent(Material material) {
      if (!material.isBlock()) {
         throw new IllegalArgumentException("Tried to check transparency of non-block");
      }

      if (!material.toString().contains("DOOR") && !material.toString().contains("FENCE") && !material.toString().contains("STAIRS")) {
         switch (material) {
            case AIR:
            case SAPLING:
            case POWERED_RAIL:
            case DETECTOR_RAIL:
            case LONG_GRASS:
            case DEAD_BUSH:
            case YELLOW_FLOWER:
            case RED_ROSE:
            case BROWN_MUSHROOM:
            case RED_MUSHROOM:
            case TORCH:
            case FIRE:
            case REDSTONE_WIRE:
            case CROPS:
            case LADDER:
            case RAILS:
            case LEVER:
            case REDSTONE_TORCH_OFF:
            case REDSTONE_TORCH_ON:
            case STONE_BUTTON:
            case SNOW:
            case SUGAR_CANE_BLOCK:
            case PORTAL:
            case DIODE_BLOCK_OFF:
            case DIODE_BLOCK_ON:
            case PUMPKIN_STEM:
            case MELON_STEM:
            case VINE:
            case WATER_LILY:
            case NETHER_WARTS:
            case ENDER_PORTAL:
            case COCOA:
            case TRIPWIRE_HOOK:
            case TRIPWIRE:
            case FLOWER_POT:
            case CARROT:
            case POTATO:
            case WOOD_BUTTON:
            case SKULL:
            case REDSTONE_COMPARATOR_OFF:
            case REDSTONE_COMPARATOR_ON:
            case ACTIVATOR_RAIL:
            case CARPET:
            case DOUBLE_PLANT:
            case LEAVES:
            case LEAVES_2:
            case WATER:
            case STATIONARY_WATER:
            case LAVA:
            case STATIONARY_LAVA:
            case COBBLE_WALL:
            case DAYLIGHT_DETECTOR:
            case DAYLIGHT_DETECTOR_INVERTED:
            case ENCHANTMENT_TABLE:
            case ENDER_CHEST:
            case CHEST:
            case TRAPPED_CHEST:
            case GLASS:
            case STAINED_GLASS_PANE:
            case STAINED_GLASS:
            case THIN_GLASS:
            case HOPPER:
            case STEP:
            case STONE_SLAB2:
            case WOOD_STEP:
            case TRAP_DOOR:
            case IRON_TRAPDOOR:
            case GOLD_PLATE:
            case IRON_PLATE:
            case STONE_PLATE:
            case WOOD_PLATE:
            case ENDER_PORTAL_FRAME:
            case SIGN_POST:
            case SIGN:
            case WALL_SIGN:
            case CACTUS:
            case MOB_SPAWNER:
            case SLIME_BLOCK:
               return true;
            default:
               return false;
         }
      } else {
         return true;
      }
   }
}
