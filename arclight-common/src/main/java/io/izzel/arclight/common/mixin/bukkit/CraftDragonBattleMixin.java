package io.izzel.arclight.common.mixin.bukkit;

import io.izzel.arclight.common.bridge.core.world.level.dimension.end.EnderDragonFightBridge;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import org.bukkit.craftbukkit.boss.CraftDragonBattle;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = CraftDragonBattle.class, remap = false)
public abstract class CraftDragonBattleMixin {

    @Redirect(method = "setPreviouslyKilled(Z)V", remap = false,
        at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/world/level/dimension/end/EnderDragonFight;hasPreviouslyKilledDragon:Z", remap = true))
    private void arclight$setPreviouslyKilled(EnderDragonFight fight, boolean killed) {
        ((EnderDragonFightBridge) fight).bridge$setPreviouslyKilled(killed);
    }
}
