package dev.forvisual;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class OptimizationScreen extends Screen {
   private final Screen parent;
   private final long opened = System.currentTimeMillis();
   private final float[] hover = new float[5];
   private int selected;
   private int scroll;
   private List<String> report = List.of();
   private String notice = "";
   private long noticeUntil;
   private boolean optimized;
   private long checked;

   public OptimizationScreen(Screen parent) {
      super(Component.literal("ForVisual Optimization"));
      this.parent = parent;
      this.selected = Opt.mode() == 0 ? Math.min(2, Opt.recommend()) : Opt.mode() - 1;
   }

   private int w() {
      return Math.min(300, this.width - 12);
   }

   private int left() {
      return (this.width - this.w()) / 2;
   }

   private int[] box(int i) {
      int w = this.w();
      int x = this.left();
      if (i < 3) {
         int bw = (w - 8) / 3;
         return new int[]{x + i * (bw + 4), 52, bw, 18};
      } else {
         return i == 3 ? new int[]{x, 74, w, 28} : new int[]{x + w / 4, 106, w / 2, 18};
      }
   }

   private boolean over(int i, double mx, double my) {
      int[] b = this.box(i);
      return mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      Config c = ForVisual.config;
      long now = System.currentTimeMillis();
      if (now - this.checked >= 500L) {
         this.optimized = Opt.matches();
         this.checked = now;
      }

      g.fill(0, 0, this.width, this.height, this.minecraft.level == null ? -16316660 : -804845812);
      float t = Math.min(1.0F, (float)(now - this.opened) / 220.0F);
      g.pose().pushMatrix();
      g.pose().translate(0.0F, (1.0F - t) * (1.0F - t) * 18.0F);
      int x = this.left();
      int w = this.w();
      int mid = this.width / 2;
      g.centeredText(this.font, "⚡ OPTIMIZATION", mid, 6, c.accent());
      String status = this.optimized ? "OPTIMIZED: " + Opt.MODES[Opt.mode() - 1] : (Opt.mode() == 0 ? "NOT OPTIMIZED" : "NOT OPTIMIZED (изменено вручную)");
      g.centeredText(this.font, status, mid, 18, this.optimized ? -11149174 : -34182);
      Runtime r = Runtime.getRuntime();
      long used = (r.totalMemory() - r.freeMemory()) / 1048576L;
      long max = Math.max(1L, r.maxMemory() / 1048576L);
      g.text(this.font, "FPS " + this.minecraft.getFps(), x, 31, -1, true);
      String mem = "RAM " + used + " / " + max + " MB";
      g.text(this.font, mem, x + w - this.font.width(mem), 31, -1, true);
      g.fill(x, 43, x + w, 46, -14277069);
      g.fill(x, 43, x + (int)(w * Math.min(1.0, (double)used / max)), 46, c.accent());
      String[] labels = new String[]{"LOW", "BALANCED", w < 240 ? "HIGH" : "HIGH QUALITY", "⚡ OPTIMIZATION", "RESTORE DEFAULTS"};

      for (int i = 0; i < labels.length; i++) {
         this.hover[i] = this.hover[i] + ((this.over(i, mouseX, mouseY) ? 1.0F : 0.0F) - this.hover[i]) * Math.min(1.0F, delta * 0.4F);
         int[] b = this.box(i);
         int grow = Math.round(this.hover[i] * 3.0F);
         boolean lit = i == 3 || i == this.selected;
         int color = lit ? c.accent() : (c.backup.isEmpty() && i == 4 ? -15066590 : -14474446);
         Hud.panel(g, b[0] - grow, b[1], b[2] + grow * 2, b[3], color);
         g.centeredText(this.font, labels[i], b[0] + b[2] / 2, b[1] + (b[3] - 8) / 2, -1);
      }

      int rows = Math.max(0, (this.height - 134) / 10);
      this.scroll = Math.clamp((long)this.scroll, 0, Math.max(0, this.report.size() - rows));

      for (int i = 0; i < rows && i + this.scroll < this.report.size(); i++) {
         g.text(this.font, this.font.plainSubstrByWidth(this.report.get(i + this.scroll), w), x, 130 + i * 10, -3618600, false);
      }

      g.pose().popMatrix();
      if (now < this.noticeUntil) {
         int nw = this.font.width(this.notice) + 16;
         Hud.panel(g, mid - nw / 2, this.height - 22, nw, 18, -266307000);
         g.centeredText(this.font, this.notice, mid, this.height - 17, -1);
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      for (int i = 0; i < 5; i++) {
         if (this.over(i, event.x(), event.y())) {
            if (i < 3) {
               this.selected = i;
            } else if (i == 3) {
               this.report = Opt.optimize(this.selected + 1);
               this.notify("Оптимизация применена: " + Opt.MODES[this.selected]);
            } else if (!ForVisual.config.backup.isEmpty()) {
               Opt.restore();
               this.report = List.of();
               this.notify("Настройки восстановлены");
            }

            this.checked = 0L;
            this.scroll = 0;
            return true;
         }
      }

      return false;
   }

   private void notify(String text) {
      this.notice = text;
      this.noticeUntil = System.currentTimeMillis() + 3000L;
   }

   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      this.scroll = this.scroll - (int)Math.signum(sy);
      return true;
   }

   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
