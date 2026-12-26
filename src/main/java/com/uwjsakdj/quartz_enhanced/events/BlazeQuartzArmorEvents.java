package com.uwjsakdj.quartz_enhanced.events;

import com.uwjsakdj.quartz_enhanced.item.BlazeQuartzArmorItem;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "quartz_enhanced", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BlazeQuartzArmorEvents {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!isFireDamage(event.getSource())) return;
        if (!hasAnyBlazeArmor(player)) return;

        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (isFireDamage(event.getSource())) return;
        if (event.getSource().getDirectEntity() instanceof Projectile) return;
        if (!hasAnyBlazeArmor(player)) return;

        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != player) {
            attacker.setSecondsOnFire(5);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide) return;
        if (!hasAnyBlazeArmor(player)) return;

        if (player.getRemainingFireTicks() > 0) {
            player.clearFire();
        }
    }

    private static boolean hasAnyBlazeArmor(Player player) {
        for (ItemStack armor : player.getArmorSlots()) {
            if (armor.getItem() instanceof BlazeQuartzArmorItem) return true;
        }
        return false;
    }

    private static boolean isFireDamage(DamageSource source) {
        return source.is(DamageTypes.IN_FIRE)
                || source.is(DamageTypes.ON_FIRE)
                || source.is(DamageTypes.LAVA)
                || source.is(DamageTypes.HOT_FLOOR)
                || source.is(DamageTypes.UNATTRIBUTED_FIREBALL)
                || source.is(DamageTypes.FIREBALL)
                || source.is(DamageTypes.DRAGON_BREATH)
                || source.is(DamageTypes.FIREWORKS);
    }
}