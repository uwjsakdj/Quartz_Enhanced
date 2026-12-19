package com.uwjsakdj.quartz_enhanced.init.tool;

import com.uwjsakdj.quartz_enhanced.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BlazeQuartzAxe extends AxeItem {

    private static final long SWITCH_COOLDOWN = 400L; // 20秒

    public static final Tier BLAZE_QUARTZ_AXE_TIER = new Tier() {
        @Override public int getUses() { return 1796; }
        @Override public float getSpeed() { return 9.0F; }
        @Override public float getAttackDamageBonus() { return 9.0F; }
        @Override public int getLevel() { return 3; }
        @Override public int getEnchantmentValue() { return 10; }
        @Override public @NotNull Ingredient getRepairIngredient() {
            return Ingredient.of(ModItems.BLAZE_QUARTZ_INGOT.get());
        }
    };

    public BlazeQuartzAxe() {
        super(BLAZE_QUARTZ_AXE_TIER, 0, -3.0F,
                new Item.Properties().durability(1796).fireResistant());
    }

    public static boolean isCharcoalMode(ItemStack stack) {
        return stack.getOrCreateTag().getBoolean("CharcoalMode");
    }

    // 👈 攻击生物时点燃 5 秒（与烈焰石英剑一致）
    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        if (!attacker.level().isClientSide) {
            target.setSecondsOnFire(5);
        }
        return result;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getOrCreateTag();
        long currentTime = level.getGameTime();
        long lastSwitch = tag.getLong("ModeSwitchCooldown");

        if (currentTime - lastSwitch < SWITCH_COOLDOWN) {
            if (!level.isClientSide) {
                long remaining = (SWITCH_COOLDOWN - (currentTime - lastSwitch)) / 20 + 1;
                player.displayClientMessage(
                        Component.translatable("message.quartz_enhanced.blaze_quartz_axe.cooldown", remaining)
                                .withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        boolean newMode = !isCharcoalMode(stack);
        tag.putBoolean("CharcoalMode", newMode);
        tag.putLong("ModeSwitchCooldown", currentTime);

        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    newMode ? SoundEvents.FIRECHARGE_USE : SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.PLAYERS, 1.0F, newMode ? 1.2F : 1.0F);
            player.displayClientMessage(
                    Component.translatable(newMode
                                    ? "message.quartz_enhanced.blaze_quartz_axe.mode_charcoal"
                                    : "message.quartz_enhanced.blaze_quartz_axe.mode_normal")
                            .withStyle(newMode ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean mineBlock(@NotNull ItemStack stack, @NotNull Level level,
                             @NotNull BlockState state, @NotNull BlockPos pos, @NotNull LivingEntity entity) {
        boolean result = super.mineBlock(stack, level, state, pos, entity);
        if (!level.isClientSide && isCharcoalMode(stack) && state.is(BlockTags.LOGS)) {
            stack.hurtAndBreak(1, entity, (e) -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        return result;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level,
                                @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        boolean charcoal = isCharcoalMode(stack);
        tooltip.add(Component.translatable("tooltip.quartz_enhanced.blaze_quartz_axe.mode",
                        Component.translatable(charcoal
                                ? "tooltip.quartz_enhanced.blaze_quartz_axe.mode_charcoal"
                                : "tooltip.quartz_enhanced.blaze_quartz_axe.mode_normal"))
                .withStyle(charcoal ? ChatFormatting.GOLD : ChatFormatting.GRAY));

        if (level != null) {
            long currentTime = level.getGameTime();
            long lastSwitch = stack.getOrCreateTag().getLong("ModeSwitchCooldown");
            if (currentTime - lastSwitch < SWITCH_COOLDOWN) {
                long remaining = (SWITCH_COOLDOWN - (currentTime - lastSwitch)) / 20 + 1;
                tooltip.add(Component.translatable("tooltip.quartz_enhanced.blaze_quartz_axe.cooldown", remaining)
                        .withStyle(ChatFormatting.RED));
            }
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}