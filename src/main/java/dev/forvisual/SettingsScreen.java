package dev.forvisual;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class SettingsScreen extends Screen {
   private static final String[] TABS = new String[]{"Kill FX", "Частицы", "Прицел", "Эффекты", "Пресеты", "Оптимизация", "Монитор", "Мир", "HUD"};
   private static final int ROW = 16;
   private static final int TOP = 26;
   private final Screen parent;
   private int tab;
   private int scroll;
   private Fx.Setting dragging;
   private String selected;
   private String typing;
   private long nextPreview;

   public SettingsScreen(Screen parent, String open) {
      this(parent);
      this.tab = Math.max(0, java.util.Arrays.asList(TABS).indexOf(open));
   }

   public SettingsScreen(Screen parent) {
      super(Component.literal("ForVisual Settings"));
      this.parent = parent;
   }

   private int w() {
      return Math.min(260, this.width - 110);
   }

   private int x() {
      return 6;
   }

   private int visible() {
      return Math.max(3, (this.height - 26 - 8) / 16);
   }

   private static SettingsScreen.Row button(String label, Runnable run) {
      return new SettingsScreen.Row(label, "", null, run, run);
   }

   private List<SettingsScreen.Row> rows() {
      ArrayList<SettingsScreen.Row> list = new ArrayList<>();
      Config c = ForVisual.config;
      String name = TABS[this.tab];
      if (name.equals("Пресеты")) {
         list.add(button("Экспорт настроек в файл", () -> exportFile(c)));
         list.add(button("Импорт настроек из файла", () -> importFile(c)));

         for (String p : Config.BUILTIN) {
            list.add(button("Загрузить: " + p, () -> c.builtin(p)));
         }

         list.add(button("+ Сохранить текущий как новый", () -> this.selected = c.savePreset()));

         for (String p : c.presets.keySet()) {
            list.add(new SettingsScreen.Row((p.equals(this.selected) ? "> " : "") + p, "выбрать", null, () -> this.selected = p, () -> this.selected = p));
         }

         if (this.selected != null && c.presets.containsKey(this.selected)) {
            list.add(button("Загрузить выбранный", () -> c.loadPreset(this.selected)));
            list.add(button("Перезаписать выбранный", () -> c.presets.put(this.selected, c.snapshot())));
            list.add(button(this.typing == null ? "Переименовать" : "Имя: " + this.typing + "_ (Enter)", () -> this.typing = ""));
            list.add(button("Удалить выбранный", () -> c.presets.remove(this.selected)));
         }
      } else if (name.equals("Оптимизация")) {
         for (int n = 0; n < Opt.PROFILES.length; n++) {
            final int i = n;
            list.add(button("Профиль: " + Opt.PROFILES[i], () -> Opt.profile(i)));
         }

         int best = Opt.recommend();
         list.add(button("Авто: " + Opt.PROFILES[best], () -> Opt.profile(best)));
         list.add(button(c.backup.isEmpty() ? "Вернуть исходные (нет изменений)" : "Вернуть исходные настройки", Opt::restore));

         for (String[] o : Opt.OPTIONS) {
            Object v = Opt.read(o[0]);
            String text = v == null
               ? "недоступно"
               : (v instanceof Boolean b ? (b ? "вкл" : "выкл") : (v instanceof Double d ? Math.round(d * 100.0) + "%" : v.toString().toLowerCase()));
            list.add(new SettingsScreen.Row(o[1], text, null, () -> Opt.step(o[0], -1), () -> Opt.step(o[0], 1)));
         }

         list.add(button(Opt.compatibility(), () -> {}));
      } else if (!name.equals("Монитор")) {
         for (Fx.Setting s : Fx.ALL) {
            if (s.tab().equals(name)) {
               int v = Fx.get(s.key());
               list.add(new SettingsScreen.Row(s.label(), s.type() == 't' ? (v != 0 ? "вкл" : "выкл") : String.valueOf(v), s, null, null));
            }
         }

         if (name.equals("Прицел")) {
            boolean on = c.get(Module.CROSSHAIR).enabled;
            list.add(
               0,
               new SettingsScreen.Row(
                  "Свой прицел", on ? "вкл" : "выкл", null, () -> c.get(Module.CROSSHAIR).enabled = !on, () -> c.get(Module.CROSSHAIR).enabled = !on
               )
            );
            list.add(button("Загрузить свой дизайн из файла", Fx::loadDesign));
         }

         list.add(button("Сбросить этот раздел", () -> Fx.ALL.stream().filter(sx -> sx.tab().equals(name)).forEach(sx -> c.values.remove(sx.key()))));
      }

      return list;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      Config c = ForVisual.config;
      g.fill(0, 0, this.width, this.height, this.minecraft.level == null ? -16316660 : -1879048192);
      int tw = (this.width - 8) / TABS.length;

      for (int i = 0; i < TABS.length; i++) {
         Hud.panel(g, 4 + i * tw, 4, tw - 2, 18, i == this.tab ? c.accent() : -266856414);
         g.centeredText(this.font, this.font.plainSubstrByWidth(TABS[i], tw - 6), 4 + i * tw + tw / 2, 9, -1);
      }

      if (TABS[this.tab].equals("Монитор")) {
         this.monitor(g);
      } else {
         List<SettingsScreen.Row> list = this.rows();
         this.scroll = Math.clamp((long)this.scroll, 0, Math.max(0, list.size() - this.visible()));

         for (int i = 0; i < this.visible() && i + this.scroll < list.size(); i++) {
            SettingsScreen.Row r = list.get(i + this.scroll);
            int y = 26 + i * 16;
            Hud.panel(g, this.x(), y, this.w(), 14, -267382760);
            g.text(this.font, this.font.plainSubstrByWidth(r.label(), this.w() - (r.value().isEmpty() ? 10 : 90)), this.x() + 5, y + 3, -1, false);
            Fx.Setting s = r.setting();
            if (s != null && s.type() != 't') {
               int bx = this.x() + this.w() - 86;
               g.fill(bx, y + 6, bx + 60, y + 8, -13290177);
               int knob = bx + (Fx.get(s.key()) - s.min()) * 58 / (s.max() - s.min());
               g.fill(knob, y + 3, knob + 3, y + 11, s.type() == 'c' ? Fx.color(s.key(), 255) : c.accent());
            }

            g.text(this.font, r.value(), this.x() + this.w() - 4 - this.font.width(r.value()), y + 3, c.accent(), false);
         }

         int px = this.x() + this.w() + (this.width - this.x() - this.w()) / 2;
         int py = this.height / 2;
         if (this.tab == 2) {
            Fx.crosshair(g, px, py);
         }

         if (this.tab == 1) {
            Fx.particles(g);
         }

         if (this.tab == 0) {
            if (System.currentTimeMillis() > this.nextPreview && this.minecraft.player != null) {
               LocalPlayer p = this.minecraft.player;
               Vec3 look = p.getLookAngle();
               Fx.kill(this.minecraft, p.getX() + look.x * 3.0, p.getY(), p.getZ() + look.z * 3.0);
               this.nextPreview = System.currentTimeMillis() + 3500L;
            }

            Fx.overlay(g);
            if (this.minecraft.player == null) {
               g.centeredText(this.font, "Превью в мире", px, py, -8355696);
            }
         }

         if (this.tab == 3) {
            Fx.overlay(g);
         }
      }
   }

   private static java.nio.file.Path transfer() {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("forvisual-export.json");
   }

   private static void exportFile(Config c) {
      try {
         java.nio.file.Files.write(transfer(), java.util.List.of(c.snapshot()));
      } catch (java.io.IOException e) {
         System.err.println("[ForVisual] export failed: " + e);
      }
   }

   private static void importFile(Config c) {
      try {
         c.presets.put("Импорт", String.join("\n", java.nio.file.Files.readAllLines(transfer())));
         c.loadPreset("Импорт");
      } catch (Exception e) {
         c.presets.remove("Импорт");
         System.err.println("[ForVisual] import failed: " + e);
      }
   }

   private void monitor(GuiGraphicsExtractor g) {
      int sum = 0;
      int count = 0;

      for (int v : Opt.history) {
         if (v > 0) {
            sum += v;
            count++;
         }
      }

      int fps = this.minecraft.getFps();
      int avg = count == 0 ? fps : sum / count;
      Runtime r = Runtime.getRuntime();
      String state = avg >= 60 ? "отлично" : (avg >= 30 ? "нормально" : "низкий FPS");
      String[] lines = new String[]{
         "FPS: " + fps + "   средний: " + avg,
         String.format("Кадр: %.1f мс", 1000.0F / Math.max(1, fps)),
         "RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576L + " / " + r.maxMemory() / 1048576L + " MB",
         "CPU (игра): " + Opt.cpu(),
         "GPU: загрузка недоступна",
         "Состояние: " + state
      };

      for (int i = 0; i < lines.length; i++) {
         g.text(this.font, lines[i], 8, 26 + i * 11, -1, true);
      }

      int bottom = this.height - 8;
      int max = 60;

      for (int vx : Opt.history) {
         max = Math.max(max, vx);
      }

      int h = Math.max(20, bottom - 26 - 72);
      int step = Math.max(1, (this.width - 16) / Opt.history.length);

      for (int i = 0; i < Opt.history.length; i++) {
         int vx = Opt.history[(Opt.head + i) % Opt.history.length];
         g.fill(8 + i * step, bottom - vx * h / max, 8 + i * step + step, bottom, ForVisual.config.accent());
      }
   }

   private void slide(double mx) {
      int bx = this.x() + this.w() - 86;
      double part = Math.clamp((mx - bx) / 58.0, 0.0, 1.0);
      ForVisual.config.values.put(this.dragging.key(), this.dragging.min() + (int)Math.round(part * (this.dragging.max() - this.dragging.min())));
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mx = event.x();
      double my = event.y();
      if (my < 26.0) {
         this.tab = Math.clamp((long)((int)(mx - 4.0) / ((this.width - 8) / TABS.length)), 0, TABS.length - 1);
         this.scroll = 0;
         this.typing = null;
         return true;
      } else {
         List<SettingsScreen.Row> list = this.rows();
         int i = (int)(my - 26.0) / 16 + this.scroll;
         if (!TABS[this.tab].equals("Монитор") && !(mx < this.x()) && !(mx >= this.x() + this.w()) && i < list.size()) {
            SettingsScreen.Row r = list.get(i);
            Fx.Setting s = r.setting();
            if (s == null) {
               (mx < this.x() + this.w() / 2 ? r.left() : r.right()).run();
            } else if (s.type() == 't') {
               ForVisual.config.values.put(s.key(), Fx.is(s.key()) ? 0 : 1);
            } else {
               this.dragging = s;
               this.slide(mx);
            }

            return true;
         } else {
            return false;
         }
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (this.dragging == null) {
         return false;
      } else {
         this.slide(event.x());
         return true;
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      this.dragging = null;
      return super.mouseReleased(event);
   }

   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      this.scroll = this.scroll - (int)Math.signum(sy) * 2;
      return true;
   }

   public boolean charTyped(CharacterEvent event) {
      if (this.typing != null && this.typing.length() < 20) {
         this.typing = this.typing + Character.toString(event.codepoint());
      }

      return true;
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.typing != null) {
         if (event.key() == 259 && !this.typing.isEmpty()) {
            this.typing = this.typing.substring(0, this.typing.length() - 1);
         }

         if (event.key() == 257) {
            Map<String, String> presets = ForVisual.config.presets;
            if (!this.typing.isBlank() && !presets.containsKey(this.typing) && presets.containsKey(this.selected)) {
               presets.put(this.typing, presets.remove(this.selected));
               this.selected = this.typing;
            }

            this.typing = null;
         }

         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   public void removed() {
      ForVisual.config.save();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private record Row(String label, String value, Fx.Setting setting, Runnable left, Runnable right) {
   }
}
