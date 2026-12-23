package com.minesupports;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

import java.util.List;

public class GeoHammerItem extends Item {
    private static final int COOLDOWN = 100;

    public GeoHammerItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getEnchantmentValue() {
        return 14;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        boolean blocked = player != null && context.getHand() == InteractionHand.MAIN_HAND
                && player.getCooldowns().isOnCooldown(this)
                && player.getOffhandItem().getItem() instanceof BlockItem;
        return blocked ? InteractionResult.FAIL : InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        if (!(world instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.15F, 1.8F);
        context.getItemInHand().hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
        player.getCooldowns().addCooldown(this, COOLDOWN);
        Strength strength = Strength.of(state.getBlock());
        if (state.getBlock() instanceof RubbleBlock) {
            level.destroyBlock(pos, true);
        } else if (strength.supports()) {
            int left = SupportData.get(level).health.getOrDefault(pos, strength.capacity());
            tell(player, Component.translatable("minesupports.support", left * 100 / strength.capacity(),
                    Mining.load(level, pos), strength.capacity() / 5, strength.radius()), ChatFormatting.AQUA);
        } else {
            scan(level, player, pos);
        }
        return InteractionResult.SUCCESS;
    }

    private void scan(ServerLevel level, ServerPlayer player, BlockPos center) {
        List<BlockPos> supports = Mining.supportsAround(level, center, 11, 8, 6);
        int risk = 0;
        int held = 0;
        int cracked = 0;
        for (BlockPos pos : supports) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof SupportBlock) || state.getValue(SupportBlock.CRACK) == 0) continue;
            cracked++;
            level.sendParticles(player, new DustParticleOptions(new Vector3f(1F, 0.5F, 0F), 1.5F), true,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.4, 0.3, 0);
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -2, -5), center.offset(5, 5, 5))) {
            if (!Mining.isCeiling(level, pos) || Mining.naturallyStable(level, pos)) continue;
            boolean safe = !Mining.covering(level, pos, supports).isEmpty();
            if (safe) held++;
            else risk++;
            Vector3f color = safe ? new Vector3f(1F, 0.85F, 0F) : new Vector3f(1F, 0.1F, 0.1F);
            level.sendParticles(player, new DustParticleOptions(color, 1.2F), true,
                    pos.getX() + 0.5, pos.getY() - 0.1, pos.getZ() + 0.5, 4, 0.25, 0, 0.25, 0);
        }
        String key = risk > 0 ? "minesupports.danger" : held > 0 ? "minesupports.held" : "minesupports.safe";
        ChatFormatting color = risk > 0 ? ChatFormatting.RED : held > 0 ? ChatFormatting.YELLOW : ChatFormatting.GREEN;
        net.minecraft.network.chat.MutableComponent text = Component.translatable(key, risk, held);
        if (cracked > 0) text.append(" | ").append(Component.translatable("minesupports.cracked", cracked));
        tell(player, text, color);
    }

    private void tell(ServerPlayer player, net.minecraft.network.chat.MutableComponent text, ChatFormatting color) {
        player.displayClientMessage(text.withStyle(color), true);
    }
}
