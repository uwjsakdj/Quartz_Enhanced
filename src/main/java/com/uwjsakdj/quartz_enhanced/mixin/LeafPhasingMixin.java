package com.uwjsakdj.quartz_enhanced.mixin;

import com.uwjsakdj.quartz_enhanced.effect.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.class)
public class LeafPhasingMixin {

    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void onGetCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                     CollisionContext context,
                                     CallbackInfoReturnable<VoxelShape> cir) {
        // 1. 碰撞上下文必须携带实体（EntityCollisionContext）
        if (!(context instanceof EntityCollisionContext entityContext)) return;

        // 2. 获取实体，并确认它是生物实体（只有 LivingEntity 才有状态效果）
        Entity entity = entityContext.getEntity();
        if (!(entity instanceof LivingEntity livingEntity)) return;

        // 3. 检查是否拥有穿叶效果
        if (!livingEntity.hasEffect(ModEffects.LEAF_PHASING.get())) return;

        // 4. 通过方块标签或特定方块判断是否可穿透
        //    红树根不在 #leaves 标签中，但它和树叶一样属于“树木植被”，需要单独兼容
        if (state.is(BlockTags.LEAVES)
                || state.is(Blocks.MANGROVE_ROOTS)){
            cir.setReturnValue(Shapes.empty());
        }
    }
}