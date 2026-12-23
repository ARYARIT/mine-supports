package com.minesupports;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = MineSupports.ID, value = Dist.CLIENT)
public final class CameraShake {
    private static float power;

    public static void add(double x, double y, double z, float strength) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        float near = (float) Math.max(0, 1 - camera.distanceTo(new Vec3(x, y, z)) / 28);
        power = Math.min(1.4F, Math.max(power, strength * near));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null) power = 0;
        else if (!Minecraft.getInstance().isPaused()) power = power < 0.02F ? 0 : power * 0.91F;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (power <= 0 || minecraft.level == null || minecraft.isPaused()) return;
        float time = minecraft.level.getGameTime() % 24000 + (float) event.getPartialTick();
        float amount = power * minecraft.options.screenEffectScale().get().floatValue();
        event.setPitch(event.getPitch() + Mth.sin(time * 2.3F) * amount * 1.8F);
        event.setYaw(event.getYaw() + Mth.sin(time * 1.7F + 1F) * amount * 1.2F);
        event.setRoll(event.getRoll() + Mth.sin(time * 2.9F + 2F) * amount * 2.2F);
    }
}
