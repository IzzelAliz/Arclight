package io.izzel.arclight.common.mixin.core.core.dispenser;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.izzel.arclight.common.bridge.core.world.level.TreeCaptureBridge;
import io.izzel.arclight.common.bridge.core.world.level.WorldBridge;
import io.izzel.arclight.common.mod.util.TreeCapture;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.GrowPlantDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.craftbukkit.util.CraftLocation;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.world.StructureGrowEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GrowPlantDispenseBehavior.class)
public abstract class GrowPlantDispenseBehaviorMixin {

    @WrapMethod(method = "execute")
    private DispenseResult arclight$grow(BlockSource source, ItemStack dispensed, Operation<DispenseResult> original,
            @Share("feedback") LocalRef<Runnable> feedback) {
        ServerLevel level = source.level();
        BlockPos target = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        DispenseResult result = CraftEventFactory.handleBlockDispenseEvent(source, target, dispensed, (DispenseBehavior) (Object) this);
        if (result != null) return result;

        var previous = TreeCapture.growth;
        var growth = new TreeCapture.Growth();
        TreeCapture.JoinResult<DispenseResult> capture;
        TreeCapture.growth = growth;
        try {
            capture = ((TreeCaptureBridge) level).bridge$captureTreeOrJoin(() -> original.call(source, dispensed));
        } finally {
            TreeCapture.growth = previous;
        }
        if (feedback.get() == null) return capture.value();
        if (capture.ownedRoot() && !capture.states().isEmpty()) {
            var location = CraftLocation.toBukkit(target, ((WorldBridge) level).bridge$getWorld());
            List<org.bukkit.block.BlockState> blocks = new ArrayList<>(capture.states());
            var type = growth.treeType();
            StructureGrowEvent structure = null;
            if (type != null) {
                structure = new StructureGrowEvent(location, type, false, null, blocks);
                structure.callEvent();
            }
            var fertilize = new BlockFertilizeEvent(location.getBlock(), null, blocks);
            fertilize.setCancelled(structure != null && structure.isCancelled());
            if (fertilize.callEvent()) {
                for (var block : blocks) {
                    TreeCapture.apply(block);
                    if (block instanceof CraftBlockState snapshot && snapshot.getPosition().getY() == target.getY()
                            && level.getBlockState(snapshot.getPosition()) == snapshot.getHandle()) {
                        ((WorldBridge) level).bridge$forge$notifyAndUpdatePhysics(snapshot.getPosition(), null,
                            snapshot.getHandle(), snapshot.getHandle(), snapshot.getFlags(), 512);
                    }
                }
            }
        }
        feedback.get().run();
        return capture.value();
    }

    // Both native growth attempts share a single proposal buffer; feedback follows the final event.
    @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;levelEvent(ILnet/minecraft/core/BlockPos;I)V"), require = 1, allow = 1)
    private void arclight$feedback(ServerLevel level, int event, BlockPos target, int data, Operation<Void> original,
            @Share("feedback") LocalRef<Runnable> feedback) {
        feedback.set(() -> original.call(level, event, target, data));
    }
}
