package dev.forvisual;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
   public static final int[] COLORS = new int[]{8154367, 5017087, 3789016, 6217866, 16757844, 16735370, 16777215};
   public Map<Module, Config.Entry> modules = new EnumMap<>(Module.class);
   public int opacity = 70;
   public int crosshairSize = 5;
   public int crosshairGap = 2;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public int theme = 0;
   public static final String[] THEME_NAMES = new String[]{"Фиолетовая гроза", "Глубокий океан", "Тайна леса", "Закат", "Нежный букет"};
   private static final int[][] THEMES = new int[][]{{10170623, 4927680}, {2130175, 2150592}, {3190848, 10543152}, {16732240, 16756784}, {16744640, 16765088}};
   public Map<String, Integer> values = new HashMap<>();
   public Map<String, String> presets = new LinkedHashMap<>();
   public Map<String, String> backup = new HashMap<>();
   public static final String[] BUILTIN = new String[]{"Default", "Minimal", "Neon", "Cyberpunk", "RGB", "Clean"};
   private static final Object[][] LAYOUT = new Object[][]{
      {Module.WATERMARK, 4, 4},
      {Module.FPS, 80, 4},
      {Module.TIME, 140, 4},
      {Module.XYZ, 4, 22},
      {Module.SPEED, 110, 22},
      {Module.PING, 4, 40},
      {Module.KEYSTROKES, 4, 60},
      {Module.EFFECTS, 4, 148},
      {Module.INVENTORY, 4, 180},
      {Module.ARMOR, 180, 190},
      {Module.TARGET, 240, 150},
      {Module.HOTKEYS, 280, 190}
   };

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("forvisual-v2.json");
   }

   public int accent() {
      Integer rgb = this.values.get("vRgb");
      return rgb != null && rgb != 0
         ? Color.HSBtoRGB((float)(System.currentTimeMillis() % 6000L) / 6000.0F, 0.8F, 1.0F)
         : 0xFF000000 | THEMES[this.theme % THEMES.length][0];
   }

   public String snapshot() {
      Config.Snapshot s = new Config.Snapshot();
      s.theme = this.theme;
      s.opacity = this.opacity;
      s.values = this.values;
      s.modules = this.modules;
      return GSON.toJson(s);
   }

   public String savePreset() {
      int n = 1;

      while (this.presets.containsKey("Custom " + n)) {
         n++;
      }

      this.presets.put("Custom " + n, this.snapshot());
      return "Custom " + n;
   }

   public void loadPreset(String name) {
      String json = this.presets.get(name);
      if (json != null) {
         Config.Snapshot s = (Config.Snapshot)GSON.fromJson(json, TypeToken.get(Config.Snapshot.class));
         this.theme = s.theme;
         this.opacity = s.opacity;
         this.values = new HashMap<>(s.values);
         this.modules = new EnumMap<>(Module.class);
         this.modules.putAll(s.modules);
      }
   }

   public void builtin(String name) {
      this.values.clear();
      this.modules.clear();
      this.theme = 0;
      this.opacity = 70;
      switch (name) {
         case "Minimal":
         case "Clean":
            for (Module m : Module.values()) {
               this.get(m).enabled = false;
            }

            this.get(Module.FPS).enabled = true;
            this.get(Module.MENU_HUD).enabled = true;
            if (name.equals("Clean")) {
               this.get(Module.XYZ).enabled = true;
               this.opacity = 40;
               this.theme = 4;
            }
            break;
         case "Neon":
            this.theme = 1;
            this.values.put("vGlow", 1);
            this.values.put("kg", 1);
            this.values.put("pOn", 1);
            this.values.put("pGlow", 1);
            break;
         case "Cyberpunk":
            this.theme = 3;
            this.values.put("vTint", 1);
            this.values.put("vTintColor", 300);
            this.values.put("kl", 1);
            break;
         case "RGB":
            this.values.put("vRgb", 1);
      }
   }

   public int accent2() {
      return 0xFF000000 | THEMES[this.theme % THEMES.length][1];
   }

   public static int themeColor(int i, int end) {
      return 0xFF000000 | THEMES[i][end];
   }

   public Config.Entry get(Module m) {
      return this.modules.computeIfAbsent(m, k -> {
         Config.Entry e = new Config.Entry();
         e.x = 80;
         e.y = 40 + k.ordinal() % 9 * 18;

         for (Object[] row : LAYOUT) {
            if (row[0] == k) {
               e.x = (Integer)row[1];
               e.y = (Integer)row[2];
               e.enabled = true;
            }
         }

         if (k == Module.ARRAYLIST || k == Module.MENU_HUD || k == Module.ELYTRA_SWAP || k == Module.ZOOM || k == Module.PARTICLES) {
            e.enabled = true;
         }

         return e;
      });
   }

   public static Config load() {
      try {
         if (Files.exists(file())) {
            Config c = (Config)GSON.fromJson(Files.readString(file()), Config.class);
            if (c != null && c.modules != null) {
               return c;
            }
         }
      } catch (Exception var11) {
         System.err.println("[ForVisual] config load failed: " + var11);
      }

      return new Config();
   }

   public void save() {
      try {
         Files.writeString(file(), GSON.toJson(this));
      } catch (Exception var2) {
         System.err.println("[ForVisual] config save failed: " + var2);
      }
   }

   public static final class Entry {
      public boolean enabled;
      public int x;
      public int y;
      public int color;
   }

   private static final class Snapshot {
      int theme;
      int opacity;
      Map<String, Integer> values;
      Map<Module, Config.Entry> modules;
   }
}
