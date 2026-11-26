package me.konsolas.aac.gui.admin;

import java.util.HashMap;
import java.util.Map;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.gui.GUIBase;
import me.konsolas.aac.util.general.MapUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.SkullType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

public class PlayerViolationsGUI extends GUIBase {
   public PlayerViolationsGUI(AAC plugin, Player player) {
      super(player, plugin, 54, "§6AAC: Manage player");
      Map<String, Integer> violationTotals = new HashMap<>();
      int count = 0;

      for (Player online : Bukkit.getServer().getOnlinePlayers()) {
         if (++count >= 54) {
            break;
         }

         violationTotals.put(online.getName(), 0);

         for (HackType hackType : HackType.values()) {
            if (this.plugin.checkManager.isCheckEnabled(hackType)) {
               violationTotals.put(
                  online.getName(),
                  violationTotals.get(online.getName()) + this.plugin.checkManager.getCheck(hackType).getRecentViolationCount(online)
               );
            }
         }
      }

      Map<String, Integer> sortedViolations = MapUtil.sortByValueDescending(violationTotals);
      int slot = 0;

      for (Map.Entry<String, Integer> entry : sortedViolations.entrySet()) {
         this.setSlotItem(
            slot++,
            createPlayerHead(Bukkit.getPlayer(entry.getKey()), entry.getKey()),
            slot,
            entry.getKey(),
            this.createLore("VL: " + entry.getValue(), "/")
         );
      }

      player.openInventory(this.inventory);
   }

   private static ItemStack createPlayerHead(Player player, String displayName) {
      ItemStack item = new ItemStack(Material.SKULL_ITEM, 1, (short) SkullType.PLAYER.ordinal());
      SkullMeta meta = (SkullMeta) item.getItemMeta();
      meta.setOwner(player.getName());
      meta.setDisplayName(displayName);
      item.setItemMeta(meta);
      return item;
   }

   @Override
   protected void onSlotClick(int actionId) {
   }
}
