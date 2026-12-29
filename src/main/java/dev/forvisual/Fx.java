package dev.forvisual;

import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;

public final class Fx {
   public static final List<Fx.Setting> ALL = new ArrayList<>();
   private static final long[] until;
   private static final String[] KILL;
   private static LivingEntity target;
   private static float lastHealth;
   private static long trackUntil;
   private static long damageUntil;
   private static float damage;
   private static List<String> design;
   private static final HashMap<String, Integer> DEFAULTS = new HashMap<>();

   private static void on(String tab, String key, String label, int def) {
      ALL.add(new Fx.Setting(tab, key, label, 't', 0, 1, def));
   }

   private static void num(String tab, String key, String label, int min, int max, int def) {
      ALL.add(new Fx.Setting(tab, key, label, 's', min, max, def));
   }

   private static void col(String tab, String key, int def) {
      ALL.add(new Fx.Setting(tab, key, "Цвет (0 = тема)", 'c', 0, 360, def));
   }

   public static int get(String key) {
      Integer v = ForVisual.config.values.get(key);
      if (v != null) {
         return v;
      } else {
         Integer def = DEFAULTS.get(key);
         if (def == null) {
            for (Fx.Setting s : ALL) {
               DEFAULTS.put(s.key(), s.def());
            }

            def = DEFAULTS.get(key);
         }

         return def == null ? 0 : def;
      }
   }

   public static boolean is(String key) {
      return get(key) != 0;
   }

   public static int color(String key, int alpha) {
      int hue = get(key);
      int rgb = hue == 0 ? ForVisual.config.accent() : Color.HSBtoRGB(hue / 360.0F, 0.85F, 1.0F);
      return alpha << 24 | rgb & 16777215;
   }

   public static void attacked(LivingEntity e) {
      if (e != target) {
         lastHealth = e.getHealth();
      }

      target = e;
      trackUntil = System.currentTimeMillis() + 4000L;
   }

   public static void tick(Minecraft mc) {
      if (target != null) {
         if (mc.level != null && System.currentTimeMillis() <= trackUntil) {
            float health = target.getHealth();
            if (health < lastHealth) {
               damage = lastHealth - health;
               damageUntil = System.currentTimeMillis() + 800L;
            }

            lastHealth = health;
            if (target.isDeadOrDying()) {
               kill(mc, target.getX(), target.getY(), target.getZ());
               target = null;
            }
         } else {
            target = null;
         }
      }
   }

   public static void kill(Minecraft mc, double x, double y, double z) {
      long now = System.currentTimeMillis();

      for (int i = 0; i < KILL.length; i++) {
         if (is(KILL[i])) {
            until[i] = now + get(KILL[i] + "Time") * 100L;
         }
      }

      ClientLevel level = mc.level;
      if (level != null) {
         if (is("kp")) {
            DustParticleOptions dust = new DustParticleOptions(color("kpColor", 255), get("kpSize") / 4.0F);

            for (int ix = 0; ix < get("kpSize") * 12; ix++) {
               level.addParticle(dust, x + Math.random() - 0.5, y + Math.random() * 2.0, z + Math.random() - 0.5, 0.0, 0.0, 0.0);
            }
         }

         if (is("kl")) {
            DustParticleOptions dust = new DustParticleOptions(color("klColor", 255), get("klSize") / 5.0F);
            double dx = 0.0;
            double dz = 0.0;

            for (double h = 0.0; h < 8.0; h += 0.15) {
               if (Math.random() < 0.15) {
                  dx += Math.random() - 0.5;
                  dz += Math.random() - 0.5;
               }

               level.addParticle(dust, x + dx * 0.4, y + h, z + dz * 0.4, 0.0, 0.0, 0.0);
            }
         }

         if (is("ke")) {
            for (int ix = 0; ix < get("keSize"); ix++) {
               level.addParticle(ParticleTypes.EXPLOSION, x + Math.random() - 0.5, y + 1.0, z + Math.random() - 0.5, 0.0, 0.0, 0.0);
            }
         }
      }
   }

   private static void edges(GuiGraphicsExtractor g, int rgb, int power) {
      if (Opt.mode() == 1) {
         power = Math.min(power, 3);
      }

      for (int i = 0; i < power * 2; i++) {
         int c = Math.max(0, 90 - i * 90 / (power * 2)) << 24 | rgb & 16777215;
         g.fill(i, i, g.guiWidth() - i, i + 1, c);
         g.fill(i, g.guiHeight() - i - 1, g.guiWidth() - i, g.guiHeight() - i, c);
         g.fill(i, i + 1, i + 1, g.guiHeight() - i - 1, c);
         g.fill(g.guiWidth() - i - 1, i + 1, g.guiWidth() - i, g.guiHeight() - i - 1, c);
      }
   }

   public static void overlay(GuiGraphicsExtractor g) {
      long now = System.currentTimeMillis();
      int cx = g.guiWidth() / 2;
      int cy = g.guiHeight() / 2;
      if (is("vTint")) {
         g.fill(0, 0, g.guiWidth(), g.guiHeight(), color("vTintColor", get("vTintPower") * 255 / 100));
      }

      if (is("pOn")) {
         particles(g);
      }

      if (is("vGlow")) {
         edges(g, ForVisual.config.accent(), 6);
      }

      if (now < until[3]) {
         edges(g, color("kgColor", 255), get("kgSize") * 2);
      }

      if (now < until[1]) {
         g.fill(0, 0, g.guiWidth(), g.guiHeight(), color("klColor", 40));
      }

      if (now < until[2]) {
         edges(g, color("keColor", 255), get("keSize"));
      }

      if (now < until[4]) {
         int c = color("khColor", 255);
         int n = get("khSize") + 3;

         for (int i = 3; i < n; i++) {
            for (int sx = -1; sx <= 1; sx += 2) {
               for (int sy = -1; sy <= 1; sy += 2) {
                  g.fill(cx + sx * i, cy + sy * i, cx + sx * i + 1, cy + sy * i + 1, c);
               }
            }
         }
      }

      if (is("vDamage") && now < damageUntil) {
         g.text(Minecraft.getInstance().font, String.format("-%.1f", damage), cx + 14, cy - 6 - (int)((800L - damageUntil + now) / 50L), -43691, true);
      }
   }

   public static void particles(GuiGraphicsExtractor g) {
      long t = System.currentTimeMillis();
      int size = get("pSize");
      int speed = get("pSpeed");
      int shape = get("pShape");
      long life = get("pLife") * 1000L;
      int mode = Opt.mode();
      int amount = Math.min(get("pAmount"), mode == 1 ? 20 : (mode == 2 ? 60 : (mode == 3 ? 120 : 200)));
      boolean glow = mode != 1 && is("pGlow");
      boolean trail = mode != 1 && is("pTrail");
      boolean rotate = mode != 1 && is("pRotate");

      for (int i = 0; i < amount; i++) {
         long age = (t + i * 7919L) % life;
         int x = (int)((i * 97L + t * speed / 600L) % (g.guiWidth() + 1));
         int y = (int)((i * 53L + age * speed * (3 + i % 3) / 600L) % (g.guiHeight() + 1));
         float fade = Math.min(1.0F, (float)Math.min(age, life - age) / 500.0F);
         int alpha = (int)(get("pAlpha") * 2.55F * fade);
         if (alpha >= 4) {
            int c = color("pColor", alpha);
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            if (rotate) {
               g.pose().rotate((float)(t % 6283L) / 1000.0F + i);
            }

            if (glow) {
               g.fill(-size, -size, size * 2, size * 2, color("pColor", alpha / 5));
            }

            if (trail) {
               g.fill(0, -size * 4, 1, 0, color("pColor", alpha / 3));
            }

            switch (shape) {
               case 1:
                  g.fill(-size, 0, size + 1, 1, c);
                  g.fill(0, -size, 1, size + 1, c);
                  break;
               case 2:
                  for (int r = -size; r <= size; r++) {
                     g.fill(-(size - Math.abs(r)), r, size - Math.abs(r) + 1, r + 1, c);
                  }
                  break;
               case 3:
                  g.fill(0, -size, 1, size * 2, c);
                  break;
               default:
                  g.fill(0, 0, size, size, c);
            }

            g.pose().popMatrix();
         }
      }
   }

   public static boolean loadDesign() {
      try {
         Path file = FabricLoader.getInstance().getConfigDir().resolve("forvisual-crosshair.txt");
         if (!Files.exists(file)) {
            Files.write(file, design);
            return false;
         } else {
            List<String> lines = Files.readAllLines(file);
            design = lines.subList(0, Math.min(32, lines.size()));
            return true;
         }
      } catch (Exception var21) {
         return false;
      }
   }

   private static void bar(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
      if (is("cOutline")) {
         g.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, color & 0xFF000000);
      }

      g.fill(x1, y1, x2, y2, color);
   }

   public static void crosshair(GuiGraphicsExtractor g, int cx, int cy) {
      int c = color("cColor", get("cAlpha") * 255 / 100);
      int s = get("cSize");
      int th = get("cThick");
      int gap = get("cGap");
      int style = get("cStyle");
      LocalPlayer p = Minecraft.getInstance().player;
      if (is("cDynamic") && p != null) {
         gap += (int)Math.min(8.0, p.getDeltaMovement().horizontalDistance() * 25.0);
      }

      int o = th / 2;
      if (style == 1) {
         int r = s + gap;

         for (int i = 0; i < 48; i++) {
            double a = Math.PI * i / 24.0;
            int x = cx + (int)Math.round(Math.cos(a) * r);
            int y = cy + (int)Math.round(Math.sin(a) * r);
            g.fill(x, y, x + th, y + th, c);
         }
      } else if (style == 3) {
         for (int row = 0; row < design.size(); row++) {
            String line = design.get(row);

            for (int i = 0; i < Math.min(32, line.length()); i++) {
               if (line.charAt(i) == '#') {
                  int x = cx - line.length() / 2 + i;
                  int y = cy - design.size() / 2 + row;
                  g.fill(x, y, x + 1, y + 1, c);
               }
            }
         }
      } else {
         bar(g, cx - gap - s, cy - o, cx - gap, cy - o + th, c);
         bar(g, cx + gap + 1, cy - o, cx + gap + s + 1, cy - o + th, c);
         if (style != 2) {
            bar(g, cx - o, cy - gap - s, cx - o + th, cy - gap, c);
         }

         bar(g, cx - o, cy + gap + 1, cx - o + th, cy + gap + s + 1, c);
      }

      if (is("cDot")) {
         bar(g, cx - o, cy - o, cx - o + th, cy - o + th, c);
      }
   }

   static {
      String[][] kill = new String[][]{{"kp", "Particle"}, {"kl", "Lightning"}, {"ke", "Explosion"}, {"kg", "Glow"}, {"kh", "Hit Marker"}};

      for (String[] k : kill) {
         on("Kill FX", k[0], k[1] + " Effect", !k[0].equals("kp") && !k[0].equals("kh") ? 0 : 1);
         col("Kill FX", k[0] + "Color", 0);
         num("Kill FX", k[0] + "Size", "Размер / сила", 1, 10, 5);
         num("Kill FX", k[0] + "Time", "Длительность, 0.1 с", 2, 30, 8);
      }

      String p = "Частицы";
      on(p, "pOn", "Частицы на экране в игре", 0);
      col(p, "pColor", 0);
      num(p, "pSize", "Размер", 1, 8, 2);
      num(p, "pAmount", "Количество", 5, 200, 60);
      num(p, "pSpeed", "Скорость", 1, 20, 5);
      num(p, "pAlpha", "Непрозрачность %", 10, 100, 60);
      num(p, "pLife", "Время жизни, с", 1, 20, 8);
      on(p, "pGlow", "Свечение", 0);
      on(p, "pTrail", "След", 0);
      on(p, "pRotate", "Вращение", 0);
      num(p, "pShape", "Форма: квадрат/крест/ромб/черта", 0, 3, 0);
      String c = "Прицел";
      num(c, "cStyle", "Стиль: крест/круг/T/свой", 0, 3, 0);
      col(c, "cColor", 0);
      num(c, "cSize", "Размер", 1, 20, 5);
      num(c, "cThick", "Толщина", 1, 5, 1);
      num(c, "cGap", "Зазор", 0, 12, 2);
      num(c, "cAlpha", "Непрозрачность %", 10, 100, 100);
      on(c, "cOutline", "Обводка", 1);
      on(c, "cDot", "Точка в центре", 0);
      on(c, "cDynamic", "Динамический", 0);
      String v = "Эффекты";
      on(v, "vDamage", "Числа урона", 1);
      on(v, "vRgb", "RGB тема", 0);
      on(v, "vGlow", "Свечение краёв экрана", 0);
      on(v, "vTint", "Цветокоррекция (оверлей)", 0);
      col(v, "vTintColor", 30);
      num(v, "vTintPower", "Сила коррекции %", 1, 40, 10);
      String w = "Мир";
      ALL.add(new Fx.Setting(w, "chColor", "Шляпа: цвет (0 = тема)", 'c', 0, 360, 0));
      num(w, "chSize", "Шляпа: радиус", 3, 12, 6);
      ALL.add(new Fx.Setting(w, "teColor", "Target ESP: цвет", 'c', 0, 360, 0));
      num(w, "teSize", "Target ESP: радиус", 4, 15, 7);
      ALL.add(new Fx.Setting(w, "hbColor", "Hit Bubble: цвет", 'c', 0, 360, 190));
      num(w, "hbSize", "Hit Bubble: радиус", 5, 20, 10);
      ALL.add(new Fx.Setting(w, "nbColor", "Нимб: цвет", 'c', 0, 360, 50));
      num(w, "nbSize", "Нимб: радиус", 2, 10, 4);
      ALL.add(new Fx.Setting(w, "wpColor", "Частицы: цвет", 'c', 0, 360, 0));
      num(w, "wpAmount", "Частицы в мире: плотность", 1, 20, 6);
      String u = "HUD";
      num(u, "uiScale", "Размер HUD, %", 50, 200, 100);
      num(u, "uiAnim", "Анимация меню, мс (0 = выкл)", 0, 800, 220);
      until = new long[5];
      KILL = new String[]{"kp", "kl", "ke", "kg", "kh"};
      design = List.of("#...#", ".#.#.", "..#..", ".#.#.", "#...#");
   }

   public record Setting(String tab, String key, String label, char type, int min, int max, int def) {
   }
}
