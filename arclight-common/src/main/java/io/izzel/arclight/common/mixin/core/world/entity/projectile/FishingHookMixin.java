package io.izzel.arclight.common.mixin.core.world.entity.projectile;

import io.izzel.arclight.common.bridge.core.server.level.ServerPlayerBridge;
import io.izzel.arclight.common.bridge.core.world.entity.projectile.FishingHookBridge;
import io.izzel.arclight.mixin.Decorate;
import io.izzel.arclight.mixin.DecorationOps;
import io.izzel.arclight.mixin.Local;
import io.papermc.paper.event.entity.FishHookStateChangeEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.bukkit.Bukkit;
import org.bukkit.entity.FishHook;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin extends ProjectileMixin implements FishingHookBridge {

    // @formatter:off
    @Shadow public Entity hookedIn;
    @Shadow private int nibble;
    @Shadow @Final private int luck;
    @Shadow public abstract Player getPlayerOwner();
    @Shadow private int timeUntilHooked;
    @Shadow private int timeUntilLured;
    @Shadow @Final private int lureSpeed;
    @Shadow public abstract void pullEntity(Entity p_150156_);
    // @formatter:on

    private net.minecraft.world.InteractionHand arclight$retrieveHand;

    @Override
    public net.minecraft.world.InteractionHand bridge$getRetrieveHand() {
        return this.arclight$retrieveHand;
    }

    @Override
    public net.minecraft.world.InteractionHand bridge$swapRetrieveHand(net.minecraft.world.InteractionHand hand) {
        var previous = this.arclight$retrieveHand;
        this.arclight$retrieveHand = hand;
        return previous;
    }

    private org.bukkit.inventory.EquipmentSlot arclight$retrieveEquipmentSlot() {
        return this.arclight$retrieveHand == null ? null : org.bukkit.craftbukkit.CraftEquipmentSlot.getHand(this.arclight$retrieveHand);
    }

    public int minWaitTime = 100;

    public int maxWaitTime = 600;

    public int minLureTime = 20;

    public int maxLureTime = 80;

    @org.spongepowered.asm.mixin.Unique private float arclight$maxFishHookDistance = 32.0F;

    @Override
    public float bridge$getMaxFishHookDistance() {
        return this.arclight$maxFishHookDistance;
    }

    @Override
    public void bridge$setMaxFishHookDistance(float distance) {
        this.arclight$maxFishHookDistance = distance;
    }

    @org.spongepowered.asm.mixin.injection.ModifyConstant(method = "shouldStopFishing", require = 1, allow = 1,
        constant = @org.spongepowered.asm.mixin.injection.Constant(doubleValue = 1024.0D))
    private double arclight$fishingDistance(double original) {
        return this.arclight$maxFishHookDistance * this.arclight$maxFishHookDistance;
    }

    public float minLureAngle = 0.0F;

    public float maxLureAngle = 360.0F;

    public boolean applyLure = true;

    public boolean rainInfluenced = true;

    public boolean skyInfluenced = true;

    @Inject(method = "catchingFish", at = @At(value = "FIELD", shift = At.Shift.AFTER, ordinal = 0, target = "Lnet/minecraft/world/entity/projectile/FishingHook;timeUntilHooked:I"))
    private void arclight$attemptFail(BlockPos blockPos, CallbackInfo ci) {
        PlayerFishEvent event = new PlayerFishEvent(((ServerPlayerBridge) this.getPlayerOwner()).bridge$getBukkitEntity(), null, (FishHook) this.getBukkitEntity(), PlayerFishEvent.State.FAILED_ATTEMPT);
        Bukkit.getPluginManager().callEvent(event);
    }

    @Inject(method = "catchingFish", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/FishingHook;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
    private void arclight$fishBite(BlockPos blockPos, CallbackInfo ci) {
        PlayerFishEvent event = new PlayerFishEvent(((ServerPlayerBridge) this.getPlayerOwner()).bridge$getBukkitEntity(), null, (FishHook) this.getBukkitEntity(), PlayerFishEvent.State.BITE);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Redirect(method = "catchingFish", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isRainingAt(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean arclight$rainInfluenced(Level level, BlockPos pos) {
        return this.rainInfluenced && level.isRainingAt(pos);
    }

    @Redirect(method = "catchingFish", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;canSeeSky(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean arclight$skyInfluenced(Level instance, BlockPos blockPos) {
        return !this.skyInfluenced || instance.canSeeSky(blockPos);
    }

    @Redirect(method = "catchingFish", at = @At(value = "INVOKE", ordinal = 2, target = "Lnet/minecraft/util/Mth;nextFloat(Lnet/minecraft/util/RandomSource;FF)F"))
    private float arclight$lureAngleParam(RandomSource random, float p_216269_, float p_216270_) {
        return Mth.nextFloat(random, this.minLureAngle, this.maxLureAngle);
    }

    @Redirect(method = "catchingFish", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/util/Mth;nextInt(Lnet/minecraft/util/RandomSource;II)I"))
    private int arclight$lureTimeParam(RandomSource random, int p_216273_, int p_216274_) {
        return Mth.nextInt(random, this.minLureTime, this.maxLureTime);
    }

    @Redirect(method = "catchingFish", at = @At(value = "INVOKE", ordinal = 2, target = "Lnet/minecraft/util/Mth;nextInt(Lnet/minecraft/util/RandomSource;II)I"))
    private int arclight$waitTimeParam(RandomSource random, int p_216273_, int p_216274_) {
        return Mth.nextInt(random, this.minWaitTime, this.maxWaitTime);
    }

    @Redirect(method = "catchingFish", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/projectile/FishingHook;lureSpeed:I"))
    private int arclight$waitTimeParam2(FishingHook instance) {
        return this.arclight$lureReduction();
    }

    private int arclight$lureReduction() {
        return this.applyLure ? (this.lureSpeed >= this.maxWaitTime ? this.timeUntilLured - 1 : this.lureSpeed) : 0;
    }

    @Override
    public void bridge$resetTimeUntilLured() {
        this.timeUntilLured = Mth.nextInt(this.random, this.minWaitTime, this.maxWaitTime);
        this.timeUntilLured -= this.arclight$lureReduction();
    }

    // Paper notifies after the branch's velocity/target update, but before committing its new state.
    // This event is informational, not cancellable; leave all native state writes and returns intact.
    @Decorate(method = "tick()V", inject = true, at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, ordinal = 0,
        target = "Lnet/minecraft/world/entity/projectile/FishingHook;currentState:Lnet/minecraft/world/entity/projectile/FishingHook$FishHookState;"), require = 1)
    private void arclight$hookedEntityState() {
        new FishHookStateChangeEvent((FishHook) this.getBukkitEntity(), FishHook.HookState.HOOKED_ENTITY).callEvent();
    }

    @Decorate(method = "tick()V", inject = true, at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, ordinal = 1,
        target = "Lnet/minecraft/world/entity/projectile/FishingHook;currentState:Lnet/minecraft/world/entity/projectile/FishingHook$FishHookState;"), require = 1)
    private void arclight$bobbingState() {
        new FishHookStateChangeEvent((FishHook) this.getBukkitEntity(), FishHook.HookState.BOBBING).callEvent();
    }

    @Decorate(method = "tick()V", inject = true, at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, ordinal = 2,
        target = "Lnet/minecraft/world/entity/projectile/FishingHook;currentState:Lnet/minecraft/world/entity/projectile/FishingHook$FishHookState;"), require = 1)
    private void arclight$unhookedState() {
        new FishHookStateChangeEvent((FishHook) this.getBukkitEntity(), FishHook.HookState.UNHOOKED).callEvent();
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/FishingHook;discard()V"))
    private void arclight$tickDespawn(CallbackInfo ci) {
        this.bridge$pushEntityRemoveCause(EntityRemoveEvent.Cause.DESPAWN);
    }

    @Inject(method = "shouldStopFishing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/FishingHook;discard()V"))
    private void arclight$fishDespawn(Player player, CallbackInfoReturnable<Boolean> cir) {
        this.bridge$pushEntityRemoveCause(EntityRemoveEvent.Cause.DESPAWN);
    }

    // Dispatch before the branch reads hookedIn, so its consumers see the event's target changes.
    @Decorate(method = "retrieve", inject = true, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, ordinal = 0, target = "Lnet/minecraft/world/entity/projectile/FishingHook;hookedIn:Lnet/minecraft/world/entity/Entity;"), require = 1)
    private void arclight$catchEntity(ItemStack itemStack, @Local(allocate = "hadCaughtEntity") boolean hadCaughtEntity) throws Throwable {
        hadCaughtEntity = this.hookedIn != null;
        DecorationOps.blackhole().invoke(hadCaughtEntity);
        if (hadCaughtEntity) {
            PlayerFishEvent fishEvent = new PlayerFishEvent(((ServerPlayerBridge) this.getPlayerOwner()).bridge$getBukkitEntity(), this.hookedIn.bridge$getBukkitEntity(), (FishHook) this.getBukkitEntity(), this.arclight$retrieveEquipmentSlot(), PlayerFishEvent.State.CAUGHT_ENTITY);
            Bukkit.getPluginManager().callEvent(fishEvent);
            if (fishEvent.isCancelled()) {
                DecorationOps.cancel().invoke(0);
                return;
            }
        }
    }

    // Clearing an entity catch must not turn it into a fish catch; keep the native tail intact.
    @Decorate(method = "retrieve", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/world/entity/projectile/FishingHook;nibble:I"), require = 1)
    private int arclight$skipClearedEntityCatch(FishingHook instance, @Local(allocate = "hadCaughtEntity") boolean hadCaughtEntity) throws Throwable {
        int nibble = (int) DecorationOps.callsite().invoke(instance);
        return hadCaughtEntity ? 0 : nibble;
    }

    @Decorate(method = "retrieve", inject = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;setDeltaMovement(DDD)V"))
    private void arclight$catchFish(ItemStack stack, @Local(ordinal = -1) ItemEntity itementity, @Local(allocate = "expToDrop") int expToDrop) throws Throwable {
        PlayerFishEvent playerFishEvent = new PlayerFishEvent(((ServerPlayerBridge) this.getPlayerOwner()).bridge$getBukkitEntity(), itementity.bridge$getBukkitEntity(), (FishHook) this.getBukkitEntity(), this.arclight$retrieveEquipmentSlot(), PlayerFishEvent.State.CAUGHT_FISH);
        playerFishEvent.setExpToDrop(this.random.nextInt(6) + 1);
        Bukkit.getPluginManager().callEvent(playerFishEvent);

        if (playerFishEvent.isCancelled()) {
            DecorationOps.cancel().invoke(0);
            return;
        }
        expToDrop = playerFishEvent.getExpToDrop();
        DecorationOps.blackhole().invoke(expToDrop);
    }

    @Decorate(method = "retrieve", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"),
        slice = @Slice(from = @At(value = "NEW", target = "(Lnet/minecraft/world/level/Level;DDDI)Lnet/minecraft/world/entity/ExperienceOrb;")))
    private boolean arclight$spawnExpOrb(Level instance, Entity entity, ItemStack stack, @Local(allocate = "expToDrop") int expToDrop) throws Throwable {
        if (entity instanceof ExperienceOrb orb) {
            if (expToDrop <= 0) {
                return false;
            }
            entity = new ExperienceOrb(this.level(), orb.getX(), orb.getY(), orb.getZ(), expToDrop);
        }
        return (boolean) DecorationOps.callsite().invoke(instance, entity);
    }

    @Inject(method = "retrieve", cancellable = true, at = @At(value = "INVOKE:LAST", target = "Lnet/minecraft/world/entity/projectile/FishingHook;onGround()Z"))
    private void arclight$onGround(ItemStack itemStack, CallbackInfoReturnable<Integer> cir) {
        if (this.onGround()) {
            PlayerFishEvent playerFishEvent = new PlayerFishEvent(((ServerPlayerBridge) this.getPlayerOwner()).bridge$getBukkitEntity(), null, (FishHook) this.getBukkitEntity(), this.arclight$retrieveEquipmentSlot(), PlayerFishEvent.State.IN_GROUND);
            Bukkit.getPluginManager().callEvent(playerFishEvent);

            if (playerFishEvent.isCancelled()) {
                cir.setReturnValue(0);
            }
        }
    }

    @Inject(method = "retrieve", cancellable = true, locals = LocalCapture.CAPTURE_FAILHARD, at = @At(value = "INVOKE:LAST", target = "Lnet/minecraft/world/entity/projectile/FishingHook;discard()V"))
    private void arclight$reelIn(ItemStack itemStack, CallbackInfoReturnable<Integer> cir, Player player, int i) {
        if (i == 0) {
            PlayerFishEvent playerFishEvent = new PlayerFishEvent(((ServerPlayerBridge) player).bridge$getBukkitEntity(), null, (FishHook) this.getBukkitEntity(), this.arclight$retrieveEquipmentSlot(), PlayerFishEvent.State.REEL_IN);
            Bukkit.getPluginManager().callEvent(playerFishEvent);
            if (playerFishEvent.isCancelled()) {
                cir.setReturnValue(0);
                return;
            }
        }
        this.bridge$pushEntityRemoveCause(EntityRemoveEvent.Cause.DESPAWN);
    }

    public void resetTimeUntilLured() {
        this.bridge$resetTimeUntilLured();
    }

}
