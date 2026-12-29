package dev.forvisual;

import java.lang.reflect.Constructor;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class MainMenu extends Screen {
   public static boolean vanilla;
   private static final String[] ITEMS = new String[]{"Одиночная игра", "Сетевая игра", "Настройки", "ForVisual", "Обычное меню", "Выйти"};
   private final float[] hover = new float[ITEMS.length];

   public MainMenu() {
      super(Component.literal("ForVisual"));
   }

   private int top() {
      return Math.max(56, this.height / 2 - 60);
   }

   private boolean over(int i, double mx, double my) {
      int y = this.top() + i * 24;
      return mx >= this.width / 2 - 80 && mx < this.width / 2 + 80 && my >= y && my < y + 20;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      Config c = ForVisual.config;
      g.fill(0, 0, this.width, this.height, -16316660);
      g.fillGradient(0, this.height / 3, this.width, this.height, 0, c.accent2() & 16777215 | 1879048192);
      Hud.particles(g);
      g.pose().pushMatrix();
      g.pose().translate(this.width / 2.0F, this.top() - 40);
      g.pose().scale(3.0F, 3.0F);
      g.centeredText(this.font, "ForVisual", 0, 0, c.accent());
      g.pose().popMatrix();

      for (int i = 0; i < ITEMS.length; i++) {
         this.hover[i] = this.hover[i] + ((this.over(i, mouseX, mouseY) ? 1 : 0) - this.hover[i]) * Math.min(1.0F, delta * 0.4F);
         int x = this.width / 2 - 80;
         int y = this.top() + i * 24;
         int grow = Math.round(this.hover[i] * 6.0F);
         Hud.panel(g, x - grow, y, 160 + grow * 2, 20, -803924704);
         g.fill(x - grow, y + 4, x - grow + 2, y + 16, c.accent());
         g.centeredText(this.font, ITEMS[i], this.width / 2, y + 6, -1);
      }

      g.text(this.font, this.minecraft.getUser().getName(), 6, 6, -1, true);
      g.text(this.font, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), 6, this.height - 14, -7303000, false);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      for (int i = 0; i < ITEMS.length; i++) {
         if (this.over(i, event.x(), event.y())) {
            switch (i) {
               case 0:
                  this.minecraft.setScreen(new SelectWorldScreen(this));
                  break;
               case 1:
                  this.minecraft.setScreen(new JoinMultiplayerScreen(this));
                  break;
               case 2:
                  this.options();
                  break;
               case 3:
                  this.minecraft.setScreen(new ClickGui(this));
                  break;
               case 4:
                  vanilla = true;
                  this.minecraft.setScreen(new TitleScreen());
                  break;
               default:
                  this.minecraft.stop();
            }

            return true;
         }
      }

      return false;
   }

   private void options() {
      try {
         for (Constructor<?> k : OptionsScreen.class.getConstructors()) {
            Class<?>[] t = k.getParameterTypes();
            if (t.length >= 2 && t[0] == Screen.class && t[1] == Options.class) {
               Object[] args = new Object[t.length];
               args[0] = this;
               args[1] = this.minecraft.options;

               for (int i = 2; i < t.length; i++) {
                  args[i] = false;
               }

               this.minecraft.setScreen((Screen)k.newInstance(args));
               return;
            }
         }
      } catch (ReflectiveOperationException var8) {
         System.err.println("[ForVisual] options failed: " + var8);
      }
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }
}
