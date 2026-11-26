package me.konsolas.aac.util.blocks;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

public class MiningTool {
   private final ToolType toolType;
   private final ToolTier toolTier;
   private final int efficiencyLevel;

   public MiningTool(ToolType toolType, ToolTier toolTier, int efficiencyLevel) {
      this.toolType = toolType;
      this.toolTier = toolTier;
      this.efficiencyLevel = efficiencyLevel;
   }

   public MiningTool(ItemStack itemStack) {
      if (itemStack == null) {
         itemStack = new ItemStack(Material.AIR);
      }

      switch (itemStack.getType()) {
         case WOOD_PICKAXE:
         case GOLD_PICKAXE:
         case STONE_PICKAXE:
         case IRON_PICKAXE:
         case DIAMOND_PICKAXE:
            this.toolType = ToolType.PICKAXE;
            break;
         case WOOD_AXE:
         case GOLD_AXE:
         case STONE_AXE:
         case IRON_AXE:
         case DIAMOND_AXE:
            this.toolType = ToolType.AXE;
            break;
         case WOOD_SPADE:
         case GOLD_SPADE:
         case STONE_SPADE:
         case IRON_SPADE:
         case DIAMOND_SPADE:
            this.toolType = ToolType.SHOVEL;
            break;
         case WOOD_SWORD:
         case GOLD_SWORD:
         case STONE_SWORD:
         case IRON_SWORD:
         case DIAMOND_SWORD:
         case SHEARS:
            this.toolType = ToolType.SHEARS;
            break;
         default:
            this.toolType = ToolType.NONE;
      }

      switch (itemStack.getType()) {
         case WOOD_PICKAXE:
         case WOOD_AXE:
         case WOOD_SPADE:
         case WOOD_SWORD:
            this.toolTier = ToolTier.WOOD;
            break;
         case GOLD_PICKAXE:
         case GOLD_AXE:
         case GOLD_SPADE:
         case GOLD_SWORD:
            this.toolTier = ToolTier.GOLD;
            break;
         case STONE_PICKAXE:
         case STONE_AXE:
         case STONE_SPADE:
         case STONE_SWORD:
            this.toolTier = ToolTier.STONE;
            break;
         case IRON_PICKAXE:
         case IRON_AXE:
         case IRON_SPADE:
         case IRON_SWORD:
            this.toolTier = ToolTier.IRON;
            break;
         case DIAMOND_PICKAXE:
         case DIAMOND_AXE:
         case DIAMOND_SPADE:
         case DIAMOND_SWORD:
            this.toolTier = ToolTier.DIAMOND;
            break;
         default:
            this.toolTier = ToolTier.NA;
      }

      this.efficiencyLevel = itemStack.getEnchantmentLevel(Enchantment.DIG_SPEED);
   }

   public ToolType getToolType() {
      return this.toolType;
   }

   public ToolTier getToolTier() {
      return this.toolTier;
   }

   public int getEfficiencyLevel() {
      return this.efficiencyLevel;
   }
}
