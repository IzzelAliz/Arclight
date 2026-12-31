package io.izzel.arclight.common.mixin.core.world.entity.monster;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.izzel.arclight.common.bridge.core.world.entity.LivingEntityBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SulfurCube.class)
public abstract class SulfurCubeKnockbackMixin {

    // Defer this write until the equipped cube's knockback has been accepted.
    @WrapWithCondition(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V", require = 1, allow = 1,
        at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, target = "Lnet/minecraft/world/entity/monster/cubemob/SulfurCube;needsSync:Z"))
    private boolean arclight$deferSync(SulfurCube cube, boolean sync) {
        return false;
    }

    @Decorate(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/cubemob/SulfurCube;addDeltaMovement(DDD)V"))
    private void arclight$knockback(SulfurCube cube, double x, double y, double z, double power) throws Throwable {
        var event = ((LivingEntityBridge) cube).bridge$callKnockbackEvent(power, new Vec3(x, y, z));
        if (!event.isCancelled()) {
            cube.needsSync = true;
            var delta = event.getKnockback();
            DecorationOps.callsite().invoke(cube, delta.getX(), delta.getY(), delta.getZ());
        }
    }
}
