package me.konsolas.aac.util.blocks;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.Material;

public class BlockData {
   private static final Map<Material, BlockMiningProperties> PROPERTIES = new HashMap<>();

   public static ToolType getPreferredTool(Material material) {
      return PROPERTIES.containsKey(material) ? PROPERTIES.get(material).getToolType() : ToolType.NONE;
   }

   public static ToolTier getRequiredTier(Material material) {
      return PROPERTIES.containsKey(material) ? PROPERTIES.get(material).getToolTier() : ToolTier.NA;
   }

   public static double getHardness(Material material) {
      return PROPERTIES.containsKey(material) ? PROPERTIES.get(material).getHardness() : 0.0;
   }

   public static boolean canBreakByHand(Material material) {
      return PROPERTIES.containsKey(material) ? PROPERTIES.get(material).canBreakByHand() : true;
   }

   static {
      PROPERTIES.put(Material.BARRIER, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.BEDROCK, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.COMMAND, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.ENDER_PORTAL, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.ENDER_PORTAL_FRAME, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.AIR, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.LAVA, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.STATIONARY_LAVA, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.WATER, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.STATIONARY_WATER, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.END_GATEWAY, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.COMMAND_CHAIN, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.COMMAND_REPEATING, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.STRUCTURE_BLOCK, new BlockMiningProperties(Double.POSITIVE_INFINITY, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.OBSIDIAN, new BlockMiningProperties(50.0, ToolType.PICKAXE, ToolTier.DIAMOND));
      PROPERTIES.put(Material.ENDER_CHEST, new BlockMiningProperties(22.5, ToolType.PICKAXE, ToolTier.DIAMOND));
      PROPERTIES.put(Material.ANVIL, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.COAL_BLOCK, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.DIAMOND_BLOCK, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.IRON));
      PROPERTIES.put(Material.EMERALD_BLOCK, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.IRON));
      PROPERTIES.put(Material.IRON_BLOCK, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.STONE));
      PROPERTIES.put(Material.REDSTONE_BLOCK, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.ENCHANTMENT_TABLE, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.IRON_FENCE, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.IRON_DOOR_BLOCK, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.IRON_TRAPDOOR, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.MOB_SPAWNER, new BlockMiningProperties(5.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.WEB, new BlockMiningProperties(4.0, ToolType.SHEARS, ToolTier.NA));
      PROPERTIES.put(Material.DISPENSER, new BlockMiningProperties(3.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.DROPPER, new BlockMiningProperties(3.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.FURNACE, new BlockMiningProperties(3.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.BEACON, new BlockMiningProperties(3.0, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.GOLD_BLOCK, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.IRON));
      PROPERTIES.put(Material.COAL_ORE, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.DRAGON_EGG, new BlockMiningProperties(3.0, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.DIAMOND_ORE, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.IRON));
      PROPERTIES.put(Material.EMERALD_ORE, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.IRON));
      PROPERTIES.put(Material.ENDER_STONE, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.GOLD_ORE, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.IRON));
      PROPERTIES.put(Material.HOPPER, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.IRON_ORE, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.STONE));
      PROPERTIES.put(Material.LAPIS_BLOCK, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.STONE));
      PROPERTIES.put(Material.LAPIS_ORE, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.STONE));
      PROPERTIES.put(Material.QUARTZ_ORE, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.REDSTONE_ORE, new BlockMiningProperties(3.0, ToolType.PICKAXE, ToolTier.IRON));
      PROPERTIES.put(Material.TRAP_DOOR, new BlockMiningProperties(3.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.WOODEN_DOOR, new BlockMiningProperties(3.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.ACACIA_DOOR, new BlockMiningProperties(3.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.SPRUCE_DOOR, new BlockMiningProperties(3.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.BIRCH_DOOR, new BlockMiningProperties(3.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.JUNGLE_DOOR, new BlockMiningProperties(3.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.DARK_OAK_DOOR, new BlockMiningProperties(3.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.CHEST, new BlockMiningProperties(2.5, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.TRAPPED_CHEST, new BlockMiningProperties(2.5, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.WORKBENCH, new BlockMiningProperties(2.5, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.BRICK_STAIRS, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.BRICK, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.CAULDRON, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.COBBLESTONE, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.COBBLESTONE_STAIRS, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.COBBLE_WALL, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.FENCE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.ACACIA_FENCE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.SPRUCE_FENCE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.BIRCH_FENCE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.JUNGLE_FENCE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.DARK_OAK_FENCE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.FENCE_GATE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.ACACIA_FENCE_GATE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.SPRUCE_FENCE_GATE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.BIRCH_FENCE_GATE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.JUNGLE_FENCE_GATE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.DARK_OAK_FENCE_GATE, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.JUKEBOX, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.MOSSY_COBBLESTONE, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.NETHER_BRICK, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.NETHER_BRICK_STAIRS, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.NETHER_FENCE, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.STEP, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.LOG, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.LOG_2, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.WOOD, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.STONE_SLAB2, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.DOUBLE_STONE_SLAB2, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.DOUBLE_STEP, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.WOOD_STEP, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.WOOD_DOUBLE_STEP, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.WOOD_STAIRS, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.ACACIA_STAIRS, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.SPRUCE_WOOD_STAIRS, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.BIRCH_WOOD_STAIRS, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.JUNGLE_WOOD_STAIRS, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.DARK_OAK_STAIRS, new BlockMiningProperties(2.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.STONE, new BlockMiningProperties(1.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.PRISMARINE, new BlockMiningProperties(1.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.SMOOTH_BRICK, new BlockMiningProperties(1.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.SMOOTH_STAIRS, new BlockMiningProperties(1.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.HARD_CLAY, new BlockMiningProperties(1.25, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.STAINED_CLAY, new BlockMiningProperties(1.25, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.BANNER, new BlockMiningProperties(1.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.JACK_O_LANTERN, new BlockMiningProperties(1.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.MELON_BLOCK, new BlockMiningProperties(1.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.SKULL, new BlockMiningProperties(1.0, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.PUMPKIN, new BlockMiningProperties(1.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.SIGN_POST, new BlockMiningProperties(1.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.WALL_SIGN, new BlockMiningProperties(1.0, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.QUARTZ_BLOCK, new BlockMiningProperties(0.8, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.NOTE_BLOCK, new BlockMiningProperties(0.8, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.QUARTZ_STAIRS, new BlockMiningProperties(0.8, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.RED_SANDSTONE, new BlockMiningProperties(0.8, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.RED_SANDSTONE_STAIRS, new BlockMiningProperties(0.8, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.SANDSTONE, new BlockMiningProperties(0.8, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.SANDSTONE_STAIRS, new BlockMiningProperties(0.8, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.WOOL, new BlockMiningProperties(0.8, ToolType.SHEARS, ToolTier.NA, true));
      PROPERTIES.put(Material.MONSTER_EGG, new BlockMiningProperties(0.75, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.RAILS, new BlockMiningProperties(0.7, ToolType.PICKAXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.ACTIVATOR_RAIL, new BlockMiningProperties(0.7, ToolType.PICKAXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.DETECTOR_RAIL, new BlockMiningProperties(0.7, ToolType.PICKAXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.POWERED_RAIL, new BlockMiningProperties(0.7, ToolType.PICKAXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.CLAY, new BlockMiningProperties(0.6, ToolType.SHOVEL, ToolTier.WOOD, true));
      PROPERTIES.put(Material.SOIL, new BlockMiningProperties(0.6, ToolType.SHOVEL, ToolTier.WOOD, true));
      PROPERTIES.put(Material.GRASS, new BlockMiningProperties(0.6, ToolType.SHOVEL, ToolTier.WOOD, true));
      PROPERTIES.put(Material.GRAVEL, new BlockMiningProperties(0.6, ToolType.SHOVEL, ToolTier.WOOD, true));
      PROPERTIES.put(Material.MYCEL, new BlockMiningProperties(0.6, ToolType.SHOVEL, ToolTier.WOOD, true));
      PROPERTIES.put(Material.SPONGE, new BlockMiningProperties(0.6, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.BREWING_STAND, new BlockMiningProperties(0.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.STONE_BUTTON, new BlockMiningProperties(0.5, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.CAKE, new BlockMiningProperties(0.5, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.DIRT, new BlockMiningProperties(0.5, ToolType.SHOVEL, ToolTier.NA, true));
      PROPERTIES.put(Material.HAY_BLOCK, new BlockMiningProperties(0.5, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.ICE, new BlockMiningProperties(0.5, ToolType.PICKAXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.LEVER, new BlockMiningProperties(0.5, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.PACKED_ICE, new BlockMiningProperties(0.5, ToolType.PICKAXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.PISTON_BASE, new BlockMiningProperties(0.5, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.PISTON_EXTENSION, new BlockMiningProperties(0.5, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.PISTON_MOVING_PIECE, new BlockMiningProperties(0.5, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.PISTON_STICKY_BASE, new BlockMiningProperties(0.5, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.SAND, new BlockMiningProperties(0.5, ToolType.SHOVEL, ToolTier.WOOD, true));
      PROPERTIES.put(Material.SOUL_SAND, new BlockMiningProperties(0.5, ToolType.SHOVEL, ToolTier.WOOD, true));
      PROPERTIES.put(Material.GOLD_PLATE, new BlockMiningProperties(0.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.IRON_PLATE, new BlockMiningProperties(0.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.STONE_PLATE, new BlockMiningProperties(0.5, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.WOOD_PLATE, new BlockMiningProperties(0.5, ToolType.AXE, ToolTier.WOOD));
      PROPERTIES.put(Material.CACTUS, new BlockMiningProperties(0.4, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.LADDER, new BlockMiningProperties(0.4, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.NETHERRACK, new BlockMiningProperties(0.4, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.GLASS, new BlockMiningProperties(0.3, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.STAINED_GLASS_PANE, new BlockMiningProperties(0.3, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.STAINED_GLASS, new BlockMiningProperties(0.3, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.THIN_GLASS, new BlockMiningProperties(0.3, ToolType.NONE, ToolTier.NA));
      PROPERTIES.put(Material.GLOWSTONE, new BlockMiningProperties(0.3, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.REDSTONE_LAMP_ON, new BlockMiningProperties(0.3, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.REDSTONE_LAMP_OFF, new BlockMiningProperties(0.3, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.SEA_LANTERN, new BlockMiningProperties(0.3, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.BED, new BlockMiningProperties(0.2, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.COCOA, new BlockMiningProperties(0.2, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.DAYLIGHT_DETECTOR, new BlockMiningProperties(0.2, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.DAYLIGHT_DETECTOR_INVERTED, new BlockMiningProperties(0.2, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.HUGE_MUSHROOM_1, new BlockMiningProperties(0.1, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.HUGE_MUSHROOM_2, new BlockMiningProperties(0.1, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.SNOW_BLOCK, new BlockMiningProperties(0.1, ToolType.SHOVEL, ToolTier.WOOD, true));
      PROPERTIES.put(Material.VINE, new BlockMiningProperties(0.1, ToolType.AXE, ToolTier.WOOD, true));
      PROPERTIES.put(Material.CARPET, new BlockMiningProperties(0.1, ToolType.NONE, ToolTier.NA, true));
      PROPERTIES.put(Material.PURPUR_BLOCK, new BlockMiningProperties(1.5, ToolType.PICKAXE, ToolTier.WOOD, false));
      PROPERTIES.put(Material.PURPUR_PILLAR, new BlockMiningProperties(1.5, ToolType.PICKAXE, ToolTier.WOOD, false));
      PROPERTIES.put(Material.PURPUR_STAIRS, new BlockMiningProperties(1.5, ToolType.PICKAXE, ToolTier.WOOD, false));
      PROPERTIES.put(Material.PURPUR_DOUBLE_SLAB, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.PURPUR_SLAB, new BlockMiningProperties(2.0, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.END_BRICKS, new BlockMiningProperties(0.8, ToolType.PICKAXE, ToolTier.WOOD));
      PROPERTIES.put(Material.GRASS_PATH, new BlockMiningProperties(0.6, ToolType.SHOVEL, ToolTier.WOOD, true));
      PROPERTIES.put(Material.FROSTED_ICE, new BlockMiningProperties(0.5, ToolType.PICKAXE, ToolTier.WOOD, true));
   }

   private static final class BlockMiningProperties {
      private final double hardness;
      private final ToolType toolType;
      private final ToolTier toolTier;
      private final boolean breakableByHand;

      private BlockMiningProperties(double hardness, ToolType toolType, ToolTier toolTier, boolean breakableByHand) {
         this.hardness = hardness;
         this.toolType = toolType;
         this.toolTier = toolTier;
         this.breakableByHand = breakableByHand;
      }

      private BlockMiningProperties(double hardness, ToolType toolType, ToolTier toolTier) {
         this(hardness, toolType, toolTier, false);
      }

      private double getHardness() {
         return this.hardness;
      }

      private ToolType getToolType() {
         return this.toolType;
      }

      private ToolTier getToolTier() {
         return this.toolTier;
      }

      private boolean canBreakByHand() {
         return this.breakableByHand;
      }
   }
}
