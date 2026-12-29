package dev.forvisual;

import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ClickGui extends Screen {
   private static final String[] COLUMNS = new String[]{"HUD", "Визуал", "Утилиты", "Темы"};
   private static final int ROW = 15;
   private static final int TOP = 30;
   private final Screen parent;
   private final int[] scroll = new int[3];
   private Module dragging;
   private int dragX;
   private int dragY;
   private final long opened = System.currentTimeMillis();
   private float hover;
   private String query = "";

   public ClickGui() {
      this(null);
   }

   public ClickGui(Screen parent) {
      super(Component.literal("ForVisual"));
      this.parent = parent;
   }

   private int buttonY() {
      return 30 + this.rows() * 15 + 24;
   }

   private boolean overButton(double mx, double my) {
      return mx >= this.width / 2 - 100 && mx < this.width / 2 + 100 && my >= this.buttonY() && my < this.buttonY() + 22;
   }

   private int columnWidth() {
      return Math.min(105, (this.width - 20) / 4 - 4);
   }

   private int columnX(int c) {
      return this.width / 2 - (this.columnWidth() + 4) * 2 + c * (this.columnWidth() + 4);
   }

   private int rows() {
      return Math.max(6, Math.min(12, (this.height - 30 - 50) / 15));
   }

   private List<Module> modules(int c) {
      return Arrays.stream(Module.values())
         .filter(m -> m.category.equals(COLUMNS[c]) && m.title.toLowerCase().contains(this.query.toLowerCase()))
         .toList();
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      Config c = ForVisual.config;
      g.fill(0, 0, this.width, this.height, this.minecraft.level == null ? -16316660 : -1879048192);
      Hud.particles(g);

      for (Module m : Module.values()) {
         if (m.isHud() && c.get(m).enabled) {
            Hud.scaled(g, m, true);
         }
      }

      int w = this.columnWidth();
      int h = this.rows() * 15 + 20;
      float t = Math.min(1.0F, (float)(System.currentTimeMillis() - this.opened) / Math.max(1, Fx.get("uiAnim")));
      g.pose().pushMatrix();
      g.pose().translate(0.0F, (1.0F - t) * (1.0F - t) * 18.0F);

      g.centeredText(this.font, this.query.isEmpty() ? "Поиск: начните печатать" : "Поиск: " + this.query + "_", this.width / 2, 18, c.accent());

      for (int col = 0; col < 4; col++) {
         int x = this.columnX(col);
         Hud.panel(g, x, 30, w, h, -267645934);
         g.centeredText(this.font, COLUMNS[col], x + w / 2, 35, c.accent());
         if (col != 3) {
            List<Module> list = this.modules(col);

            for (int i = 0; i < this.rows() && i + this.scroll[col] < list.size(); i++) {
               Module mx = list.get(i + this.scroll[col]);
               boolean on = c.get(mx).enabled;
               int y = 48 + i * 15;
               Hud.panel(g, x + 3, y, w - 6, 13, -15198174);
               g.text(this.font, this.font.plainSubstrByWidth(mx.title, w - 22), x + 7, y + 3, on ? -1 : -9408388, false);
               Hud.panel(g, x + w - 13, y + 3, 7, 7, on ? c.accent() : -13290177);
            }
         } else {
            for (int i = 0; i < Config.THEME_NAMES.length; i++) {
               int y = 48 + i * 15;
               g.fill(x + 4, y + 3, x + 11, y + 11, Config.themeColor(i, 0));
               g.fill(x + 11, y + 3, x + 18, y + 11, Config.themeColor(i, 1));
               String name = this.font.plainSubstrByWidth(Config.THEME_NAMES[i], w - 24);
               g.text(this.font, name, x + 22, y + 3, i == c.theme ? -1 : -8355700, false);
            }

            g.text(this.font, "Фон " + c.opacity + "%", x + 5, 126, -1, false);
            Hud.panel(g, x + 3, 138, w - 6, 13, c.accent());
            g.centeredText(this.font, "Настройки >", x + w / 2, 141, -1);
         }
      }

      this.hover = this.hover + ((this.overButton(mouseX, mouseY) ? 1.0F : 0.0F) - this.hover) * Math.min(1.0F, delta * 0.4F);
      int grow = Math.round(this.hover * 6.0F);
      Hud.panel(g, this.width / 2 - 100 - grow, this.buttonY(), 200 + grow * 2, 22, c.accent());
      g.centeredText(this.font, "⚡ OPTIMIZATION", this.width / 2, this.buttonY() + 7, -1);
      g.pose().popMatrix();
   }

   private int columnAt(double mx) {
      for (int c = 0; c < 4; c++) {
         if (mx >= this.columnX(c) && mx < this.columnX(c) + this.columnWidth()) {
            return c;
         }
      }

      return -1;
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      int mx = (int)event.x();
      int my = (int)event.y();
      int col = this.columnAt(mx);
      Config c = ForVisual.config;
      if (this.overButton(mx, my)) {
         this.minecraft.setScreen(new OptimizationScreen(this));
         return true;
      } else if (col >= 0 && my >= 30 && my < 30 + this.rows() * 15 + 20) {
         if (my < 48) {
            return true;
         } else {
            int row = (my - 30 - 18) / 15;
            if (col == 3) {
               if (row < Config.THEME_NAMES.length) {
                  c.theme = row;
               } else if (row == 5) {
                  c.opacity = c.opacity >= 100 ? 20 : c.opacity + 10;
               } else if (row == 6) {
                  this.minecraft.setScreen(new SettingsScreen(this));
               }
            } else if (row < this.rows() && row + this.scroll[col] < this.modules(col).size()) {
               Module m = this.modules(col).get(row + this.scroll[col]);
               String page = settingsPage(m);
               if (page != null && event.button() == 1) {
                  this.minecraft.setScreen(new SettingsScreen(this, page));
               } else {
                  c.get(m).enabled = !c.get(m).enabled;
               }

               if (m == Module.MENU_HUD) {
                  MainMenu.vanilla = false;
               }
            }

            return true;
         }
      } else {
         for (Module mxx : Module.values()) {
            Config.Entry e = c.get(mxx);
            if (mxx.isHud() && mxx != Module.ARRAYLIST && e.enabled && mx >= e.x && mx < e.x + Hud.width(mxx) * Hud.scale(mxx) && my >= e.y && my < e.y + Hud.height(mxx) * Hud.scale(mxx)) {
               this.dragging = mxx;
               this.dragX = mx - e.x;
               this.dragY = my - e.y;
               return true;
            }
         }

         return super.mouseClicked(event, doubleClick);
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (this.dragging == null) {
         return false;
      } else {
         Config.Entry e = ForVisual.config.get(this.dragging);
         e.x = Math.clamp((long)((int)event.x() - this.dragX), 0, Math.max(0, this.width - (int)(Hud.width(this.dragging) * Hud.scale(this.dragging))));
         e.y = Math.clamp((long)((int)event.y() - this.dragY), 0, Math.max(0, this.height - (int)(Hud.height(this.dragging) * Hud.scale(this.dragging))));
         return true;
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      this.dragging = null;
      return super.mouseReleased(event);
   }

   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      int col = this.columnAt(mx);
      if (col >= 0 && col < 3) {
         this.scroll[col] = Math.clamp((long)(this.scroll[col] - (int)Math.signum(sy)), 0, Math.max(0, this.modules(col).size() - this.rows()));
      }

      return true;
   }

   private static String settingsPage(Module m) {
      if (m.isHud()) return "HUD";
      return switch (m) {
         case CROSSHAIR -> "Прицел";
         case PARTICLES -> "Частицы";
         case CHINA_HAT, TARGET_ESP, HIT_BUBBLE, NIMBUS, WORLD_PARTICLES -> "Мир";
         default -> null;
      };
   }

   public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
      if (this.query.length() < 16) {
         this.query += Character.toString(event.codepoint());
         Arrays.fill(this.scroll, 0);
      }
      return true;
   }

   public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
      if (event.key() == 259 && !this.query.isEmpty()) {
         this.query = this.query.substring(0, this.query.length() - 1);
         return true;
      }
      return super.keyPressed(event);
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
}
