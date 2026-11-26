package me.konsolas.aac.util.blocks;

public enum ToolTier {
   WOOD(1),
   GOLD(1),
   STONE(2),
   IRON(3),
   DIAMOND(4),
   NA(0);

   private final int level;

   ToolTier(int level) {
      this.level = level;
   }

   public static boolean isRightLevel(ToolTier required, ToolTier held) {
      return held.level >= required.level;
   }
}
