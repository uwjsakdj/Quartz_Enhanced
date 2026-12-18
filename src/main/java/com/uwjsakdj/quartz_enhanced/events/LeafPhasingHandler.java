package com.uwjsakdj.quartz_enhanced.events;

import com.uwjsakdj.quartz_enhanced.effect.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = "quartz_enhanced", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class LeafPhasingHandler {

    private static final UUID LEAF_SLOW_UUID = UUID.fromString("b3c4d5e6-f7a8-9b0c-1d2e-3f4a5b6c7d8e");
    private static final String LEAF_SLOW_NAME = "leaf_phasing_slow";

    // ==================== 1. 浆果丛免疫 ====================
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {

        LivingEntity living = event.getEntity();

        if (!living.hasEffect(ModEffects.LEAF_PHASING.get())) return;

        if (event.getSource().is(DamageTypes.SWEET_BERRY_BUSH)) {
            event.setCanceled(true);
        }
    }

    // ==================== 2. 穿叶减速 ====================
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide) return;

        AttributeInstance speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr == null) return;

        boolean hasEffect = player.hasEffect(ModEffects.LEAF_PHASING.get());
        boolean inLeaves = hasEffect && isInLeaves(player);

        if (inLeaves) {
            if (speedAttr.getModifier(LEAF_SLOW_UUID) == null) {
                speedAttr.addTransientModifier(new AttributeModifier(
                        LEAF_SLOW_UUID,
                        LEAF_SLOW_NAME,
                        -0.15D,
                        AttributeModifier.Operation.MULTIPLY_TOTAL
                ));
            }
        } else {
            if (speedAttr.getModifier(LEAF_SLOW_UUID) != null) {
                speedAttr.removeModifier(LEAF_SLOW_UUID);
            }
        }
    }

    // ==================== 辅助方法：检测玩家碰撞箱是否与叶子相交 ====================
    private static boolean isInLeaves(Player player) {
        Level level = player.level();
        AABB box = player.getBoundingBox().inflate(0.1);

        int minX = (int) Math.floor(box.minX);
        int maxX = (int) Math.floor(box.maxX);
        int minY = (int) Math.floor(box.minY);
        int maxY = (int) Math.floor(box.maxY);
        int minZ = (int) Math.floor(box.minZ);
        int maxZ = (int) Math.floor(box.maxZ);

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    BlockState state = level.getBlockState(mutable);
                    if (state.is(BlockTags.LEAVES) || state.is(Blocks.MANGROVE_ROOTS)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}