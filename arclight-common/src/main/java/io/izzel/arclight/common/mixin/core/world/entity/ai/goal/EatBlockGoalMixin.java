package io.izzel.arclight.common.mixin.core.world.entity.ai.goal;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.EatBlockGoal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EatBlockGoal.class)
public class EatBlockGoalMixin {

    @Shadow @Final private Mob mob;

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"), require = 1, allow = 1)
    private BlockState arclight$edibleState(BlockState state, @Share("edible") LocalRef<BlockState> edible) {
        edible.set(state);
        return state;
    }

    // Keep both native grief checks and the unconditional mob.ate() after each branch.
    @ModifyExpressionValue(method = "tick", at = {
        @At(value = "INVOKE", ordinal = 0, target = "Ljava/lang/Boolean;booleanValue()Z", remap = false),
        @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraftforge/event/ForgeEventFactory;getMobGriefingEvent(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)Z", remap = false),
        @At(value = "INVOKE", ordinal = 0, target = "Lnet/neoforged/neoforge/event/EventHooks;canEntityGrief(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)Z", remap = false)
    }, require = 1, allow = 1)
    private boolean arclight$eatPlant(boolean allowed, @Local(ordinal = 0) BlockPos pos, @Share("edible") LocalRef<BlockState> edible) {
        return CraftEventFactory.callEntityChangeBlockEvent(this.mob, pos, edible.get().getFluidState().createLegacyBlock(), !allowed);
    }

    @ModifyExpressionValue(method = "tick", at = {
        @At(value = "INVOKE", ordinal = 1, target = "Ljava/lang/Boolean;booleanValue()Z", remap = false),
        @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraftforge/event/ForgeEventFactory;getMobGriefingEvent(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)Z", remap = false),
        @At(value = "INVOKE", ordinal = 1, target = "Lnet/neoforged/neoforge/event/EventHooks;canEntityGrief(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)Z", remap = false)
    }, require = 1, allow = 1)
    private boolean arclight$eatGrass(boolean allowed, @Local(ordinal = 1) BlockPos below) {
        return CraftEventFactory.callEntityChangeBlockEvent(this.mob, below, Blocks.DIRT.defaultBlockState(), !allowed);
    }
}
