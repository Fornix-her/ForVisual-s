package dev.forvisual;

import com.mojang.blaze3d.platform.InputConstants.Type;
import java.lang.reflect.Method;
import java.util.Arrays;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

public final class ForVisual implements ClientModInitializer {
   public static Config config;
   private boolean addedVision;
   private int savedFov;
   private boolean wasOnGround = true;
   private static Method clickMethod;

   public void onInitializeClient() {
      config = Config.load();
      Fx.loadDesign();
      KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.forvisual.menu", Type.KEYSYM, 344, Category.MISC));
      KeyMapping swap = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.forvisual.swap", Type.KEYSYM, 71, Category.MISC));
      KeyMapping zoom = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.forvisual.zoom", Type.KEYSYM, 67, Category.MISC));
      AttackEntityCallback.EVENT
         .register(
            (AttackEntityCallback)(player, level, hand, entity, hit) -> {
               if (level.isClientSide() && config.get(Module.HIT_PARTICLES).enabled) {
                  for (int i = 0; i < 12; i++) {
                     level.addParticle(
                        ParticleTypes.ENCHANTED_HIT,
                        entity.getX(),
                        entity.getY() + 1.0,
                        entity.getZ(),
                        Math.random() - 0.5,
                        Math.random() - 0.3,
                        Math.random() - 0.5
                     );
                  }
               }

               if (level.isClientSide() && entity instanceof LivingEntity living) {
                  Fx.attacked(living);
                  WorldFx.attacked(Minecraft.getInstance(), living);
               }

               return InteractionResult.PASS;
            }
         );
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("forvisual", "hud"), Hud::render);
      HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
         if (config.get(Module.CROSSHAIR).enabled) {
            Hud.crosshair(g);
         } else {
            vanilla.extractRenderState(g, delta);
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         while (open.consumeClick()) {
            client.setScreen(new ClickGui());
         }

         while (swap.consumeClick()) {
            if (config.get(Module.ELYTRA_SWAP).enabled) {
               swapElytra(client);
            }
         }

         this.zoom(client, zoom.isDown());
         this.tick(client);
         this.effects(client);
         Fx.tick(client);
         WorldFx.tick(client);
         Opt.tick(client);
         if (client.screen instanceof TitleScreen && config.get(Module.MENU_HUD).enabled && !MainMenu.vanilla) {
            client.setScreen(new MainMenu());
         }
      });
   }

   private void effects(Minecraft mc) {
      LocalPlayer p = mc.player;
      if (p != null && mc.level != null && !mc.isPaused()) {
         boolean moving = p.getDeltaMovement().horizontalDistanceSqr() > 0.005;
         if (config.get(Module.TRAIL).enabled && moving) {
            mc.level.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.1, p.getZ(), 0.0, 0.0, 0.0);
         }

         if (config.get(Module.JUMP_CIRCLE).enabled && this.wasOnGround && !p.onGround() && p.getDeltaMovement().y > 0.0) {
            for (int i = 0; i < 24; i++) {
               double a = (Math.PI * 2) * i / 24.0;
               mc.level.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY(), p.getZ(), Math.cos(a) * 0.12, 0.0, Math.sin(a) * 0.12);
            }
         }

         this.wasOnGround = p.onGround();
      }
   }

   private void zoom(Minecraft mc, boolean down) {
      boolean active = down && mc.screen == null && config.get(Module.ZOOM).enabled;
      if (active && this.savedFov == 0) {
         this.savedFov = (Integer)mc.options.fov().get();
         mc.options.fov().set(30);
      } else if (!active && this.savedFov != 0) {
         mc.options.fov().set(this.savedFov);
         this.savedFov = 0;
      }
   }

   private static boolean isChestplate(ItemStack s) {
      Equippable equip = (Equippable)s.get(DataComponents.EQUIPPABLE);
      return equip != null && equip.slot() == EquipmentSlot.CHEST && !s.is(Items.ELYTRA);
   }

   private static void swapElytra(Minecraft mc) {
      LocalPlayer p = mc.player;
      if (p != null && mc.gameMode != null && mc.screen == null && p.containerMenu == p.inventoryMenu) {
         boolean wearingElytra = p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);

         for (int i = 0; i < 36; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (wearingElytra ? isChestplate(s) : s.is(Items.ELYTRA)) {
               int slot = i < 9 ? 36 + i : i;
               click(mc, slot);
               click(mc, 6);
               click(mc, slot);
               return;
            }
         }
      }
   }

   private static void click(Minecraft mc, int slot) {
      try {
         if (clickMethod == null) {
            Class<?>[] want = new Class[]{int.class, int.class, int.class, ContainerInput.class, Player.class};

            for (Method m : MultiPlayerGameMode.class.getMethods()) {
               if (Arrays.equals(m.getParameterTypes(), want)) {
                  clickMethod = m;
               }
            }
         }

         if (clickMethod != null) {
            clickMethod.invoke(mc.gameMode, mc.player.inventoryMenu.containerId, slot, 0, ContainerInput.PICKUP, mc.player);
         }
      } catch (ReflectiveOperationException var71) {
         System.err.println("[ForVisual] elytra swap failed: " + var71);
      }
   }

   private void tick(Minecraft mc) {
      if (mc.player == null) {
         this.addedVision = false;
      } else {
         if (config.get(Module.TOGGLE_SPRINT).enabled && mc.screen == null && mc.options.keyUp.isDown()) {
            mc.player.setSprinting(true);
         }

         if (config.get(Module.FULLBRIGHT).enabled) {
            if (!mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
               mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
               this.addedVision = true;
            }
         } else if (this.addedVision) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
            this.addedVision = false;
         }
      }
   }
}
