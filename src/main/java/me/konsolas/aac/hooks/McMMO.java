package me.konsolas.aac.hooks;

import com.gmail.nossr50.api.AbilityAPI;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.PlayerViolationEvent;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;

public class McMMO extends Hook {
   public McMMO(AAC plugin) {
      super(plugin);
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void onPlayerViolation(PlayerViolationEvent event) {
      try {
         if (event.getPlayer() == null || !event.getPlayer().isOnline()) {
            return;
         }

         switch (event.getHackType()) {
            case ANGLE:
            case REACH:
            case KILLAURA:
               if (AbilityAPI.serratedStrikesEnabled(event.getPlayer()) || AbilityAPI.skullSplitterEnabled(event.getPlayer())) {
                  event.setCancelled(true);
               }

               for (Entity nearby : event.getPlayer().getNearbyEntities(7.0, 7.0, 7.0)) {
                  if (nearby instanceof LivingEntity && AbilityAPI.isBleeding((LivingEntity) nearby)) {
                     event.setCancelled(true);
                     return;
                  }
               }
               break;
            case NOSWING:
               if (AbilityAPI.isAnyAbilityEnabled(event.getPlayer())) {
                  event.setCancelled(true);
               }
               break;
            case FASTBREAK:
            case NUKER:
            case IMPOSSIBLEINTERACT:
            case PHASE:
               if (AbilityAPI.berserkEnabled(event.getPlayer())
                  || AbilityAPI.gigaDrillBreakerEnabled(event.getPlayer())
                  || AbilityAPI.superBreakerEnabled(event.getPlayer())
                  || AbilityAPI.treeFellerEnabled(event.getPlayer())) {
                  event.setCancelled(true);
               }
               break;
            default:
               break;
         }
      } catch (Exception ignored) {
      }
   }
}
