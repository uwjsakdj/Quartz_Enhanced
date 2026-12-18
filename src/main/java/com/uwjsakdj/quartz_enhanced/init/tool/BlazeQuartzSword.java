package com.uwjsakdj.quartz_enhanced.init.tool;

import com.uwjsakdj.quartz_enhanced.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class BlazeQuartzSword extends SwordItem {

    public static final Tier BLAZE_QUARTZ_TIER = new Tier() {
        @Override public int getUses() { return 1796; }
        @Override public float getSpeed() { return 10.0F; }
        @Override public float getAttackDamageBonus() { return 6.0F; } // 基础伤害 6+1+1=8
        @Override public int getLevel() { return 4; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public @NotNull Ingredient getRepairIngredient() {
            return Ingredient.of(ModItems.BLAZE_QUARTZ_INGOT.get());
        }
    };

    public BlazeQuartzSword() {
        // 基础伤害和攻速沿用自然石英剑的参数
        super(BLAZE_QUARTZ_TIER, -1, -2.4F, new Item.Properties().durability(1796).fireResistant());
    }

    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (attacker.level().isClientSide) return result;

        // 1. 被动：攻击生物时使其着火（5秒）
        target.setSecondsOnFire(5);

        // 2. 攻击冷却判定：玩家必须打满攻速才计数
        if (attacker instanceof Player player) {
            // 0.9F 是原版判定"有效攻击"的常用阈值，留 10% 容错避免玩家的手速误差
            if (player.getAttackStrengthScale(0.5F) < 0.9F) {
                // 刷刀未打满 → 不推进连击，不刷新时间戳
                return result;
            }
        }

        // 3. 连击判定逻辑
        long currentTime = attacker.level().getGameTime();
        CompoundTag tag = stack.getOrCreateTag();
        long lastHitTime = tag.getLong("LastHitTime");
        int comboCount = tag.getInt("ComboCount");

        // 👈 连击窗口从 200 ticks 收紧到 80 ticks（4秒）
        if (currentTime - lastHitTime <= 80) {
            comboCount++;
        } else {
            comboCount = 1;
        }

        // 如果达成 4 连击
        if (comboCount >= 4) {
            triggerAoeFire(attacker);
            comboCount = 0; // 触发后重置连击
        }

        // 保存状态到物品 NBT
        tag.putLong("LastHitTime", currentTime);
        tag.putInt("ComboCount", comboCount);

        return result;
    }

    //触发 AOE 火焰及粒子动画
    private void triggerAoeFire(LivingEntity attacker) {
        Level level = attacker.level();
        Vec3 look = attacker.getLookAngle();
        Vec3 start = attacker.position().add(0, attacker.getEyeHeight(), 0);

        // 判定范围：正前方 3 格，左右扩展 1.5 格
        AABB area = attacker.getBoundingBox().expandTowards(look.scale(3.0)).inflate(1.5);
        List<LivingEntity> targets = level.getEntitiesOfClass(
                LivingEntity.class,
                area,
                e -> e != attacker && e.isAlive() && !e.isSpectator()
        );

        // 1. 对前方范围内的生物点火（8秒）
        for (LivingEntity target : targets) {
            target.setSecondsOnFire(8);
        }

        // 2. 播放音效和粒子
        if (level instanceof ServerLevel serverLevel) {
            // 播放烈焰人射击音效，增加打击感
            level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                    SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.8F);

            // 粒子效果：火焰粒子向前方呈扇形涌出
            for (int i = 0; i < 30; i++) {
                // 让粒子略微有些散布，形成向前涌动的视觉效果
                double offsetX = (level.random.nextDouble() - 0.5) * 1.5;
                double offsetY = (level.random.nextDouble() - 0.5);
                double offsetZ = (level.random.nextDouble() - 0.5) * 1.5;

                // 计算粒子位置（起点在玩家眼睛前方）
                double x = start.x + look.x * (i * 0.1) + offsetX;
                double y = start.y + look.y * (i * 0.1) + offsetY;
                double z = start.z + look.z * (i * 0.1) + offsetZ;

                serverLevel.sendParticles(ParticleTypes.FLAME, x, y, z, 1, 0, 0, 0, 0.01);
            }

            // 额外加一点熔岩粒子作为爆点
            serverLevel.sendParticles(ParticleTypes.LAVA, start.x, start.y, start.z, 10, 0.5, 0.5, 0.5, 0.1);
        }
    }
}