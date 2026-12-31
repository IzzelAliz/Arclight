package io.izzel.arclight.common.mixin.core.server;

import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.common.mod.util.ArclightCaptures;
import io.izzel.arclight.common.mod.util.BukkitOptionParser;
import io.papermc.paper.plugin.PluginInitializerManager;
import joptsimple.OptionParser;
import joptsimple.OptionSet;
import net.minecraft.server.Main;
import net.minecraft.server.dedicated.DedicatedServerSettings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

@Mixin(Main.class)
public class MainMixin {

    @Inject(method = "main([Ljava/lang/String;)V", at = @At("HEAD"), remap = false)
    private static void arclight$captureBukkitOptions(String[] args, CallbackInfo ci) throws java.io.IOException {
        OptionSet options = new BukkitOptionParser().parse(args);
        ArclightCaptures.captureBukkitOptions(options);
        io.papermc.paper.configuration.PaperConfigurationsInitializer.load(options);
    }

    @Decorate(method = "main([Ljava/lang/String;)V", at = @At(value = "INVOKE", target = "Ljoptsimple/OptionParser;parse([Ljava/lang/String;)Ljoptsimple/OptionSet;"), remap = false, require = 1, expect = 1, allow = 1)
    private static OptionSet arclight$parseNativeOptions(OptionParser parser, String[] args) throws Throwable {
        return (OptionSet) DecorationOps.callsite().invoke(parser, BukkitOptionParser.filterNativeArguments(parser, ArclightCaptures.getBukkitOptions(), args));
    }

    @Decorate(method = "main([Ljava/lang/String;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/ServerPacksSource;createPackRepository(Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;)Lnet/minecraft/server/packs/repository/PackRepository;"), remap = false, require = 1, expect = 1, allow = 1)
    private static net.minecraft.server.packs.repository.PackRepository arclight$refreshBuiltinPacks(
        net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess access,
        @io.izzel.arclight.mixin.Local(ordinal = -1) boolean safeModeEnabled) throws Throwable {
        var repository = (net.minecraft.server.packs.repository.PackRepository) DecorationOps.callsite().invoke(access);
        if (!safeModeEnabled) {
            io.papermc.paper.datapack.DynamicBuiltinPacks.refreshAllMetadata(access);
        }
        return repository;
    }

    @Inject(method = "main([Ljava/lang/String;)V", remap = false, require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;info(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"))
    private static void arclight$initSettings(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local DedicatedServerSettings settings) throws Exception {
        OptionSet options = ArclightCaptures.getBukkitOptions();
        File commandFile = (File) options.valueOf("commands-settings");
        YamlConfiguration commands = YamlConfiguration.loadConfiguration(commandFile);
        commands.options().copyDefaults(true);
        try (var defaults = new InputStreamReader(Main.class.getClassLoader().getResourceAsStream("configurations/commands.yml"), StandardCharsets.UTF_8)) {
            commands.setDefaults(YamlConfiguration.loadConfiguration(defaults));
        }
        commands.save(commandFile);

        var registries = io.papermc.paper.configuration.StandaloneRegistries.load();
        var directory = ((File) options.valueOf("paper-settings-directory")).toPath();
        io.papermc.paper.configuration.PaperConfigurations.setup(directory).generateMissingConfigurations(registries,
            io.papermc.paper.configuration.transformation.ServerPropertiesAccess.of(settings));
    }

    @Inject(method = "main([Ljava/lang/String;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/Bootstrap;bootStrap()V"), remap = false)
    private static void arclight$loadPluginProviders(String[] args, CallbackInfo ci) throws Exception {
        PluginInitializerManager.load(ArclightCaptures.getBukkitOptions());
    }
}