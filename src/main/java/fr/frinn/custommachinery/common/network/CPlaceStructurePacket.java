package fr.frinn.custommachinery.common.network;

import fr.frinn.custommachinery.CustomMachinery;
import fr.frinn.custommachinery.common.init.CMRegistration;
import fr.frinn.custommachinery.common.util.BlockStructure;
import fr.frinn.custommachinery.common.util.MachineList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CPlaceStructurePacket(Identifier machine, BlockStructure structure) implements CustomPacketPayload {

    public static final Type<CPlaceStructurePacket> TYPE = new Type<>(CustomMachinery.rl("place_structure"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CPlaceStructurePacket> CODEC = new StreamCodec<>() {
        @Override
        public CPlaceStructurePacket decode(RegistryFriendlyByteBuf buf) {
            return new CPlaceStructurePacket(buf.readIdentifier(), BlockStructure.CODEC.fromNetwork(buf));
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, CPlaceStructurePacket packet) {
            buf.writeIdentifier(packet.machine);
            BlockStructure.CODEC.toNetwork(packet.structure, buf);
        }
    };

    @Override
    public Type<CPlaceStructurePacket> type() {
        return TYPE;
    }

    public static void handle(CPlaceStructurePacket packet, IPayloadContext context) {
        if(context.player() instanceof ServerPlayer player && player.getAbilities().instabuild) {
            context.enqueueWork(() ->
                MachineList.findNearest(player, packet.machine, 20)
                        .flatMap(tile -> tile.getComponentManager().getComponent(CMRegistration.STRUCTURE_MACHINE_COMPONENT.get()))
                        .ifPresent(component -> component.placeStructure(packet.structure, false))
            );
        }
    }
}
