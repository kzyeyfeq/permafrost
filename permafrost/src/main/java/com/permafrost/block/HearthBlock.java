package com.permafrost.block;

import com.permafrost.PermafrostConfig;
import com.permafrost.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/**
 * The hearth: a fuel-hungry campfire that keeps players warm, can hold a bucket on top
 * (melt ice into water, boil it) and can be upgraded.
 */
public class HearthBlock extends BaseEntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 2);
    public static final EnumProperty<BucketContent> BUCKET = EnumProperty.create("bucket", BucketContent.class);

    private static final VoxelShape OUTLINE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 11.0D, 16.0D);
    private static final VoxelShape COLLISION = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 6.0D, 15.0D);

    public HearthBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(LIT, false)
                .setValue(LEVEL, 0)
                .setValue(BUCKET, BucketContent.NONE));
    }

    public static int lightLevel(BlockState state) {
        return state.getValue(LIT) ? 14 : 0;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, LEVEL, BUCKET);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return OUTLINE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return COLLISION;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HearthBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModBlockEntities.HEARTH.get(), HearthBlockEntity::serverTick);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && state.getValue(BUCKET) != BucketContent.NONE) {
            Block.popResource(level, pos, new ItemStack(Items.BUCKET));
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    // ------------------------------------------------------------------ interaction

    private static boolean isIceItem(ItemStack s) {
        return s.is(Items.ICE) || s.is(Items.PACKED_ICE) || s.is(Items.BLUE_ICE);
    }

    private static int meltTicks(ItemStack s) {
        return s.is(Items.BLUE_ICE) ? 400 : s.is(Items.PACKED_ICE) ? 600 : 800;
    }

    private static boolean handles(ItemStack held, BlockState state) {
        if (held.isEmpty()) {
            return true;
        }
        BucketContent bc = state.getValue(BUCKET);
        int lvl = state.getValue(LEVEL);
        if (held.is(Items.FLINT_AND_STEEL) || held.is(Items.FIRE_CHARGE)) return true;
        if (held.is(Items.BUCKET) && bc == BucketContent.NONE) return true;
        if (isIceItem(held) && bc == BucketContent.EMPTY) return true;
        if (held.is(Items.GLASS_BOTTLE) && (bc == BucketContent.WATER || bc == BucketContent.HOT)) return true;
        if (held.is(Items.COBBLESTONE) && lvl == 0 && held.getCount() >= 8) return true;
        if (held.is(Items.IRON_INGOT) && lvl == 1 && held.getCount() >= 4) return true;
        return ForgeHooks.getBurnTime(held, null) > 0;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!handles(held, state)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HearthBlockEntity be) {
            serverUse(state, level, pos, player, hand, held, be);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void serverUse(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                           ItemStack held, HearthBlockEntity be) {
        BucketContent bc = state.getValue(BUCKET);
        boolean lit = state.getValue(LIT);
        int lvl = state.getValue(LEVEL);
        boolean creative = player.getAbilities().instabuild;

        // --- bare hands: inspect, or sneak to take the bucket back
        if (held.isEmpty()) {
            if (player.isShiftKeyDown()) {
                takeBucket(state, level, pos, player, be, bc);
            } else {
                int secs = (int) (be.getFuel() / 20.0F);
                player.displayClientMessage(Component.translatable("msg.permafrost.hearth_status",
                        lvl + 1, String.format("%d:%02d", secs / 60, secs % 60),
                        Component.translatable("bucket.permafrost." + bc.getSerializedName())), true);
            }
            return;
        }

        // --- lighting
        if (held.is(Items.FLINT_AND_STEEL) || held.is(Items.FIRE_CHARGE)) {
            if (lit) {
                return;
            }
            if (be.getFuel() <= 0.0F) {
                player.displayClientMessage(Component.translatable("msg.permafrost.no_fuel"), true);
                return;
            }
            level.setBlock(pos, state.setValue(LIT, true), 3);
            level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F,
                    level.getRandom().nextFloat() * 0.4F + 0.8F);
            if (held.is(Items.FLINT_AND_STEEL)) {
                held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            } else if (!creative) {
                held.shrink(1);
            }
            return;
        }

        // --- bucket handling
        if (held.is(Items.BUCKET) && bc == BucketContent.NONE) {
            level.setBlock(pos, state.setValue(BUCKET, BucketContent.EMPTY), 3);
            be.resetBucket();
            level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.4F, 1.4F);
            if (!creative) {
                held.shrink(1);
            }
            return;
        }
        if (isIceItem(held) && bc == BucketContent.EMPTY) {
            be.startMelting(meltTicks(held));
            level.setBlock(pos, state.setValue(BUCKET, BucketContent.ICE), 3);
            level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            if (!creative) {
                held.shrink(1);
            }
            return;
        }
        if (held.is(Items.GLASS_BOTTLE) && (bc == BucketContent.WATER || bc == BucketContent.HOT)) {
            ItemStack result = bc == BucketContent.HOT
                    ? new ItemStack(ModItems.HOT_BREW.get())
                    : PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
            if (!creative) {
                held.shrink(1);
            }
            ItemHandlerHelper.giveItemToPlayer(player, result);
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            be.setUnits(be.getUnits() - 1);
            if (be.getUnits() <= 0) {
                be.resetBucket();
                level.setBlock(pos, state.setValue(BUCKET, BucketContent.EMPTY), 3);
            }
            return;
        }

        // --- upgrades
        if (held.is(Items.COBBLESTONE) && lvl == 0 && held.getCount() >= 8) {
            upgrade(state, level, pos, player, held, 8, lvl, creative);
            return;
        }
        if (held.is(Items.IRON_INGOT) && lvl == 1 && held.getCount() >= 4) {
            upgrade(state, level, pos, player, held, 4, lvl, creative);
            return;
        }

        // --- fuel
        int burn = ForgeHooks.getBurnTime(held, null);
        if (burn > 0) {
            if (be.getFuel() >= HearthBlockEntity.MAX_FUEL - 200.0F) {
                player.displayClientMessage(Component.translatable("msg.permafrost.full"), true);
                return;
            }
            be.addFuel(burn * PermafrostConfig.FUEL_MULTIPLIER.get().floatValue());
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
            boolean lava = held.is(Items.LAVA_BUCKET);
            if (!creative) {
                held.shrink(1);
            }
            if (lava) {
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.BUCKET));
            }
        }
    }

    private void upgrade(BlockState state, Level level, BlockPos pos, Player player, ItemStack held,
                         int cost, int lvl, boolean creative) {
        level.setBlock(pos, state.setValue(LEVEL, lvl + 1), 3);
        level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable("msg.permafrost.upgraded", lvl + 2), true);
        if (!creative) {
            held.shrink(cost);
        }
    }

    private void takeBucket(BlockState state, Level level, BlockPos pos, Player player,
                            HearthBlockEntity be, BucketContent bc) {
        if (bc == BucketContent.NONE) {
            return;
        }
        if (bc == BucketContent.ICE) {
            player.displayClientMessage(Component.translatable("msg.permafrost.ice_melting"), true);
            return;
        }
        ItemStack give;
        if ((bc == BucketContent.WATER || bc == BucketContent.HOT) && be.getUnits() >= 3) {
            give = new ItemStack(Items.WATER_BUCKET);
        } else {
            give = new ItemStack(Items.BUCKET);
            if (bc != BucketContent.EMPTY) {
                player.displayClientMessage(Component.translatable("msg.permafrost.water_spilled"), true);
            }
        }
        ItemHandlerHelper.giveItemToPlayer(player, give);
        be.resetBucket();
        level.setBlock(pos, state.setValue(BUCKET, BucketContent.NONE), 3);
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    // ------------------------------------------------------------------ client effects

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
        if (!state.getValue(LIT)) {
            return;
        }
        double x = pos.getX() + 0.5D + (rand.nextDouble() - 0.5D) * 0.4D;
        double y = pos.getY() + 0.35D;
        double z = pos.getZ() + 0.5D + (rand.nextDouble() - 0.5D) * 0.4D;
        if (rand.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0D, 0.01D, 0.0D);
        }
        if (rand.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.9D, z, 0.0D, 0.04D, 0.0D);
        }
        if (rand.nextInt(12) == 0) {
            level.playLocalSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.0F, false);
        }
        if (state.getValue(BUCKET) == BucketContent.HOT && rand.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5D, pos.getY() + 0.95D, pos.getZ() + 0.5D,
                    0.0D, 0.03D, 0.0D);
        }
    }
}
