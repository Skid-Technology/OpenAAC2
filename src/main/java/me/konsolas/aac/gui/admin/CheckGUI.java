package me.konsolas.aac.gui.admin;

import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.gui.GUIBase;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class CheckGUI extends GUIBase {
   public CheckGUI(AAC plugin, Player player) {
      super(player, plugin, calculateInventorySize(HackType.values().length), "§6AAC: Manage checks");

      for (HackType hackType : HackType.values()) {
         if (this.plugin.checkManager.isCheckEnabled(hackType)) {
            this.setSlotItem(
               hackType.getId(),
               new ItemStack(Material.EMERALD_BLOCK),
               hackType.getId(),
               hackType.toString(),
               this.createLore("Click to disable the /" + hackType.getName() + " check.", "/")
            );
         } else {
            this.setSlotItem(
               hackType.getId(),
               new ItemStack(Material.REDSTONE_BLOCK),
               hackType.getId(),
               hackType.toString(),
               this.createLore("Click to enable the /" + hackType.getName() + " check.", "/")
            );
         }
      }

      player.openInventory(this.inventory);
   }

   private static int calculateInventorySize(int itemCount) {
      if (itemCount <= 0) {
         return 9;
      }

      int rows = (int) Math.ceil(itemCount / 9.0);
      return rows > 5 ? 54 : rows * 9;
   }

   @Override
   protected void onSlotClick(int actionId) {
      for (HackType hackType : HackType.values()) {
         if (hackType.getId() == actionId) {
            if (this.plugin.checkManager.isCheckEnabled(hackType)) {
               this.plugin.checkManager.disableCheck(hackType, false);
               this.plugin.logger.log("Check " + hackType + " was disabled by " + this.getPlayer().getName());
            } else {
               this.plugin.checkManager.enableCheck(hackType, false);
               this.plugin.logger.log("Check " + hackType + " was enabled by " + this.getPlayer().getName());
            }

            return;
         }
      }
   }
}
