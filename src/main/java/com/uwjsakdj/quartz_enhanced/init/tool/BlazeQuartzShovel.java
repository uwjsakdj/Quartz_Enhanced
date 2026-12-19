package com.uwjsakdj.quartz_enhanced.init.tool;

import com.uwjsakdj.quartz_enhanced.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BlazeQuartzShovel extends ShovelItem {

    public static final Tier BLAZE_QUARTZ_SHOVEL_TIER = new Tier() {
        @Override public int getUses() { return 1796; }
        @Override public float getSpeed() { return 9.0F; }
        @Override public float getAttackDamageBonus() { return 5.5F; }
        @Override public int getLevel() { return 3; }
        @Override public int getEnchantmentValue() { return 10; }
        @Override public @NotNull Ingredient getRepairIngredient() {
            return Ingredient.of(ModItems.BLAZE_QUARTZ_INGOT.get());
        }
    };

    private static final float SEED_DROP_CHANCE = 0.5F;

    public BlazeQuartzShovel() {
        super(BLAZE_QUARTZ_SHOVEL_TIER, 0, -3.0F,
                new Item.Properties().durability(1796).fireResistant());
    }

    // 攻击生物时点燃 5 秒
    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (!attacker.level().isClientSide) {
            target.setSecondsOnFire(5);
        }
        return result;
    }

    // ==================== 潜行 + 右键：烧尽周围植物 ====================

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player != null && player.isShiftKeyDown()) {
            // 优先以点击的方块为中心（对着高草丛右键时，高草丛本身就在中心）
            List<BlockPos> plants = findPlants(level, context.getClickedPos());
            if (plants.isEmpty()) {
                // 点击位置周围没有植物，回退到以玩家为中心
                plants = findPlants(level, player.blockPosition());
            }
            if (!plants.isEmpty()) {
                burnPlants(level, player, context.getItemInHand(), context.getHand(), plants);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.useOn(context);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            List<BlockPos> plants = findPlants(level, player.blockPosition());
            if (!plants.isEmpty()) {
                burnPlants(level, player, stack, hand, plants);
                return InteractionResultHolder.success(stack);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    // 以 center 为中心，搜索 5×5×3 范围内的可烧植物
    private static List<BlockPos> findPlants(Level level, BlockPos center) {
        List<BlockPos> plants = new ArrayList<>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (isBurnablePlant(level.getBlockState(pos))) {
                        plants.add(pos);
                    }
                }
            }
        }
        return plants;
    }

    // 执行燃烧、粒子、掉落、耐久消耗
    private static void burnPlants(Level level, Player player, ItemStack stack, InteractionHand hand, List<BlockPos> plants) {
        if (level.isClientSide) return;

        int burnedCount = 0;
        for (BlockPos pos : plants) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            burnedCount++;

            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.FLAME,
                        pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5,
                        3, 0.2, 0.2, 0.2, 0.02);
                serverLevel.sendParticles(ParticleTypes.SMOKE,
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        2, 0.2, 0.2, 0.2, 0.02);
            }

            if (level.random.nextFloat() < SEED_DROP_CHANCE) {
                Block.popResource(level, pos, new ItemStack(ModItems.ROASTED_SEEDS.get(), 1));
            }
        }

        stack.hurtAndBreak(burnedCount, player, (p) -> p.broadcastBreakEvent(hand));

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    // 判断方块是否为“可被烧尽的植物”（排除重要作物）
    private static boolean isBurnablePlant(BlockState state) {
        Block block = state.getBlock();
        // 排除玩家种植的重要作物
        if (block instanceof SaplingBlock) return false;
        if (block instanceof SweetBerryBushBlock) return false;
        if (block instanceof CropBlock) return false;
        if (block instanceof StemBlock) return false;
        if (block instanceof AttachedStemBlock) return false;
        if (block instanceof NetherWartBlock) return false;
        if (block instanceof SugarCaneBlock) return false;
        // 其余 BushBlock 和 DoublePlantBlock 都可以烧
        if (block instanceof BushBlock) return true;
        return block instanceof DoublePlantBlock;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level,
                                @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.quartz_enhanced.blaze_quartz_shovel.skill")
                .withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}