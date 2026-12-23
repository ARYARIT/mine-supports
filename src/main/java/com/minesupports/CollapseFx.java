package com.minesupports;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CollapseFx {
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, MineSupports.ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DUST_CLOUD = particle("dust_cloud", false);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DUST_HAZE = particle("dust_haze", false);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DUST_STREAM = particle("dust_stream", false);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PEBBLE = particle("pebble", false);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TREMOR = particle("tremor", true);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> IMPACT = particle("impact", true);

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> particle(String name, boolean always) {
        return PARTICLES.register(name, () -> new SimpleParticleType(always));
    }

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }

    public static void precursor(ServerLevel level, BlockPos ceiling, long left) {
        int streams = left < 20 ? 3 : 1;
        for (int i = 0; i < streams; i++) {
            double x = ceiling.getX() + 0.1 + level.random.nextDouble() * 0.8;
            double z = ceiling.getZ() + 0.1 + level.random.nextDouble() * 0.8;
            level.sendParticles(DUST_STREAM.get(), x, ceiling.getY() - 0.05, z, 8, 0.03, 0.05, 0.03, 0);
        }
        if (left < 30) {
            level.sendParticles(PEBBLE.get(), ceiling.getX() + 0.5, ceiling.getY() - 0.1, ceiling.getZ() + 0.5,
                    left < 15 ? 4 : 1, 0.35, 0, 0.35, 0.03);
        }
        if (left < 15) tremor(level, ceiling, 0.2F);
    }

    public static void collapse(ServerLevel level, BlockPos pos, int severity, int fallen) {
        BlockPos floor = floor(level, pos);
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        double height = Math.max(1, pos.getY() - floor.getY());

        level.sendParticles(DUST_CLOUD.get(), x, pos.getY() - 0.5, z, 6 + Math.min(18, fallen), 0.9, 0.3, 0.9, 0.06);
        level.sendParticles(DUST_CLOUD.get(), x, floor.getY() + height / 2, z, 4 * severity, 0.8, height / 3, 0.8, 0.02);
        level.sendParticles(PEBBLE.get(), x, pos.getY() - 0.3, z, 8 + Math.min(30, fallen * 2), 0.8, 0.2, 0.8, 0.12);

        int ring = 10 + severity * 4 + Math.min(10, fallen / 2);
        for (int i = 0; i < ring; i++) {
            double angle = Math.PI * 2 * (i + level.random.nextDouble() * 0.6) / ring;
            double speed = (0.14 + 0.05 * severity) * (0.6 + level.random.nextDouble() * 0.6);
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            level.sendParticles(DUST_CLOUD.get(), x + dx * 0.7, floor.getY() + 0.3 + level.random.nextDouble() * 0.5,
                    z + dz * 0.7, 0, dx, 0.04, dz, speed);
        }
        level.sendParticles(DUST_HAZE.get(), x, floor.getY() + 1.2, z, 6 + Math.min(14, fallen), 2.2, 0.7, 2.2, 0.01);
        tremor(level, pos, Math.min(1.4F, 0.4F + 0.15F * severity + 0.03F * fallen));
    }

    public static void landing(ServerLevel level, BlockPos floor) {
        double x = floor.getX() + 0.5;
        double y = floor.getY() + 0.3;
        double z = floor.getZ() + 0.5;
        level.sendParticles(DUST_CLOUD.get(), x, y, z, 3, 0.45, 0.15, 0.45, 0.07);
        level.sendParticles(PEBBLE.get(), x, y, z, 3, 0.3, 0.1, 0.3, 0.1);
    }

    public static void tremor(ServerLevel level, BlockPos pos, float strength) {
        level.sendParticles(TREMOR.get(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, strength, 0, 0, 1);
    }

    public static BlockPos floor(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos floor = from.mutable();
        for (int i = 0; i < 24 && level.getBlockState(floor.below()).canBeReplaced(); i++) floor.move(0, -1, 0);
        return floor.immutable();
    }

    private CollapseFx() {
    }
}
