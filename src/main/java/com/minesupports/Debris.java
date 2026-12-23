package com.minesupports;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = MineSupports.ID)
public final class Debris {
    private static final String LAST_HIT = "minesupports.hit";

    private record Piece(FallingBlockEntity rock, double startY, int severity) {
    }

    private static final Map<ServerLevel, List<Piece>> FLYING = new WeakHashMap<>();

    public static void track(ServerLevel level, FallingBlockEntity rock, int severity) {
        FLYING.computeIfAbsent(level, key -> new ArrayList<>()).add(new Piece(rock, rock.getY(), severity));
    }

    public static void shower(ServerLevel level, BlockPos ceiling, BlockPos floor, int severity) {
        AABB column = new AABB(ceiling.getX(), floor.getY(), ceiling.getZ(),
                ceiling.getX() + 1, ceiling.getY(), ceiling.getZ() + 1);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, column)) {
            hit(level, entity, null, 2F * severity, severity);
        }
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        List<Piece> pieces = FLYING.get(level);
        if (pieces == null) return;
        pieces.removeIf(piece -> {
            FallingBlockEntity rock = piece.rock();
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, rock.getBoundingBox())) {
                float speed = (float) Math.min(6, Math.max(0, piece.startY() - rock.getY()));
                hit(level, entity, rock, 3F * piece.severity() + speed, piece.severity());
            }
            return rock.isRemoved() || rock.tickCount > 200;
        });
    }

    private static void hit(ServerLevel level, LivingEntity entity, Entity rock, float damage, int severity) {
        long now = level.getGameTime();
        if (now - entity.getPersistentData().getLong(LAST_HIT) < 10) return;
        if (!entity.hurt(level.damageSources().fallingBlock(rock), damage)) return;
        entity.getPersistentData().putLong(LAST_HIT, now);
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 * severity, severity - 1));

        double head = entity.getY() + entity.getBbHeight();
        level.sendParticles(CollapseFx.DUST_CLOUD.get(), entity.getX(), head - 0.2, entity.getZ(), 6, 0.35, 0.2, 0.35, 0.08);
        level.sendParticles(CollapseFx.PEBBLE.get(), entity.getX(), head, entity.getZ(), 18, 0.25, 0.1, 0.25, 0.18);
        level.playSound(null, entity.blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 1.6F, 0.6F);
        level.playSound(null, entity.blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 1.4F, 0.7F);
        if (entity instanceof ServerPlayer player) {
            float strength = Math.min(1.4F, 0.5F + damage / 14F);
            level.sendParticles(player, CollapseFx.IMPACT.get(), true,
                    player.getX(), player.getEyeY(), player.getZ(), 0, strength, 0, 0, 1);
            player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1F, 1F);
            player.setSprinting(false);
        }
    }

    private Debris() {
    }
}
