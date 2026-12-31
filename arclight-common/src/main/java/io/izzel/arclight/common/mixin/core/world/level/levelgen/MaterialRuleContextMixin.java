package io.izzel.arclight.common.mixin.core.world.level.levelgen;

import io.izzel.arclight.common.bridge.core.world.level.levelgen.MaterialRuleContextBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(MaterialRuleContext.class)
public class MaterialRuleContextMixin implements MaterialRuleContextBridge {

    @Unique
    private ServerLevel arclight$level;

    @Override
    public ServerLevel bridge$getLevel() {
        return this.arclight$level;
    }

    @Override
    public void bridge$setLevel(ServerLevel level) {
        this.arclight$level = level;
    }
}
