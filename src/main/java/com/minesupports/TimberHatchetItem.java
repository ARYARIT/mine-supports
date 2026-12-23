package com.minesupports;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class TimberHatchetItem extends Item {
    public static final int STRIKE_PERIOD = 10;
    private static final int STRIKES_PER_LOG = 3;
    private static final String STRIKES = "minesupports.strikes";

    private record Material(TagKey<Item> tag, Component name) {
    }

    public TimberHatchetItem(Properties properties) {
        super(properties);
    }

    private static Material material(BlockState state) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        for (WoodType wood : WoodType.values()) {
            if (!path.equals(wood.id + "_support")) continue;
            ResourceLocation log = ResourceLocation.withDefaultNamespace(wood.id + (wood.flammable ? "_log" : "_stem"));
            return new Material(wood.logs, BuiltInRegistries.ITEM.get(log).getDescription());
        }
        TagKey<Item> steel = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/steel"));
        return new Material(steel, Component.translatable("item.minesupports.steel_ingot"));
    }

    private static MutableComponent problem(Player player, BlockState state, BlockPos pos, Vec3 hit) {
        if (!(state.getBlock() instanceof SupportBlock)) return Component.translatable("minesupports.repair.aim");
        if (!player.mayBuild() || !player.level().mayInteract(player, pos)) {
            return Component.translatable("minesupports.repair.protected");
        }
        if (state.getValue(SupportBlock.CRACK) == 0) return Component.translatable("minesupports.repair.intact");
        if (SupportBlock.aimedSpot(state, pos, hit) != state.getValue(SupportBlock.SPOT)) {
            return Component.translatable("minesupports.repair.aim");
        }
        Material material = material(state);
        if (!player.getOffhandItem().is(material.tag())) {
            return Component.translatable("minesupports.repair.material", material.name());
        }
        return null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockState state = level.getBlockState(context.getClickedPos());
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND
                || !(state.getBlock() instanceof SupportBlock)) {
            return InteractionResult.PASS;
        }
        MutableComponent problem = problem(player, state, context.getClickedPos(), context.getClickLocation());
        if (problem != null) {
            if (!level.isClientSide) player.displayClientMessage(problem.withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.FAIL;
        }
        player.getPersistentData().putInt(STRIKES, 0);
        player.startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !oldStack.is(newStack.getItem());
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public void onUseTick(Level world, LivingEntity living, ItemStack stack, int remaining) {
        if (!(world instanceof ServerLevel level) || !(living instanceof Player player)) return;
        int elapsed = getUseDuration(stack, living) - remaining;
        if (elapsed % STRIKE_PERIOD != STRIKE_PERIOD / 2) return;

        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        MutableComponent problem = hit.getType() == HitResult.Type.BLOCK
                ? problem(player, state, pos, hit.getLocation())
                : Component.translatable("minesupports.repair.aim");
        if (problem != null) {
            player.getPersistentData().putInt(STRIKES, 0);
            if (state.getBlock() instanceof SupportBlock && state.getValue(SupportBlock.CRACK) > 0) {
                player.displayClientMessage(problem.withStyle(ChatFormatting.GOLD), true);
            }
            return;
        }

        Vec3 point = hit.getLocation();
        int strike = player.getPersistentData().getInt(STRIKES) + 1;
        player.getPersistentData().putInt(STRIKES, strike % STRIKES_PER_LOG);
        player.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1F, 0.8F + level.random.nextFloat() * 0.3F);
        level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 0.6F, 1.1F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                point.x, point.y, point.z, 8, 0.08, 0.08, 0.08, 0.05);
        if (strike < STRIKES_PER_LOG) {
            String bar = "■".repeat(strike) + "□".repeat(STRIKES_PER_LOG - strike);
            player.displayClientMessage(Component.translatable("minesupports.repair.progress", bar), true);
            return;
        }
        repair(level, player, stack, pos, state);
    }

    private void repair(ServerLevel level, Player player, ItemStack stack, BlockPos pos, BlockState state) {
        int capacity = Strength.of(state.getBlock()).capacity();
        SupportData data = SupportData.get(level);
        int health = data.health.getOrDefault(pos, Cracks.healthFor(state.getValue(SupportBlock.CRACK), capacity));
        health = Math.min(capacity, health + (capacity + 3) / 4);
        if (Cracks.stage(health, capacity) == 0) health = capacity;
        data.health.put(pos.immutable(), health);
        data.setDirty();

        player.getOffhandItem().consume(1, player);
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        Cracks.show(level, pos, health, capacity);
        level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1F, 0.7F);
        level.sendParticles(ParticleTypes.WAX_ON,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.35, 0.4, 0.35, 0);

        boolean done = health == capacity;
        player.displayClientMessage(Component.translatable(done ? "minesupports.repair.done" : "minesupports.repair.partial",
                health * 100 / capacity).withStyle(done ? ChatFormatting.GREEN : ChatFormatting.YELLOW), true);
    }
}
