package com.minesupports;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = MineSupports.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private static Item item(String name) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(MineSupports.ID, name));
    }

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> 0xFF6E7480, item("steel_ingot"));
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(CollapseFx.DUST_CLOUD.get(), sprites -> (type, level, x, y, z, dx, dy, dz) ->
                new DustParticle(level, x, y, z, dx, dy, dz, sprites, DustParticle.Kind.CLOUD));
        event.registerSpriteSet(CollapseFx.DUST_HAZE.get(), sprites -> (type, level, x, y, z, dx, dy, dz) ->
                new DustParticle(level, x, y, z, dx, dy, dz, sprites, DustParticle.Kind.HAZE));
        event.registerSpriteSet(CollapseFx.DUST_STREAM.get(), sprites -> (type, level, x, y, z, dx, dy, dz) ->
                new DustParticle(level, x, y, z, dx, dy, dz, sprites, DustParticle.Kind.STREAM));
        event.registerSpriteSet(CollapseFx.PEBBLE.get(), sprites -> (type, level, x, y, z, dx, dy, dz) ->
                new DustParticle(level, x, y, z, dx, dy, dz, sprites, DustParticle.Kind.PEBBLE));
        event.registerSpecial(CollapseFx.TREMOR.get(), (type, level, x, y, z, strength, unusedY, unusedZ) -> {
            CameraShake.add(x, y, z, (float) strength);
            return null;
        });
        event.registerSpecial(CollapseFx.IMPACT.get(), (type, level, x, y, z, strength, unusedY, unusedZ) -> {
            CameraShake.add(x, y, z, (float) strength);
            ImpactOverlay.start((float) strength);
            return null;
        });
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(MineSupports.ID, "impact_dust"), ImpactOverlay::render);
    }

    @SubscribeEvent
    public static void clientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                                   float partialTick, float equip, float swing) {
                HumanoidArm using = player.getUsedItemHand() == InteractionHand.MAIN_HAND
                        ? player.getMainArm() : player.getMainArm().getOpposite();
                if (!player.isUsingItem() || using != arm || !player.getUseItem().is(stack.getItem())) return false;

                int side = arm == HumanoidArm.RIGHT ? 1 : -1;
                int period = TimberHatchetItem.STRIKE_PERIOD;
                float phase = (player.getTicksUsingItem() + partialTick) % period / period;
                float lift = phase < 0.35F ? Mth.sin(phase / 0.35F * Mth.HALF_PI)
                        : phase < 0.5F ? 1F - (phase - 0.35F) / 0.15F * 2F
                        : -Mth.cos((phase - 0.5F) / 0.5F * Mth.HALF_PI);

                pose.translate(side * 0.56F, -0.52F - equip * 0.6F, -0.72F);
                pose.translate(side * -0.18F, 0.12F + lift * 0.1F, Math.min(0F, lift) * 0.18F);
                pose.mulPose(Axis.YP.rotationDegrees(side * -12F));
                pose.mulPose(Axis.XP.rotationDegrees(lift > 0 ? lift * 40F : lift * 55F));
                return true;
            }
        }, item("timber_hatchet"));
    }
}
