package dev.forvisual;

public enum Module {
   FPS("FPS", "HUD"),
   CPS("CPS", "HUD"),
   XYZ("Координаты", "HUD"),
   SPEED("Скорость", "HUD"),
   DIRECTION("Направление", "HUD"),
   ARMOR("Броня", "HUD"),
   EFFECTS("Зелья", "HUD"),
   KEYSTROKES("Keystrokes", "HUD"),
   PING("Пинг", "HUD"),
   TIME("Время", "HUD"),
   BIOME("Биом", "HUD"),
   FULLBRIGHT("Fullbright", "Визуал"),
   CROSSHAIR("Прицел", "Визуал"),
   DAMAGE_TINT("Damage Tint", "Визуал"),
   TOGGLE_SPRINT("Auto Sprint", "Утилиты"),
   TOTEMS("Тотемы", "HUD"),
   ARROWS("Стрелы", "HUD"),
   MEMORY("Память", "HUD"),
   SESSION("Сессия", "HUD"),
   LOW_ARMOR("Armor Alert", "Визуал"),
   MENU_HUD("Главное меню", "Визуал"),
   ELYTRA_SWAP("Elytra Swap [G]", "Утилиты"),
   ZOOM("Zoom [C]", "Утилиты"),
   WATERMARK("Watermark", "HUD"),
   ARRAYLIST("Список функций", "HUD"),
   INVENTORY("Инвентарь", "HUD"),
   TARGET("Target HUD", "HUD"),
   HOTKEYS("Hotkeys", "HUD"),
   TRAIL("Trails", "Визуал"),
   JUMP_CIRCLE("Jump Circle", "Визуал"),
   HIT_PARTICLES("Hit Particles", "Визуал"),
   PARTICLES("Частицы в меню", "Визуал"),
   CHINA_HAT("Конус-шляпа", "Визуал"),
   TARGET_ESP("Target ESP", "Визуал"),
   HIT_BUBBLE("Hit Bubble", "Визуал"),
   NIMBUS("Нимб", "Визуал"),
   WORLD_PARTICLES("Частицы в мире", "Визуал"),
   COMBO("Combo", "HUD");

   public final String title;
   public final String category;

   private Module(String title, String category) {
      this.title = title;
      this.category = category;
   }

   public boolean isHud() {
      return this.category.equals("HUD");
   }
}
