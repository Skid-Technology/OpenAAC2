package me.konsolas.aac.util;

import java.util.UUID;

public class PlayerIdentity {
   private final UUID uniqueId;
   private final String name;

   public PlayerIdentity(UUID uniqueId, String name) {
      this.uniqueId = uniqueId;
      this.name = name;
   }

   public UUID getUniqueId() {
      return this.uniqueId;
   }

   public String getName() {
      return this.name;
   }
}
