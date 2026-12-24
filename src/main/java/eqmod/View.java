package eqmod;

import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.List;

/** Pusta nazwa = zamknij podgląd. */
public record View(String name, List<ItemStack> items) implements CustomPayload {
    public static final CustomPayload.Id<View> ID = new CustomPayload.Id<>(Identifier.of("eqmod", "view"));
    public static final PacketCodec<RegistryByteBuf, View> CODEC = PacketCodec.tuple(
        PacketCodecs.STRING, View::name,
        ItemStack.OPTIONAL_LIST_PACKET_CODEC, View::items,
        View::new);

    @Override
    public CustomPayload.Id<View> getId() { return ID; }
}
