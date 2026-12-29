package dev.forvisual;

import com.sun.management.OperatingSystemMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public final class Opt {
   public static final String[][] OPTIONS = new String[][]{
      {"renderDistance", "Render Distance"},
      {"simulationDistance", "Simulation Distance"},
      {"entityDistanceScaling", "Entity Distance"},
      {"framerateLimit", "Лимит FPS"},
      {"enableVsync", "VSync"},
      {"particles", "Частицы"},
      {"cloudStatus", "Облака"},
      {"entityShadows", "Тени сущностей"},
      {"ambientOcclusion", "Мягкое освещение"},
      {"weatherRadius", "Радиус погоды"},
      {"mipmapLevels", "Mipmap"},
      {"inactivityFpsLimit", "Экономия в фоне"},
      {"biomeBlendRadius", "Смешивание биомов"}
   };
   public static final String[] PROFILES = new String[]{"Potato PC", "Low-End PC", "Balanced", "High FPS", "High Quality"};
   private static final int[][] VALUES = new int[][]{{4, 5, 50, 260, 0}, {6, 5, 75, 60, 0}, {10, 8, 100, 120, 1}, {8, 5, 75, 260, 0}, {16, 12, 125, 260, 2}};
   public static final int[] history = new int[120];
   public static int head;
   private static int ticks;
   private static final String MODE = "__mode";
   public static final String[] MODES = new String[]{"LOW", "BALANCED", "HIGH QUALITY"};

   private static Object option(String name) throws ReflectiveOperationException {
      Options o = Minecraft.getInstance().options;
      return o.getClass().getMethod(name).invoke(o);
   }

   public static Object read(String name) {
      try {
         Object opt = option(name);
         return opt.getClass().getMethod("get").invoke(opt);
      } catch (Exception var21) {
         return null;
      }
   }

   private static void write(String name, Object value) {
      try {
         Object opt = option(name);
         opt.getClass().getMethod("set", Object.class).invoke(opt, value);
      } catch (Exception var31) {
         System.err.println("[ForVisual] option " + name + " unavailable: " + var31);
      }
   }

   private static void backup() {
      Map<String, String> saved = ForVisual.config.backup;
      boolean changed = false;

      for (String[] o : OPTIONS) {
         Object v = read(o[0]);
         if (v != null && !saved.containsKey(o[0])) {
            saved.put(o[0], v instanceof Enum<?> en ? en.name() : v.toString());
            changed = true;
         }
      }

      if (changed) {
         ForVisual.config.save();
      }
   }

   private static void done() {
      Minecraft.getInstance().options.save();
   }

   public static void step(String name, int dir) {
      Object v = read(name);
      if (v != null) {
         backup();
         if (v instanceof Boolean b) {
            write(name, !b);
         } else if (v instanceof Enum<?> en) {
            Object[] all = en.getDeclaringClass().getEnumConstants();
            write(name, all[Math.floorMod(en.ordinal() + dir, all.length)]);
         } else if (v instanceof Double d) {
            write(name, Math.clamp(d + dir * 0.25, 0.5, 5.0));
         } else if (v instanceof Integer i) {
            int next = switch (name) {
               case "framerateLimit" -> Math.clamp((long)(i + dir * 10), 10, 260);
               case "mipmapLevels" -> Math.clamp((long)(i + dir), 0, 4);
               case "weatherRadius" -> Math.clamp((long)(i + dir), 3, 10);
               case "biomeBlendRadius" -> Math.clamp((long)(i + dir), 0, 7);
               case "simulationDistance" -> Math.clamp((long)(i + dir), 5, 32);
               default -> Math.clamp((long)(i + dir), 2, 32);
            };
            write(name, next);
         }

         done();
      }
   }

   private static void level(String name, int level) {
      if (read(name) instanceof Enum<?> en) {
         Object[] all = en.getDeclaringClass().getEnumConstants();
         int i = name.equals("particles") ? 2 - level : level;
         write(name, all[Math.clamp((long)i, 0, all.length - 1)]);
      }
   }

   public static void profile(int i) {
      backup();
      ForVisual.config.backup.remove("__mode");
      int[] v = VALUES[i];
      write("renderDistance", v[0]);
      write("simulationDistance", v[1]);
      write("entityDistanceScaling", v[2] / 100.0);
      write("framerateLimit", v[3]);
      write("enableVsync", false);
      write("entityShadows", v[4] > 0);
      write("ambientOcclusion", v[4] > 0);
      write("weatherRadius", v[4] == 0 ? 5 : (v[4] == 1 ? 8 : 10));
      level("particles", v[4]);
      level("cloudStatus", v[4]);
      done();
   }

   public static void restore() {
      for (Entry<String, String> entry : ForVisual.config.backup.entrySet()) {
         Object now = read(entry.getKey());
         String s = entry.getValue();
         if (now instanceof Boolean) {
            write(entry.getKey(), Boolean.parseBoolean(s));
         } else if (now instanceof Integer) {
            write(entry.getKey(), Integer.parseInt(s));
         } else if (now instanceof Double) {
            write(entry.getKey(), Double.parseDouble(s));
         } else if (now instanceof Enum<?> en) {
            for (Object c : (Enum[])en.getDeclaringClass().getEnumConstants()) {
               if (((Enum)c).name().equals(s)) {
                  write(entry.getKey(), c);
               }
            }
         }
      }

      ForVisual.config.backup.clear();
      done();
      ForVisual.config.save();
   }

   public static int mode() {
      String s = ForVisual.config.backup.get("__mode");
      return s == null ? 0 : s.charAt(0) - 48;
   }

   private static Object desired(int m, String name, Object now, String base) {
      if (base == null) {
         return null;
      } else {
         int i = m - 1;
         if (now instanceof Integer) {
            int[] cap = switch (name) {
               case "renderDistance" -> new int[]{6, 10, 16};
               case "simulationDistance" -> new int[]{5, 8, 12};
               case "biomeBlendRadius" -> new int[]{0, 2, 5};
               case "weatherRadius" -> new int[]{5, 8, 10};
               default -> null;
            };
            return cap == null ? null : Math.min(Integer.parseInt(base), cap[i]);
         } else if (now instanceof Double) {
            return !name.equals("entityDistanceScaling") ? null : Math.min(Double.parseDouble(base), new double[]{0.5, 0.75, 1.25}[i]);
         } else if (now instanceof Boolean) {
            boolean b = Boolean.parseBoolean(base);
            if (!name.equals("enableVsync") && !name.equals("entityShadows")) {
               return name.equals("ambientOcclusion") && !FabricLoader.getInstance().isModLoaded("iris") ? m != 1 && b : null;
            } else {
               return m != 1 && b;
            }
         } else if (now instanceof Enum<?> en) {
            Object[] all = en.getDeclaringClass().getEnumConstants();
            if (name.equals("inactivityFpsLimit")) {
               return constant(all, "AFK");
            } else {
               Object old = constant(all, base);
               if (old == null) {
                  return null;
               } else {
                  String capName = null;
                  if (name.equals("particles")) {
                     capName = m == 1 ? "MINIMAL" : (m == 2 ? "DECREASED" : null);
                  }

                  if (name.equals("cloudStatus")) {
                     capName = m == 1 ? "OFF" : (m == 2 ? "FAST" : null);
                  }

                  Object cap = capName == null ? null : constant(all, capName);
                  if (cap != null) {
                     int a = ((Enum)old).ordinal();
                     int c = ((Enum)cap).ordinal();
                     return all[name.equals("particles") ? Math.max(a, c) : Math.min(a, c)];
                  } else {
                     return !name.equals("particles") && !name.equals("cloudStatus") ? null : old;
                  }
               }
            }
         } else {
            return null;
         }
      }
   }

   private static Object constant(Object[] all, String name) {
      for (Object c : all) {
         if (((Enum)c).name().equals(name)) {
            return c;
         }
      }

      return null;
   }

   private static String show(Object v) {
      if (v instanceof Boolean b) {
         return b ? "вкл" : "выкл";
      } else {
         return v instanceof Double d ? Math.round(d * 100.0) + "%" : String.valueOf(v).toLowerCase();
      }
   }

   public static List<String> optimize(int m) {
      List<String> report = new ArrayList<>();
      Runtime r = Runtime.getRuntime();
      long max = r.maxMemory() / 1048576L;
      report.add("Память игры: " + (r.totalMemory() - r.freeMemory()) / 1048576L + " из " + max + " MB, ядер: " + r.availableProcessors());
      if (max < 2000L) {
         report.add("Мало памяти: в лаунчере выделите 3-4 GB");
      }

      report.add(compatibility());
      backup();
      int changed = 0;

      for (String[] o : OPTIONS) {
         Object before = read(o[0]);
         Object want = desired(m, o[0], before, ForVisual.config.backup.get(o[0]));
         if (want != null && !want.equals(before)) {
            write(o[0], want);
            Object after = read(o[0]);
            if (after != null && !after.equals(before)) {
               report.add(o[1] + ": " + show(before) + " > " + show(after));
               changed++;
            } else {
               report.add(o[1] + ": не удалось изменить");
            }
         }
      }

      ForVisual.config.backup.put("__mode", Integer.toString(m));
      done();
      ForVisual.config.save();
      report.add("Изменено настроек: " + changed);
      report.add(m == 1 ? "Эффекты мода: облегчённые" : (m == 2 ? "Эффекты мода: ограничены умеренно" : "Эффекты мода: почти полные"));
      return report;
   }

   public static boolean matches() {
      int m = mode();
      if (m == 0) {
         return false;
      } else {
         for (String[] o : OPTIONS) {
            Object now = read(o[0]);
            Object want = desired(m, o[0], now, ForVisual.config.backup.get(o[0]));
            if (want != null && !want.equals(now)) {
               return false;
            }
         }

         return true;
      }
   }

   public static int recommend() {
      int cores = Runtime.getRuntime().availableProcessors();
      long mb = Runtime.getRuntime().maxMemory() / 1048576L;
      if (cores > 4 && mb >= 2000L) {
         return cores > 6 && mb >= 3000L ? 2 : 1;
      } else {
         return 0;
      }
   }

   public static String compatibility() {
      FabricLoader loader = FabricLoader.getInstance();
      StringBuilder s = new StringBuilder(
         "MC " + loader.getModContainer("minecraft").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?") + " Fabric"
      );

      for (String id : new String[]{"sodium", "lithium", "iris", "optifabric"}) {
         if (loader.isModLoaded(id)) {
            s.append(", ").append(id);
         }
      }

      return s.toString();
   }

   public static String cpu() {
      try {
         OperatingSystemMXBean bean = (OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean();
         double load = bean.getProcessCpuLoad();
         return load < 0.0 ? "нет данных" : Math.round(load * 100.0) + "%";
      } catch (Throwable var31) {
         return "недоступно";
      }
   }

   public static void tick(Minecraft mc) {
      if (++ticks % 5 == 0) {
         history[head++ % history.length] = mc.getFps();
      }
   }
}
