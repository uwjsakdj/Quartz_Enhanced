package com.uwjsakdj.quartz_enhanced.init.tool;

import com.uwjsakdj.quartz_enhanced.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BlazeQuartzKnife extends SwordItem {

    public static final Tier BLAZE_QUARTZ_KNIFE_TIER = new Tier() {
        @Override public int getUses() { return 1796; }
        @Override public float getSpeed() { return 8.0F; }
        @Override public float getAttackDamageBonus() { return 3.5F; }
        @Override public int getLevel() { return 3; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public @NotNull Ingredient getRepairIngredient() {
            return Ingredient.of(ModItems.BLAZE_QUARTZ_INGOT.get());
        }
    };

    public BlazeQuartzKnife() {
        super(BLAZE_QUARTZ_KNIFE_TIER, 1, -2.0F,
                new Properties().fireResistant());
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

    // 未装 FD 时显示红字提示
    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level,
                                @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (!ModList.get().isLoaded("farmersdelight")) {
            tooltip.add(Component.translatable("tooltip.quartz_enhanced.fd_missing")
                    .withStyle(ChatFormatting.RED));
        }
    }

    // 附魔兼容（与自然石英刀一致）
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        if (super.canApplyAtEnchantingTable(stack, enchantment)) return true;
        if (enchantment == Enchantments.BLOCK_EFFICIENCY) return true;
        if (ModList.get().isLoaded("farmersdelight")) {
            ResourceLocation id = BuiltInRegistries.ENCHANTMENT.getKey(enchantment);
            return id != null && "farmersdelight".equals(id.getNamespace()) && "backstabbing".equals(id.getPath());
        }
        return false;
    }
}