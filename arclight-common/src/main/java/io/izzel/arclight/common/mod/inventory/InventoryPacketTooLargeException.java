package io.izzel.arclight.common.mod.inventory;

import io.netty.handler.codec.EncoderException;
import io.papermc.paper.util.sanitizer.OversizedItemComponentSanitizer;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetCursorItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;

public final class InventoryPacketTooLargeException extends EncoderException {

    private final Packet<?> packet;

    private InventoryPacketTooLargeException(Packet<?> packet, int size) {
        super(packet.getClass().getSimpleName() + " is too large: " + size + " bytes");
        this.packet = packet;
    }

    public static void check(Packet<?> packet, int size) {
        if (size > (1 << 21) - 1 && (packet instanceof ClientboundContainerSetSlotPacket
            || packet instanceof ClientboundSetCursorItemPacket || packet instanceof ClientboundSetPlayerInventoryPacket)) {
            throw new InventoryPacketTooLargeException(packet, size);
        }
    }

    public Packet<?> getPacket() {
        return this.packet;
    }

    public boolean resend(Connection connection) {
        return switch (this.packet) {
            case ClientboundContainerSetSlotPacket slot -> OversizedItemComponentSanitizer.resendWithoutContents(
                connection, slot.getItem(), item -> new ClientboundContainerSetSlotPacket(slot.getContainerId(), slot.getStateId(), slot.getSlot(), item));
            case ClientboundSetCursorItemPacket cursor -> OversizedItemComponentSanitizer.resendWithoutContents(
                connection, cursor.contents(), ClientboundSetCursorItemPacket::new);
            case ClientboundSetPlayerInventoryPacket inventory -> OversizedItemComponentSanitizer.resendWithoutContents(
                connection, inventory.contents(), item -> new ClientboundSetPlayerInventoryPacket(inventory.slot(), item));
            default -> false;
        };
    }
}
