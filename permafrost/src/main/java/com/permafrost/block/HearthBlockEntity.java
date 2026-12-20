package com.permafrost.block;

import com.permafrost.PermafrostConfig;
import com.permafrost.warmth.Environment;
import com.permafrost.warmth.WarmthData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class HearthBlockEntity extends BlockEntity {
    public static final float MAX_FUEL = 24000.0F;
    private static final int BOIL_TIME = 400;

    private float fuel;
    private int units;       // portions of water in the bucket (3 = full bucket)
    private int timer;       // melting / boiling progress in ticks
    private int meltTime = 800;

    public HearthBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEARTH.get(), pos, state);
    }

    public float getFuel() { return fuel; }
    public int getUnits() { return units; }

    public void addFuel(float amount) {
        fuel = Math.min(MAX_FUEL, fuel + amount);
        setChanged();
    }

    public void setUnits(int units) {
        this.units = units;
        setChanged();
    }

    public void startMelting(int ticks) {
        this.meltTime = ticks;
        this.timer = 0;
        this.units = 0;
        setChanged();
    }

    public void resetBucket() {
        this.timer = 0;
        this.units = 0;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("fuel", fuel);
        tag.putInt("units", units);
        tag.putInt("timer", timer);
        tag.putInt("meltTime", meltTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        fuel = tag.getFloat("fuel");
        units = tag.getInt("units");
        timer = tag.getInt("timer");
        meltTime = tag.contains("meltTime") ? tag.getInt("meltTime") : 800;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HearthBlockEntity be) {
        if (!state.getValue(HearthBlock.LIT)) {
            return;
        }
        int lvl = state.getValue(HearthBlock.LEVEL);

        // Better hearths burn slower; weather makes an open fire burn faster.
        float rate = 1.0F - 0.25F * lvl;
        if (!Environment.hasRoof(level, pos)) {
            if (level.isThundering()) {
                rate *= 3.0F;
            } else if (level.isRaining()) {
                rate *= 1.8F;
            }
        }
        be.fuel -= rate;
        if (be.fuel <= 0.0F) {
            be.fuel = 0.0F;
            level.setBlock(pos, state.setValue(HearthBlock.LIT, false), 3);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            be.setChanged();
            return;
        }

        BucketContent content = state.getValue(HearthBlock.BUCKET);
        if (content == BucketContent.ICE) {
            be.timer++;
            if (be.timer >= be.meltTime) {
                be.timer = 0;
                be.units = 3;
                level.setBlock(pos, state.setValue(HearthBlock.BUCKET, BucketContent.WATER), 3);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 1.0F);
                be.setChanged();
            }
        } else if (content == BucketContent.WATER) {
            be.timer++;
            if (be.timer >= BOIL_TIME) {
                be.timer = 0;
                level.setBlock(pos, state.setValue(HearthBlock.BUCKET, BucketContent.HOT), 3);
                level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.6F);
                be.setChanged();
            }
        }

        if (level.getGameTime() % 20L == 0L) {
            heatPlayers(level, pos, lvl);
        }
        if (level.getGameTime() % 100L == 0L) {
            be.setChanged();
        }
    }

    private static void heatPlayers(Level level, BlockPos pos, int lvl) {
        double radius = 5.0D + 2.0D * lvl;
        float heat = (float) (PermafrostConfig.HEARTH_HEAT.get() * (1.0D + 0.35D * lvl));
        AABB box = new AABB(pos).inflate(radius);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, box)) {
            double dist = Math.sqrt(p.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D));
            if (dist > radius) {
                continue;
            }
            float falloff = (float) (1.0D - dist / radius);
            float enclosure = Environment.enclosure(level, p.blockPosition());
            float mult = 1.0F + 0.8F * enclosure;
            if (enclosure <= 0.0F) {
                if (level.isThundering()) {
                    mult *= 0.6F;
                } else if (level.isRaining()) {
                    mult *= 0.8F;
                }
            }
            WarmthData.add(p, heat * falloff * mult);
        }
    }
}
