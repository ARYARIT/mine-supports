package com.minesupports;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

public class DustParticle extends TextureSheetParticle {
    public enum Kind { CLOUD, HAZE, STREAM, PEBBLE }

    private final Kind kind;
    private final float startSize;
    private final float endSize;
    private final float maxAlpha;
    private final float spin;

    public DustParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
                        SpriteSet sprites, Kind kind) {
        super(level, x, y, z);
        this.kind = kind;
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        this.hasPhysics = true;
        pickSprite(sprites);
        float vary = 0.75F + random.nextFloat() * 0.5F;
        switch (kind) {
            case CLOUD -> {
                lifetime = 60 + random.nextInt(50);
                startSize = 0.35F * vary;
                endSize = 1.5F * vary;
                maxAlpha = 0.8F;
                friction = 0.93F;
                gravity = -0.004F;
            }
            case HAZE -> {
                lifetime = 220 + random.nextInt(120);
                startSize = 1.0F * vary;
                endSize = 2.3F * vary;
                maxAlpha = 0.34F;
                friction = 0.96F;
                gravity = 0.002F;
            }
            case STREAM -> {
                lifetime = 30 + random.nextInt(20);
                startSize = endSize = 0.07F * vary;
                maxAlpha = 0.95F;
                friction = 0.98F;
                gravity = 0.45F;
            }
            default -> {
                lifetime = 35 + random.nextInt(30);
                startSize = endSize = 0.08F * vary;
                maxAlpha = 1F;
                friction = 0.98F;
                gravity = 1F;
                yd += random.nextDouble() * 0.08;
            }
        }
        spin = kind == Kind.STREAM ? 0F : (random.nextFloat() - 0.5F) * (kind == Kind.PEBBLE ? 0.5F : 0.035F);
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        quadSize = startSize;
        alpha = kind == Kind.CLOUD || kind == Kind.HAZE ? 0F : maxAlpha;
        tint(level, BlockPos.containing(x, y, z));
    }

    private void tint(ClientLevel level, BlockPos start) {
        int rock = 0x8F887E;
        BlockPos.MutableBlockPos pos = start.mutable();
        for (int i = 0; i < 10; i++) {
            BlockState state = level.getBlockState(pos);
            MapColor color = state.getMapColor(level, pos);
            if (!state.isAir() && color != MapColor.NONE) {
                rock = color.col;
                break;
            }
            pos.move(0, 1, 0);
        }
        float dust = kind == Kind.PEBBLE ? 0.1F : 0.5F;
        float shade = 0.85F + random.nextFloat() * 0.25F;
        setColor(Math.min(1F, Mth.lerp(dust, (rock >> 16 & 255) / 255F, 0.70F) * shade),
                Math.min(1F, Mth.lerp(dust, (rock >> 8 & 255) / 255F, 0.64F) * shade),
                Math.min(1F, Mth.lerp(dust, (rock & 255) / 255F, 0.55F) * shade));
    }

    @Override
    public void tick() {
        oRoll = roll;
        super.tick();
        if (!onGround) roll += spin;
        float life = Math.min(1F, (float) age / lifetime);
        if (kind == Kind.CLOUD || kind == Kind.HAZE) {
            quadSize = Mth.lerp(1F - (1F - life) * (1F - life), startSize, endSize);
            float fadeIn = Math.min(1F, age / (kind == Kind.HAZE ? 30F : 4F));
            float fadeOut = Math.min(1F, (1F - life) / 0.55F);
            alpha = maxAlpha * fadeIn * fadeOut;
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double reach = quadSize * 1.3;
            double distance = camera.distanceToSqr(this.x, this.y, this.z);
            if (distance < reach * reach) {
                ImpactOverlay.inDust(alpha * (float) (1 - Math.sqrt(distance) / reach), rCol, gCol, bCol);
            }
        } else if (kind == Kind.STREAM && onGround) {
            remove();
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
