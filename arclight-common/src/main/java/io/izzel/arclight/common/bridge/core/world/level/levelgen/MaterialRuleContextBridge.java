package io.izzel.arclight.common.bridge.core.world.level.levelgen;

import com.mojang.serialization.MapCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;

public interface MaterialRuleContextBridge {

    ServerLevel bridge$getLevel();

    void bridge$setLevel(ServerLevel level);

    record LevelBoundRule(MaterialRule delegate, ServerLevel level) implements MaterialRule {
        @Override
        public RuleEvaluator compile(MaterialRuleContext context) {
            ((MaterialRuleContextBridge) (Object) context).bridge$setLevel(this.level);
            return this.delegate.compile(context);
        }

        @Override
        public MapCodec<? extends MaterialRule> codec() {
            return this.delegate.codec();
        }
    }
}
