package io.izzel.arclight.common.mixin.core.world.level.block.entity;

import com.llamalad7.mixinextras.sugar.Local;
import io.izzel.arclight.common.bridge.core.world.IInventoryBridge;
import io.izzel.arclight.common.mod.util.DistValidate;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftHumanEntity;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.entity.HumanEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntConsumer;

@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxBlockEntityMixin extends BlockEntityMixin implements IInventoryBridge, Container, io.izzel.arclight.common.bridge.core.world.level.block.entity.JukeboxBlockEntityBridge {

    // @formatter:off
    @Shadow private ItemStack item;
    @Shadow @Final private JukeboxSongPlayer jukeboxSongPlayer;
    @Shadow public abstract void setSongItemWithoutPlaying(ItemStack arg);
    // @formatter:on

    @Unique private Runnable arclight$playlistFallback;

    @Decorate(method = "tryToAdvancePlaylist", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Ljava/util/OptionalInt;ifPresentOrElse(Ljava/util/function/IntConsumer;Ljava/lang/Runnable;)V"))
    private void arclight$advancePlaylist(OptionalInt position, IntConsumer advance, Runnable otherwise) throws Throwable {
        Runnable previous = this.arclight$playlistFallback;
        this.arclight$playlistFallback = otherwise;
        try {
            DecorationOps.callsite().invoke(position, advance, otherwise);
        } finally {
            this.arclight$playlistFallback = previous;
        }
    }

    @Inject(method = "advancePlaylist", cancellable = true, require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/JukeboxBlockEntity;getTheItem()Lnet/minecraft/world/item/ItemStack;"))
    private void arclight$playlistEvent(Container playlist, int slot, CallbackInfo ci, @Local ItemStack recordItem) {
        if (!CraftEventFactory.callJukeboxPlaylistAdvanceEvent((JukeboxBlockEntity) (Object) this, playlist, slot, recordItem)) {
            if (this.arclight$playlistFallback != null) this.arclight$playlistFallback.run();
            ci.cancel();
        }
    }

    public List<HumanEntity> transaction = new ArrayList<>();
    private int maxStack = MAX_STACK;
    public boolean opened;

    @Override
    public int getMaxStackSize() {
        return maxStack;
    }

    @Override
    public List<ItemStack> getContents() {
        return Collections.singletonList(this.item);
    }

    @Override
    public void onOpen(CraftHumanEntity who) {
        transaction.add(who);
    }

    @Override
    public void onClose(CraftHumanEntity who) {
        transaction.remove(who);
    }

    @Override
    public List<HumanEntity> getViewers() {
        return transaction;
    }

    @Override
    public void setMaxStackSize(int size) {
        maxStack = size;
    }

    @Override
    public Location getLocation() {
        if (!DistValidate.isValid(level)) return null;
        return new Location(level.bridge$getWorld(), worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
    }

    @Redirect(method = "setSongItemWithoutPlaying(Lnet/minecraft/world/item/ItemStack;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;updateNeighborsAt(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;)V"))
    private void arclight$levelNullCheck(Level instance, BlockPos p_46673_, Block p_46674_) {
        if (instance != null) {
            instance.updateNeighborsAt(p_46673_, p_46674_);
        }
    }

    @Override
    public void setSongItemWithoutPlaying(ItemStack itemstack, long ticksSinceSongStarted) {
        this.item = itemstack;
        this.jukeboxSongPlayer.song = null;
        JukeboxSong.fromStack(itemstack).ifPresent(song -> this.jukeboxSongPlayer.setSongWithoutPlaying(song, ticksSinceSongStarted));
        if (this.level != null) {
            this.level.updateNeighborsAt(this.getBlockPos(), this.getBlockState().getBlock());
        }
        this.setChanged();
    }
}
