package io.izzel.arclight.common.mixin.core.server.commands;

import com.llamalad7.mixinextras.sugar.Local;
import io.papermc.paper.command.brigadier.BukkitPermissionPredicate;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.server.commands.RandomCommand;
import net.minecraft.server.permissions.PermissionProviderCheck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Predicate;

@Mixin(RandomCommand.class)
public abstract class RandomCommandMixin {

    @ModifyArg(method = "register(Lcom/mojang/brigadier/CommandDispatcher;)V", index = 0, require = 1, allow = 1,
        at = @At(value = "INVOKE", remap = false, target = "Lcom/mojang/brigadier/builder/LiteralArgumentBuilder;requires(Ljava/util/function/Predicate;)Lcom/mojang/brigadier/builder/ArgumentBuilder;"))
    private static Predicate<?> arclight$resetPermission(Predicate<?> original) {
        return original instanceof PermissionProviderCheck<?> check && check.test() == CommandPermissionLevels.LEVEL_GAMEMASTERS
            ? new BukkitPermissionPredicate<>("minecraft.command.random.reset") : original;
    }

    @ModifyArg(method = "drawRandomValueTree(Ljava/lang/String;Z)Lcom/mojang/brigadier/builder/LiteralArgumentBuilder;", index = 0, require = 1, allow = 1,
        at = @At(value = "INVOKE", remap = false, target = "Lcom/mojang/brigadier/builder/RequiredArgumentBuilder;requires(Ljava/util/function/Predicate;)Lcom/mojang/brigadier/builder/ArgumentBuilder;"))
    private static Predicate<?> arclight$sequencePermission(Predicate<?> original, @Local(argsOnly = true) boolean announce) {
        return original instanceof PermissionProviderCheck<?> check && check.test() == CommandPermissionLevels.LEVEL_GAMEMASTERS
            ? new BukkitPermissionPredicate<>(announce ? "minecraft.command.random.sequence.roll" : "minecraft.command.random.sequence.value") : original;
    }
}
