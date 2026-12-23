package com.minesupports;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

public class MarkerItem extends Item {
    private final Supplier<? extends Block> mark;

    public MarkerItem(Properties properties, Supplier<? extends Block> mark) {
        super(properties);
        this.mark = mark;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !player.mayBuild()) return InteractionResult.FAIL;
        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockPos pos = level.getBlockState(clicked).getBlock() instanceof MarkBlock ? clicked : clicked.relative(face);
        BlockState current = level.getBlockState(pos);
        if (current.getBlock() instanceof MarkBlock) {
            if (!level.isClientSide) level.removeBlock(pos, false);
        } else {
            BlockState state = mark.get().defaultBlockState().setValue(MarkBlock.FACING, face);
            if (!current.isAir() || !state.canSurvive(level, pos)) return InteractionResult.FAIL;
            if (!level.isClientSide) {
                level.setBlockAndUpdate(pos, state);
                context.getItemInHand().hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
            }
        }
        level.playSound(player, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1F, 1F);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
