package io.izzel.arclight.common.bridge.core.world.level.block;

import com.destroystokyo.paper.event.block.TNTPrimeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.event.block.BlockBurnEvent;

public interface FireBlockBridge {

    boolean bridge$canBurn(Block block);

    @SuppressWarnings("removal")
    static boolean allowBurn(Level level, BlockPos pos, BlockPos source, BlockState oldState) {
        var target = CraftBlock.at(level, pos);
        if (!new BlockBurnEvent(target, CraftBlock.at(level, source)).callEvent()) {
            return false;
        }
        if (!(oldState.getBlock() instanceof TntBlock)) {
            return true;
        }
        return CraftEventFactory.callTNTPrimeEvent(level, pos, org.bukkit.event.block.TNTPrimeEvent.PrimeCause.FIRE, null, source)
            && new TNTPrimeEvent(target, TNTPrimeEvent.PrimeReason.FIRE, null).callEvent();
    }
}
