package com.uwjsakdj.quartz_enhanced.block.entity;

import com.uwjsakdj.quartz_enhanced.recipe.ModRecipes;
import com.uwjsakdj.quartz_enhanced.recipe.ResonanceRecipe;
import com.uwjsakdj.quartz_enhanced.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Objects;

public class ResonanceWorkbenchBlockEntity extends BlockEntity implements WorldlyContainer {

    public static final int SLOT_COUNT = 6;
    public static final int RESONANCE_SLOT = 2;
    public static final int OUTPUT_SLOT = 5;
    public static final int[] WAITING_SLOTS = {0, 1, 3, 4};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int progress = 0;
    private int maxProgress = 0;
    private ResonanceRecipe currentRecipe = null;

    // 爆炸判定相关状态
    private boolean explosionChecked = false;
    private boolean willExplode = false;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> maxProgress;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> progress = value;
                case 1 -> maxProgress = value;
            }
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public ResonanceWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RESONANCE_WORKBENCH.get(), pos, state);
    }

    public ContainerData getContainerData() {
        return data;
    }

    // ===================== tick =====================

    public void tick(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
        if (level.isClientSide) return;

        boolean changed = false;

        if (currentRecipe != null && currentRecipe.matches(this, level) && canOutput(currentRecipe)) {

            // 1. 合成开始时，掷骰子判定是否爆炸（只判定一次）
            if (progress == 0 && !explosionChecked) {
                float safetyChance = currentRecipe.getSafety() / 1000.0F;
                this.willExplode = level.random.nextFloat() >= safetyChance;
                this.explosionChecked = true;
                // 注：这里原本的 changed = true 是多余的，因为紧接着 progress++ 也会设为 true
            }

            progress++;
            changed = true;

            // 2. 如果判定会爆炸，且进度达到 50%
            if (willExplode && progress >= maxProgress / 2) {

                // 1. 清空内部的所有物品
                this.clearContent();

                // 2. 将方块直接替换为空气
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());

                double ex = pos.getX() + 0.5;
                double ey = pos.getY() + 0.5;
                double ez = pos.getZ() + 0.5;

                // 3. 获取自定义伤害类型
                ResourceKey<DamageType> damageTypeKey = ResourceKey.create(
                        Registries.DAMAGE_TYPE,
                        new ResourceLocation("quartz_enhanced", "resonance_workbench_explosion")
                );
                DamageSource customSource = new DamageSource(
                        Objects.requireNonNull(level.registryAccess())
                                .registryOrThrow(Registries.DAMAGE_TYPE)
                                .getHolderOrThrow(damageTypeKey)
                );

                // 4. 手动对范围内实体造成伤害
                AABB area = new AABB(ex - 4, ey - 4, ez - 4, ex + 4, ey + 4, ez + 4);
                for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
                    double distSq = entity.distanceToSqr(ex, ey, ez);
                    if (distSq < 16.0) {
                        float damage = (float) (1.0 - distSq / 16.0) * 20.0F;
                        entity.hurt(customSource, damage);
                    }
                }

                // 5. 手动生成爆炸粒子（视觉）
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, ex, ey, ez, 1, 0, 0, 0, 0);
                    serverLevel.sendParticles(ParticleTypes.EXPLOSION, ex, ey, ez, 10, 1.0, 1.0, 1.0, 0.1);
                }

                // 6. 手动破坏周围方块（模拟爆炸威力，不破坏高抗性方块）
                for (int dx = -4; dx <= 4; dx++) {
                    for (int dy = -4; dy <= 4; dy++) {
                        for (int dz = -4; dz <= 4; dz++) {
                            BlockPos targetPos = pos.offset(dx, dy, dz);
                            BlockState targetState = level.getBlockState(targetPos);
                            // 简单距离衰减，越远越不可能破坏
                            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                            if (dist > 4.0) continue;
                            // 保留基岩等高抗性方块
                            float resistance = targetState.getBlock().getExplosionResistance();
                            if (resistance < 100.0F) {
                                // 距离越近破坏概率越高（原版爆炸也是概率破坏）
                                if (level.random.nextFloat() < (1.0F - (float) dist / 4.0F)) {
                                    level.setBlockAndUpdate(targetPos, Blocks.AIR.defaultBlockState());
                                }
                            }
                        }
                    }
                }

                // 7. 播放音效
                level.playSound(null, ex, ey, ez, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 1.0F);

                // 清空状态并重置
                progress = 0;
                maxProgress = 0;
                currentRecipe = null;
                explosionChecked = false;
                willExplode = false;
                setChanged();
                return;
            }

            // 3. 正常完成合成
            if (progress >= maxProgress) {
                craftItem(currentRecipe);
                progress = 0;
                maxProgress = 0;
                currentRecipe = null;
                explosionChecked = false;
                willExplode = false;
            }
        } else {
            ResonanceRecipe recipe = findMatchingRecipe(level);
            if (recipe != null && canOutput(recipe)) {
                currentRecipe = recipe;
                maxProgress = recipe.getTime();
                progress = 0;
                explosionChecked = false;
                willExplode = false;
                changed = true;
            } else if (progress != 0 || maxProgress != 0 || currentRecipe != null) {
                progress = 0;
                maxProgress = 0;
                currentRecipe = null;
                explosionChecked = false;
                willExplode = false;
                changed = true;
            }
        }

        if (changed) {
            setChanged();
        }
    }

    private ResonanceRecipe findMatchingRecipe(Level level) {
        return level.getRecipeManager()
                .getAllRecipesFor(ModRecipes.RESONANCE_TYPE.get())
                .stream()
                .filter(r -> r.matches(this, level))
                .findFirst()
                .orElse(null);
    }

    private boolean canOutput(ResonanceRecipe recipe) {
        ItemStack result = recipe.getResultItem(Objects.requireNonNull(level).registryAccess());
        ItemStack output = items.get(OUTPUT_SLOT);
        if (output.isEmpty()) return true;
        if (!output.is(result.getItem())) return false;
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private void craftItem(ResonanceRecipe recipe) {
        ItemStack result = recipe.getResultItem(Objects.requireNonNull(level).registryAccess());
        ItemStack output = items.get(OUTPUT_SLOT);
        if (output.isEmpty()) {
            items.set(OUTPUT_SLOT, result.copy());
        } else {
            output.grow(result.getCount());
        }

        items.get(RESONANCE_SLOT).shrink(1);
        for (int slot : WAITING_SLOTS) {
            items.get(slot).shrink(1);
        }
        setChanged();
    }

    // ===================== NBT =====================

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        progress = tag.getInt("Progress");
        maxProgress = tag.getInt("MaxProgress");
        explosionChecked = tag.getBoolean("ExplosionChecked");
        willExplode = tag.getBoolean("WillExplode");
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("Progress", progress);
        tag.putInt("MaxProgress", maxProgress);
        tag.putBoolean("ExplosionChecked", explosionChecked);
        tag.putBoolean("WillExplode", willExplode);
    }

    // ===================== Container =====================

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int amount) {
        return ContainerHelper.removeItem(items, slot, amount);
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
        return new int[]{0, 1, 2, 3, 4, 5};
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, @NotNull ItemStack stack, @Nullable Direction direction) {
        return index < OUTPUT_SLOT;
    }

    @Override
    public boolean canTakeItemThroughFace(int index, @NotNull ItemStack stack, @NotNull Direction direction) {
        return index == OUTPUT_SLOT;
    }
}