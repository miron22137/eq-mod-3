package eqmod;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record Toggle() implements CustomPayload {
    public static final Toggle INSTANCE = new Toggle();
    public static final CustomPayload.Id<Toggle> ID = new CustomPayload.Id<>(Identifier.of("eqmod", "toggle"));
    public static final PacketCodec<RegistryByteBuf, Toggle> CODEC = PacketCodec.unit(INSTANCE);

    @Override
    public CustomPayload.Id<Toggle> getId() { return ID; }
}
