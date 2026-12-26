package com.uwjsakdj.quartz_enhanced.events;

import com.uwjsakdj.quartz_enhanced.item.BlazeQuartzArmorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "quartz_enhanced", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BlazeQuartzArmorLavaWalkEvents {

    /** 脚部与岩浆表面的判定容差（格） */
    private static final double SURFACE_TOLERANCE = 0.5;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;

        // 必须穿齐四件
        if (!hasFullBlazeSet(player)) return;

        // 潜行时让玩家自然下沉
        if (player.isShiftKeyDown()) return;

        Level level = player.level();

        // 玩家在岩浆里且没有上浮 → 让原版岩浆游泳接管（避免多层岩浆卡在交界）
        BlockPos playerBlock = BlockPos.containing(player.getX(), player.getY(), player.getZ());
        boolean playerInLava = level.getFluidState(playerBlock).is(FluidTags.LAVA);
        if (playerInLava && player.getDeltaMovement().y <= 0) {
            return;
        }

        // 向下扫描 2 格找最近的源岩浆方块（流动岩浆返回 null，不可站立）
        BlockPos lavaPos = findSourceLavaSurface(player, level);
        if (lavaPos == null) return;

        double surfaceY = lavaPos.getY() + 1.0;
        double feetY = player.getY();

        if (Math.abs(feetY - surfaceY) > SURFACE_TOLERANCE) return;

        // 钳制到岩浆表面
        player.setPos(player.getX(), surfaceY, player.getZ());
        player.setDeltaMovement(player.getDeltaMovement().x, 0, player.getDeltaMovement().z);
        player.fallDistance = 0;
        player.setOnGround(true);
    }

    /** 向下扫描，找到玩家脚部附近的源岩浆方块；流动岩浆返回 null */
    private static BlockPos findSourceLavaSurface(Player player, Level level) {
        BlockPos feet = BlockPos.containing(player.getX(), player.getY(), player.getZ());
        for (int dy = 0; dy >= -2; dy--) {
            BlockPos p = feet.offset(0, dy, 0);
            FluidState fs = level.getFluidState(p);
            if (fs.is(FluidTags.LAVA)) {
                return fs.isSource() ? p : null;
            }
        }
        return null;
    }

    private static boolean hasFullBlazeSet(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof BlazeQuartzArmorItem
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof BlazeQuartzArmorItem
                && player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof BlazeQuartzArmorItem
                && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof BlazeQuartzArmorItem;
    }
}