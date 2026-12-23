package com.minesupports;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = MineSupports.ID, value = Dist.CLIENT)
public final class ImpactOverlay {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MineSupports.ID, "textures/gui/impact_dust.png");
    private static final ResourceLocation VEIL =
            ResourceLocation.fromNamespaceAndPath(MineSupports.ID, "textures/gui/dust_veil.png");
    private static final int DURATION = 90;

    private static int ticks;
    private static float strength;
    private static float dust, dustRed, dustGreen, dustBlue;
    private static float veil, veilBefore;
    private static float red = 0.6F, green = 0.55F, blue = 0.48F;

    public static void inDust(float amount, float r, float g, float b) {
        dust += amount;
        dustRed += r * amount;
        dustGreen += g * amount;
        dustBlue += b * amount;
    }

    public static void start(float power) {
        ticks = DURATION;
        strength = Math.min(1F, power);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player != null && !minecraft.player.isAlive()) {
            ticks = 0;
            veil = veilBefore = dust = dustRed = dustGreen = dustBlue = 0;
            return;
        }
        if (minecraft.isPaused()) return;
        if (ticks > 0) ticks--;

        float target = Math.min(1F, dust * 0.7F);
        veilBefore = veil;
        veil += (target - veil) * (target > veil ? 0.2F : 0.045F);
        if (veil < 0.005F) veil = 0;
        if (dust > 0) {
            red += (dustRed / dust - red) * 0.2F;
            green += (dustGreen / dust - green) * 0.2F;
            blue += (dustBlue / dust - blue) * 0.2F;
        }
        dust = dustRed = dustGreen = dustBlue = 0;
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float thickness = veilBefore + (veil - veilBefore) * partial;
        if (ticks <= 0 && thickness <= 0) return;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        RenderSystem.enableBlend();
        if (thickness > 0) {
            float time = (System.currentTimeMillis() % 1_000_000L) / 1000F;
            graphics.setColor(red, green, blue, thickness * 0.5F);
            graphics.blit(VEIL, 0, 0, width, height, time * 5F, time * 1.3F, 128, 72, 128, 72);
            graphics.setColor(red * 0.85F, green * 0.85F, blue * 0.85F, thickness * 0.35F);
            graphics.blit(VEIL, 0, 0, width, height, 64F - time * 3F, 36F + time * 2F, 128, 72, 128, 72);
        }
        if (ticks > 0) {
            float left = (ticks - partial) / DURATION;
            float alpha = Math.max(0F, Math.min(1F, left * 1.6F)) * (0.5F + 0.5F * strength);
            graphics.setColor(1F, 1F, 1F, alpha);
            graphics.blit(TEXTURE, 0, 0, width, height, 0F, 0F, 128, 72, 128, 72);
        }
        graphics.setColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }
}
