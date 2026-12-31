package io.izzel.arclight.forge.mixin.core.world.entity.monster;

import io.izzel.arclight.common.bridge.core.world.entity.ShearableBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

@Mixin(SulfurCube.class)
public abstract class SulfurCubeShearMixin_Forge {

    @Decorate(method = "mobInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/cubemob/SulfurCube;shear(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/sounds/SoundSource;Lnet/minecraft/world/item/ItemStack;)V"), require = 1, allow = 1)
    private void arclight$playerShear(SulfurCube cube, ServerLevel level, SoundSource source,
                                    ItemStack tool, Player player, InteractionHand hand) throws Throwable {
        List<ItemStack> defaults = new ArrayList<>(1);
        defaults.add(cube.getItemBySlot(EquipmentSlot.BODY).copy());
        var event = CraftEventFactory.handlePlayerShearEntityEvent(player, cube, tool, hand, defaults);
        if (event != null && event.isCancelled()) {
            DecorationOps.cancel().invoke((InteractionResult) InteractionResult.CONSUME);
            return;
        }
        var bridge = (ShearableBridge) cube;
        List<ItemStack> previous = bridge.bridge$swapShearDrops(event == null ? defaults : CraftItemStack.asNMSCopy(event.getDrops()));
        try {
            DecorationOps.callsite().invoke(cube, level, source, tool);
        } finally {
            bridge.bridge$swapShearDrops(previous);
        }
    }
}
