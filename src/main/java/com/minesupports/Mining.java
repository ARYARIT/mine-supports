package com.minesupports;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.*;

@EventBusSubscriber(modid = MineSupports.ID)
public final class Mining {
    public static final TagKey<Block> COLLAPSIBLE = tag("collapsible");
    public static final TagKey<Block> BEARING = tag("bearing");
    public static final TagKey<Block> LOOSE = tag("loose");
    public static final GameRules.Key<GameRules.BooleanValue> RULE =
            GameRules.register("mineCollapse", GameRules.Category.UPDATES, GameRules.BooleanValue.create(true));
    public static final GameRules.Key<GameRules.IntegerValue> SEVERITY =
            GameRules.register("mineCollapseSeverity", GameRules.Category.UPDATES, GameRules.IntegerValue.create(2));

    private static final int MAX_QUEUE = 1200;
    private static final int WEAR_PERIOD = 100;
    private static final Map<ServerLevel, Queue> QUEUES = new WeakHashMap<>();

    private record Fall(long time, int depth) {
    }

    private record Check(long time, int depth) {
    }

    private static final class Queue {
        final Map<UUID, Long> shaken = new HashMap<>();
        final Map<BlockPos, Check> checks = new HashMap<>();
        final Map<BlockPos, Fall> falls = new LinkedHashMap<>();
        final List<BlockPos> wear = new ArrayList<>();
        final Map<BlockPos, Long> landings = new HashMap<>();
        BlockPos cloudAt = BlockPos.ZERO;
        long cloudTime = -100;
    }

    private static TagKey<Block> tag(String name) {
        return BlockTags.create(ResourceLocation.fromNamespaceAndPath(MineSupports.ID, name));
    }

    private static Queue queue(ServerLevel level) {
        return QUEUES.computeIfAbsent(level, key -> new Queue());
    }

    private static int severity(ServerLevel level) {
        return Math.max(1, Math.min(3, level.getGameRules().getInt(SEVERITY)));
    }

    private static int maxDepth(ServerLevel level) {
        return 2 + severity(level) * 2;
    }

    public static boolean isCeiling(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(COLLAPSIBLE)
                && level.getBlockState(pos.below()).canBeReplaced()
                && !level.canSeeSky(pos.above());
    }

    public static boolean naturallyStable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        int span = state.is(BEARING) ? 3 : state.is(LOOSE) ? 1 : 2;
        if (severity(level) == 3) span--;
        for (int x = -span; x <= span; x++) {
            for (int z = -span; z <= span; z++) {
                BlockPos side = pos.offset(x, 0, z);
                BlockState under = level.getBlockState(side.below());
                if (!level.getBlockState(side).canBeReplaced() && !under.canBeReplaced() && !Strength.of(under.getBlock()).supports()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static List<BlockPos> supportsAround(ServerLevel level, BlockPos center, int range, int down, int up) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-range, -down, -range), center.offset(range, up, range))) {
            if (level.isLoaded(pos) && Strength.of(level.getBlockState(pos).getBlock()).supports()) found.add(pos.immutable());
        }
        return found;
    }

    public static List<BlockPos> covering(ServerLevel level, BlockPos ceiling, List<BlockPos> supports) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos support : supports) {
            int radius = Strength.of(level.getBlockState(support).getBlock()).radius();
            int below = ceiling.getY() - support.getY();
            if (below >= 0 && below <= 6
                    && Math.abs(support.getX() - ceiling.getX()) <= radius
                    && Math.abs(support.getZ() - ceiling.getZ()) <= radius) {
                found.add(support);
            }
        }
        return found;
    }

    private static void check(ServerLevel level, BlockPos center, int depth) {
        if (depth > maxDepth(level)) return;
        Queue queue = queue(level);
        List<BlockPos> supports = supportsAround(level, center, 11, 6, 5);
        SupportData data = SupportData.get(level);
        for (BlockPos mutable : BlockPos.betweenClosed(center.offset(-5, 0, -5), center.offset(5, 5, 5))) {
            if (queue.falls.size() >= MAX_QUEUE) return;
            if (!level.isLoaded(mutable) || !isCeiling(level, mutable) || naturallyStable(level, mutable)) continue;
            BlockPos pos = mutable.immutable();
            List<BlockPos> holders = covering(level, pos, supports);
            if (!holders.isEmpty()) {
                holders.forEach(h -> {
                    BlockState holder = level.getBlockState(h);
                    data.track(h, health(data, h, holder, Strength.of(holder.getBlock())));
                });
                continue;
            }
            if (queue.falls.containsKey(pos)) continue;
            int base = depth == 0 ? 50 + level.random.nextInt(30) : 8 + level.random.nextInt(8);
            int delay = base + (int) Math.sqrt(pos.distSqr(center)) * 2;
            queue.falls.put(pos, new Fall(level.getGameTime() + delay, depth));
        }
    }

    public static void schedule(ServerLevel level, BlockPos pos) {
        if (level.getGameRules().getBoolean(RULE)) later(level, pos, 2, 0);
    }

    private static void later(ServerLevel level, BlockPos pos, int delay, int depth) {
        if (depth > maxDepth(level)) return;
        Map<BlockPos, Check> checks = queue(level).checks;
        if (depth > 0) {
            for (BlockPos other : checks.keySet()) {
                if (other.distSqr(pos) <= 4) return;
            }
        }
        checks.put(pos.immutable(), new Check(level.getGameTime() + delay, depth));
    }

    private static void warn(ServerLevel level, BlockPos pos, BlockState state, long left) {
        CollapseFx.precursor(level, pos, left);
        if (left < 20 && level.random.nextInt(6) == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5, pos.getY() - 0.1, pos.getZ() + 0.5, 6, 0.3, 0, 0.3, 0.02);
            sound(level, pos, SoundEvents.DEEPSLATE_BREAK, 1F, 0.5F);
        } else if (level.random.nextInt(20) == 0) {
            sound(level, pos, SoundEvents.GRAVEL_BREAK, 0.8F, 0.5F);
        }
    }

    private static void sound(ServerLevel level, BlockPos pos, SoundEvent event, float volume, float pitch) {
        level.playSound(null, pos, event, SoundSource.BLOCKS, volume, pitch);
    }

    static boolean pending(ServerLevel level, BlockPos ceiling) {
        return queue(level).falls.containsKey(ceiling);
    }

    private static void fall(ServerLevel level, BlockPos pos, int depth) {
        CeilingCrackBlock.clear(level, pos);
        if (!isCeiling(level, pos) || naturallyStable(level, pos)) return;
        BlockState state = level.getBlockState(pos);
        List<BlockPos> supports = supportsAround(level, pos, 8, 6, 0);
        if (!covering(level, pos, supports).isEmpty()) return;
        int severity = severity(level);
        if (severity < 3 && state.is(BEARING) && !supports.isEmpty() && level.random.nextInt(severity == 1 ? 3 : 6) == 0) {
            sound(level, pos, SoundEvents.DEEPSLATE_BREAK, 1F, 0.5F);
            return;
        }

        drop(level, pos, state, severity);
        int radius = severity - 1 + level.random.nextInt(2);
        int fallen = 1 + dome(level, pos, supports, severity, radius);

        int extra = level.random.nextInt(severity + 1);
        BlockPos.MutableBlockPos above = pos.mutable().move(0, radius, 0);
        for (int i = 0; i < extra; i++) {
            above.move(0, 1, 0);
            if (!isCeiling(level, above) || !covering(level, above, supports).isEmpty()) break;
            drop(level, above.immutable(), level.getBlockState(above), severity);
            fallen++;
        }
        airBlast(level, pos, severity, fallen);
        Queue queue = queue(level);
        if (level.getGameTime() - queue.cloudTime >= 8 || queue.cloudAt.distSqr(pos) > 25) {
            queue.cloudTime = level.getGameTime();
            queue.cloudAt = pos;
            CollapseFx.collapse(level, pos, severity, fallen);
        }
        sound(level, pos, SoundEvents.DEEPSLATE_BREAK, 2F, 0.5F);
        sound(level, pos, SoundEvents.GRAVEL_FALL, 2F, 0.5F);

        if (level.random.nextInt(8) == 0) sound(level, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, 1F, 0.5F);
        if (level.random.nextInt(12) == 0) sound(level, pos, SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 0.5F);
        shake(level, pos, severity);

        for (BlockPos support : supports) {
            if (support.distSqr(pos) <= 49 && level.random.nextInt(3) == 0) {
                damage(level, support, severity * (3 + fallen));
            }
        }

        later(level, above.above(), 4, depth + 1);
        if (level.random.nextInt(30) < severity) later(level, pos.above(), 200 + level.random.nextInt(200), depth + 2);
    }

    private static int dome(ServerLevel level, BlockPos center, List<BlockPos> supports, int severity, int radius) {
        int budget = 7 * severity;
        int fallen = 0;
        for (int dy = 0; dy <= radius; dy++) {
            int r = radius - dy;
            for (BlockPos mutable : BlockPos.betweenClosed(center.offset(-r, dy, -r), center.offset(r, dy, r))) {
                if (fallen >= budget) return fallen;
                int dx = mutable.getX() - center.getX();
                int dz = mutable.getZ() - center.getZ();
                if (dx * dx + dz * dz > r * r + level.random.nextInt(2)) continue;
                BlockPos pos = mutable.immutable();
                if (!isCeiling(level, pos) || !covering(level, pos, supports).isEmpty()) continue;
                queue(level).falls.remove(pos);
                drop(level, pos, level.getBlockState(pos), severity);
                fallen++;
            }
        }
        return fallen;
    }

    private static void airBlast(ServerLevel level, BlockPos pos, int severity, int fallen) {
        if (fallen < 3) return;
        AABB area = new AABB(pos).inflate(5, 3, 5);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (entity.isSpectator() || entity instanceof ServerPlayer player && player.getAbilities().flying) continue;
            double dx = entity.getX() - pos.getX() - 0.5;
            double dz = entity.getZ() - pos.getZ() - 0.5;
            double distance = Math.max(1, Math.sqrt(dx * dx + dz * dz));
            double force = Math.min(1.0, 0.08 * severity * Math.sqrt(fallen)) / distance;
            entity.push(dx / distance * force, 0.15, dz / distance * force);
            entity.hurtMarked = true;
        }
    }

    private static void drop(ServerLevel level, BlockPos pos, BlockState state, int severity) {
        CeilingCrackBlock.clear(level, pos);
        BlockState debris = state.is(Blocks.STONE) ? Blocks.COBBLESTONE.defaultBlockState()
                : state.is(Blocks.DEEPSLATE) ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : state;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 25, 0.5, 0.3, 0.5, 0.05);
        level.sendParticles(CollapseFx.DUST_CLOUD.get(),
                pos.getX() + 0.5, pos.getY() - 0.3, pos.getZ() + 0.5, 1 + severity / 2, 0.4, 0.2, 0.4, 0.03);
        if (level.random.nextInt(5) == 0) {
            level.destroyBlock(pos, false);
            Debris.shower(level, pos, CollapseFx.floor(level, pos), severity);
            crumble(level, pos);
        } else {
            BlockPos floor = CollapseFx.floor(level, pos);
            Debris.track(level, FallingBlockEntity.fall(level, pos, debris), severity);
            Map<BlockPos, Long> landings = queue(level).landings;
            if (landings.size() < 64 && pos.getY() > floor.getY()) {
                landings.put(floor, level.getGameTime() + (long) Math.sqrt((pos.getY() - floor.getY()) * 50.0));
            }
        }
    }

    private static void crumble(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos floor = from.mutable();
        for (int i = 0; i < 24 && level.getBlockState(floor.below()).isAir(); i++) floor.move(0, -1, 0);
        Block rubble = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(MineSupports.ID, "rubble"));
        int amount = 2 + level.random.nextInt(3);
        BlockPos below = floor.below();
        BlockState under = level.getBlockState(below);
        if (under.is(rubble) && under.getValue(SnowLayerBlock.LAYERS) < 8) {
            int layers = Math.min(8, under.getValue(SnowLayerBlock.LAYERS) + amount);
            level.setBlockAndUpdate(below, under.setValue(SnowLayerBlock.LAYERS, layers));
            return;
        }
        BlockState placed = rubble.defaultBlockState().setValue(SnowLayerBlock.LAYERS, amount);
        if (level.getBlockState(floor).isAir() && placed.canSurvive(level, floor)) level.setBlockAndUpdate(floor, placed);
    }

    private static void shake(ServerLevel level, BlockPos pos, int severity) {
        long now = level.getGameTime();
        Map<UUID, Long> shaken = queue(level).shaken;
        for (ServerPlayer player : level.players()) {
            double distance = player.blockPosition().distSqr(pos);
            if (distance > 576 || now - shaken.getOrDefault(player.getUUID(), 0L) < 6) continue;
            shaken.put(player.getUUID(), now);
            if (distance < 64) {
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40 + 20 * severity));
            }
        }
    }

    private static void damage(ServerLevel level, BlockPos pos, int amount) {
        SupportData data = SupportData.get(level);
        BlockState state = level.getBlockState(pos);
        Strength strength = Strength.of(state.getBlock());
        if (!strength.supports()) {
            if (data.health.remove(pos) != null) data.setDirty();
            return;
        }
        int left = health(data, pos, state, strength) - amount;
        data.setDirty();
        if (left <= 0) {
            data.health.remove(pos);
            level.destroyBlockProgress(pos.hashCode(), pos, -1);
            sound(level, pos, SoundEvents.WOOD_BREAK, 2F, 0.5F);
            sound(level, pos, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.8F, 0.6F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 40, 0.3, 0.4, 0.3, 0.15);
            level.destroyBlock(pos, false);
            CollapseFx.landing(level, pos);
            CollapseFx.tremor(level, pos, 0.5F);
            later(level, pos, 10, 0);
            for (BlockPos other : supportsAround(level, pos, 4, 2, 2)) {
                shock(level, other, Strength.of(level.getBlockState(other).getBlock()).capacity() / 6);
            }
            return;
        }
        data.health.put(pos.immutable(), left);
        sound(level, pos, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.3F, 0.4F);
        showDamage(level, pos, left, strength);
    }

    private static void shock(ServerLevel level, BlockPos pos, int amount) {
        BlockState state = level.getBlockState(pos);
        Strength strength = Strength.of(state.getBlock());
        if (!strength.supports()) return;
        int safe = Math.min(amount, health(SupportData.get(level), pos, state, strength) - 1);
        if (safe > 0) damage(level, pos, safe);
    }

    private static int health(SupportData data, BlockPos pos, BlockState state, Strength strength) {
        int fallback = state.getBlock() instanceof SupportBlock
                ? Cracks.healthFor(state.getValue(SupportBlock.CRACK), strength.capacity())
                : strength.capacity();
        return data.health.getOrDefault(pos, fallback);
    }

    private static void showDamage(ServerLevel level, BlockPos pos, int health, Strength strength) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SupportBlock) {
            Cracks.show(level, pos, health, strength.capacity());
            return;
        }
        int stage = 9 - health * 10 / strength.capacity();
        level.destroyBlockProgress(pos.hashCode(), pos, Math.max(-1, Math.min(9, stage)));
    }

    private static void wear(ServerLevel level, BlockPos pos) {
        SupportData data = SupportData.get(level);
        if (!data.health.containsKey(pos) || !level.isLoaded(pos)) return;
        BlockState state = level.getBlockState(pos);
        Strength strength = Strength.of(state.getBlock());
        if (!strength.supports()) {
            data.health.remove(pos);
            data.setDirty();
            return;
        }
        int over = load(level, pos) - strength.capacity() / 5;
        if (over > 0) {
            damage(level, pos, Math.min(over * severity(level), Math.max(1, strength.capacity() / 10)));
        }
        if (!data.health.containsKey(pos)) return;
        int left = data.health.get(pos);
        showDamage(level, pos, left, strength);
        if (Cracks.stage(left, strength.capacity()) >= 2) {
            sound(level, pos, SoundEvents.LADDER_STEP, 1.2F, 0.5F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, level.getBlockState(pos)),
                    pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0);
        }
    }

    public static int load(ServerLevel level, BlockPos support) {
        List<BlockPos> supports = supportsAround(level, support, 12, 6, 6);
        int radius = Strength.of(level.getBlockState(support).getBlock()).radius();
        double load = 0;
        for (BlockPos pos : BlockPos.betweenClosed(support.offset(-radius, 0, -radius), support.offset(radius, 6, radius))) {
            if (!isCeiling(level, pos) || naturallyStable(level, pos)) continue;
            BlockState state = level.getBlockState(pos);
            int weight = state.is(BEARING) ? 3 : state.is(LOOSE) ? 1 : 2;
            load += (double) weight / Math.max(1, covering(level, pos, supports).size());
        }
        return (int) Math.ceil(load);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        SupportData data = SupportData.get(level);
        if (data.health.remove(event.getPos()) != null) {
            data.setDirty();
            level.destroyBlockProgress(event.getPos().hashCode(), event.getPos(), -1);
        }
        schedule(level, event.getPos());
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        Strength strength = Strength.of(event.getPlacedBlock().getBlock());
        if (event.getLevel() instanceof ServerLevel level && strength.supports()) {
            SupportData data = SupportData.get(level);
            data.health.put(event.getPos().immutable(), strength.capacity());
            data.setDirty();
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        List<BlockPos> blocks = event.getAffectedBlocks();
        for (int i = 0; i < blocks.size(); i += 4) schedule(level, blocks.get(i));
        if (!level.getGameRules().getBoolean(RULE)) return;
        BlockPos center = BlockPos.containing(event.getExplosion().center());
        for (BlockPos support : supportsAround(level, center, 7, 5, 5)) {
            if (blocks.contains(support)) continue;
            int capacity = Strength.of(level.getBlockState(support).getBlock()).capacity();
            int amount = (int) (capacity * (0.8 - Math.sqrt(support.distSqr(center)) * 0.08));
            if (amount > 0) shock(level, support, amount);
        }
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.getGameRules().getBoolean(RULE)) return;
        Queue queue = queue(level);
        long now = level.getGameTime();

        List<Map.Entry<BlockPos, Check>> due = queue.checks.entrySet().stream()
                .filter(e -> e.getValue().time() <= now).limit(4)
                .map(e -> Map.entry(e.getKey(), e.getValue())).toList();
        for (Map.Entry<BlockPos, Check> entry : due) {
            queue.checks.remove(entry.getKey());
            check(level, entry.getKey(), entry.getValue().depth());
        }

        Map<BlockPos, Fall> falling = new LinkedHashMap<>();
        for (Map.Entry<BlockPos, Fall> entry : queue.falls.entrySet()) {
            if (entry.getValue().time() <= now) {
                if (falling.size() < 4 + severity(level) * 2) falling.put(entry.getKey(), entry.getValue());
            } else if (now % 5 == 0) {
                long left = entry.getValue().time() - now;
                if (left < 90 && isCeiling(level, entry.getKey())) {
                    CeilingCrackBlock.show(level, entry.getKey(), left < 20 ? 3 : left < 45 ? 2 : 1);
                }
                if (left < 50) warn(level, entry.getKey(), level.getBlockState(entry.getKey()), left);
            }
        }
        falling.forEach((pos, fall) -> {
            queue.falls.remove(pos);
            fall(level, pos, fall.depth());
        });

        queue.landings.entrySet().removeIf(entry -> {
            if (entry.getValue() > now) return false;
            CollapseFx.landing(level, entry.getKey());
            return true;
        });

        if (now % WEAR_PERIOD == 0 && queue.wear.isEmpty()) queue.wear.addAll(SupportData.get(level).health.keySet());
        for (int i = 0; i < 2 && !queue.wear.isEmpty(); i++) wear(level, queue.wear.remove(queue.wear.size() - 1));
    }
}
