package dev.forvisual;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public final class Hud {
   private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
   private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
   private static boolean wasLeft;
   private static boolean wasRight;
   private static LivingEntity target;
   private static long targetUntil;
   private static final Module[] MODULES = Module.values();
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
   private static final long START = System.currentTimeMillis();
   private static final String[] TEXT = new String[MODULES.length];
   private static final long[] UPDATED = new long[MODULES.length];

   public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null) {
         clicks(mc);
         if (ForVisual.config.get(Module.DAMAGE_TINT).enabled && mc.player.hurtTime > 0) {
            int a = Math.min(90, mc.player.hurtTime * 9);
            g.fill(
               0,
               0,
               g.guiWidth(),
               g.guiHeight(),
               a << 24 | ForVisual.config.get(Module.DAMAGE_TINT).color | (ForVisual.config.get(Module.DAMAGE_TINT).color == 0 ? 16719936 : 0)
            );
         }

         if (!(mc.screen instanceof ClickGui) && !(mc.screen instanceof SettingsScreen)) {
            Fx.overlay(g);
            if (ForVisual.config.get(Module.LOW_ARMOR).enabled) {
               lowArmor(g, mc);
            }

            for (Module m : MODULES) {
               if (m.isHud() && ForVisual.config.get(m).enabled) {
                  scaled(g, m, false);
               }
            }
         }
      }
   }

   public static float scale(Module m) {
      return m == Module.ARRAYLIST ? 1.0F : Fx.get("uiScale") / 100.0F;
   }

   public static void scaled(GuiGraphicsExtractor g, Module m, boolean preview) {
      float s = scale(m);
      if (s == 1.0F) {
         draw(g, m, preview);
      } else {
         Config.Entry e = ForVisual.config.get(m);
         g.pose().pushMatrix();
         g.pose().translate(e.x, e.y);
         g.pose().scale(s, s);
         g.pose().translate(-e.x, -e.y);
         draw(g, m, preview);
         g.pose().popMatrix();
      }
   }

   private static void clicks(Minecraft mc) {
      long window = mc.getWindow().handle();
      long now = System.currentTimeMillis();
      boolean l = GLFW.glfwGetMouseButton(window, 0) == 1;
      boolean r = GLFW.glfwGetMouseButton(window, 1) == 1;
      if (mc.screen == null) {
         if (l && !wasLeft) {
            LEFT.add(now);
         }

         if (r && !wasRight) {
            RIGHT.add(now);
         }
      }

      wasLeft = l;
      wasRight = r;

      while (!LEFT.isEmpty() && now - LEFT.peek() > 1000L) {
         LEFT.poll();
      }

      while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000L) {
         RIGHT.poll();
      }
   }

   public static int width(Module m) {
      return switch (m) {
         case KEYSTROKES -> 62;
         case ARMOR -> 76;
         case INVENTORY -> 150;
         case TARGET -> 120;
         default -> 80;
      };
   }

   public static int height(Module m) {
      return switch (m) {
         case KEYSTROKES -> 82;
         case ARMOR -> 22;
         case INVENTORY -> 66;
         case TARGET -> 34;
         case HOTKEYS -> 44;
         default -> 16;
      };
   }

   public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
      g.fill(x + 2, y, x + w - 2, y + 1, argb);
      g.fill(x + 1, y + 1, x + w - 1, y + 2, argb);
      g.fill(x, y + 2, x + w, y + h - 2, argb);
      g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, argb);
      g.fill(x + 2, y + h - 1, x + w - 2, y + h, argb);
   }

   private static int background() {
      return ForVisual.config.opacity * 255 / 100 << 24 | 921108;
   }

   public static void draw(GuiGraphicsExtractor g, Module m, boolean preview) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer p = mc.player;
      if (p != null && mc.level != null) {
         Config.Entry e = ForVisual.config.get(m);
         int color = ForVisual.config.accent();
         int x = e.x;
         int y = e.y;
         if (m == Module.KEYSTROKES) {
            Options o = mc.options;
            key(g, "W", x + 21, y, 20, o.keyUp.isDown(), color);
            key(g, "A", x, y + 21, 20, o.keyLeft.isDown(), color);
            key(g, "S", x + 21, y + 21, 20, o.keyDown.isDown(), color);
            key(g, "D", x + 42, y + 21, 20, o.keyRight.isDown(), color);
            key(g, "ЛКМ", x, y + 42, 30, wasLeft, color);
            key(g, "ПКМ", x + 32, y + 42, 30, wasRight, color);
            key(g, "SPACE", x, y + 63, 62, o.keyJump.isDown(), color);
         } else if (m == Module.ARRAYLIST) {
            ArrayList<String> list = new ArrayList<>();

            for (Module other : MODULES) {
               if (!other.isHud() && ForVisual.config.get(other).enabled) {
                  list.add(other.title);
               }
            }

            list.sort((a, b) -> mc.font.width(b) - mc.font.width(a));
            int row = 0;

            for (String name : list) {
               int w = mc.font.width(name) + 8;
               int left = g.guiWidth() - w - 2;
               int top = 2 + row++ * 11;
               g.fill(left, top, left + w, top + 11, background());
               g.fill(left + w, top, left + w + 2, top + 11, color);
               g.text(mc.font, name, left + 4, top + 2, color, true);
            }
         } else if (m == Module.INVENTORY) {
            panel(g, x, y, 150, 66, background());
            g.text(mc.font, "Инвентарь", x + 5, y + 3, color, true);

            for (int i = 0; i < 27; i++) {
               ItemStack stack = p.getInventory().getItem(i + 9);
               int ix = x + 3 + i % 9 * 16;
               int iy = y + 15 + i / 9 * 16;
               g.item(stack, ix, iy);
               g.itemDecorations(mc.font, stack, ix, iy);
            }
         } else if (m == Module.TARGET) {
            if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
               target = living;
               targetUntil = System.currentTimeMillis() + 2000L;
            }

            LivingEntity t = System.currentTimeMillis() < targetUntil ? target : null;
            if (t == null && preview) {
               t = p;
            }

            if (t != null) {
               panel(g, x, y, 120, 34, background());
               g.text(mc.font, mc.font.plainSubstrByWidth(t.getDisplayName().getString(), 108), x + 6, y + 5, -1, true);
               g.text(mc.font, String.format(Locale.ROOT, "HP: %.1f", t.getHealth()), x + 6, y + 16, -5197632, false);
               float part = Math.clamp(t.getHealth() / t.getMaxHealth(), 0.0F, 1.0F);
               g.fill(x + 6, y + 27, x + 114, y + 30, -13619136);
               g.fill(x + 6, y + 27, x + 6 + (int)(108.0F * part), y + 30, color);
            }
         } else if (m == Module.HOTKEYS) {
            panel(g, x, y, 80, 44, background());
            g.text(mc.font, "Hotkeys", x + 6, y + 4, color, true);
            g.text(mc.font, "Elytra    G", x + 6, y + 18, -1, false);
            g.text(mc.font, "Zoom     C", x + 6, y + 30, -1, false);
         } else if (m == Module.ARMOR) {
            panel(g, x, y, 76, 22, background());
            int i = 0;

            for (EquipmentSlot slot : ARMOR_SLOTS) {
               ItemStack stack = p.getItemBySlot(slot);
               int ix = x + 3 + i++ * 18;
               g.item(stack, ix, y + 2);
               if (!stack.isEmpty() && stack.isDamageableItem()) {
                  int bar = 16 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
                  g.fill(ix, y + 19, ix + bar, y + 20, color);
               }
            }
         } else if (m == Module.EFFECTS) {
            int row = 0;

            for (MobEffectInstance fx : p.getActiveEffects()) {
               String time = fx.isInfiniteDuration() ? "∞" : String.format("%d:%02d", fx.getDuration() / 1200, fx.getDuration() / 20 % 60);
               String name = ((MobEffect)fx.getEffect().value()).getDisplayName().getString();
               line(g, name + " " + (fx.getAmplifier() + 1) + "  " + time, x, y + row++ * 17, color);
            }

            if (row == 0 && preview) {
               line(g, "Эффекты", x, y, color);
            }
         } else {
            long now = System.currentTimeMillis();
            int i = m.ordinal();
            if (TEXT[i] == null || now - UPDATED[i] >= 100L) {
               TEXT[i] = text(mc, m);
               UPDATED[i] = now;
            }

            line(g, TEXT[i], x, y, color);
         }
      }
   }

   private static String text(Minecraft mc, Module m) {
      LocalPlayer p = mc.player;

      return switch (m) {
         case FPS -> "FPS " + mc.getFps();
         case CPS -> "CPS " + LEFT.size() + " | " + RIGHT.size();
         case XYZ -> String.format(Locale.ROOT, "%.0f / %.0f / %.0f", p.getX(), p.getY(), p.getZ());
         case SPEED -> String.format(Locale.ROOT, "%.2f м/с", Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 20.0);
         case DIRECTION -> p.getDirection().getName().toUpperCase(Locale.ROOT);
         case PING -> {
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
            yield "Ping " + (info == null ? 0 : info.getLatency()) + " ms";
         }
         case TIME -> LocalTime.now().format(CLOCK);
         case BIOME -> (String)mc.level.getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath().replace('_', ' ')).orElse("?");
         case TOTEMS -> "Тотемы " + count(p, Items.TOTEM_OF_UNDYING);
         case ARROWS -> "Стрелы " + (count(p, Items.ARROW) + count(p, Items.SPECTRAL_ARROW) + count(p, Items.TIPPED_ARROW));
         case MEMORY -> {
            Runtime r = Runtime.getRuntime();
            yield "RAM " + (r.totalMemory() - r.freeMemory()) / 1048576L + " / " + r.maxMemory() / 1048576L + " MB";
         }
         case SESSION -> {
            long sec = (System.currentTimeMillis() - START) / 1000L;
            yield String.format("В игре %d:%02d", sec / 3600L, sec / 60L % 60L);
         }
         case COMBO -> "Combo " + WorldFx.combo();
         case WATERMARK -> "ForVisual | " + mc.getUser().getName();
         default -> m.title;
      };
   }

   private static int count(Player p, Item item) {
      int total = 0;
      Inventory inv = p.getInventory();

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (s.is(item)) {
            total += s.getCount();
         }
      }

      return total;
   }

   private static void lowArmor(GuiGraphicsExtractor g, Minecraft mc) {
      for (EquipmentSlot slot : ARMOR_SLOTS) {
         ItemStack s = mc.player.getItemBySlot(slot);
         if (s.isDamageableItem() && s.getMaxDamage() - s.getDamageValue() <= s.getMaxDamage() / 10) {
            g.centeredText(mc.font, "Броня скоро сломается!", g.guiWidth() / 2, g.guiHeight() / 2 + 20, -44976);
            return;
         }
      }
   }

   public static void particles(GuiGraphicsExtractor g) {
      if (ForVisual.config.get(Module.PARTICLES).enabled) {
         Fx.particles(g);
      }
   }

   private static void line(GuiGraphicsExtractor g, String text, int x, int y, int color) {
      Font font = Minecraft.getInstance().font;
      panel(g, x, y, font.width(text) + 12, 16, background());
      g.fill(x, y + 3, x + 2, y + 13, color);
      g.text(font, text, x + 7, y + 4, -1, true);
   }

   private static void key(GuiGraphicsExtractor g, String label, int x, int y, int w, boolean down, int color) {
      panel(g, x, y, w, 20, down ? color : background());
      g.centeredText(Minecraft.getInstance().font, label, x + w / 2, y + 6, -1);
   }

   public static void crosshair(GuiGraphicsExtractor g) {
      Fx.crosshair(g, g.guiWidth() / 2, g.guiHeight() / 2);
   }
}
