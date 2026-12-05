package fr.frinn.custommachinery.client;

import com.mojang.datafixers.util.Pair;
import fr.frinn.custommachinery.CustomMachinery;
import fr.frinn.custommachinery.api.guielement.IGuiElement;
import fr.frinn.custommachinery.api.machine.MachineStatus;
import fr.frinn.custommachinery.client.integration.jei.CustomMachineryJEIPlugin;
import fr.frinn.custommachinery.client.screen.CustomMachineScreen;
import fr.frinn.custommachinery.client.screen.creation.MachineCreationScreen;
import fr.frinn.custommachinery.client.screen.creation.MachineEditScreen;
import fr.frinn.custommachinery.client.screen.creation.upgrade.UpgradeCreationScreen;
import fr.frinn.custommachinery.common.init.CMRegistration;
import fr.frinn.custommachinery.common.init.CustomMachineTile;
import fr.frinn.custommachinery.common.machine.CustomMachine;
import fr.frinn.custommachinery.common.machine.MachineAppearance;
import fr.frinn.custommachinery.common.machine.builder.CustomMachineBuilder;
import fr.frinn.custommachinery.common.network.SyncableContainer;
import fr.frinn.custommachinery.common.upgrade.MachineUpgrade;
import fr.frinn.custommachinery.common.upgrade.UpgradeLocation;
import fr.frinn.custommachinery.impl.network.Data;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class ClientPacketHandler {

    public static void handleMachineStatusChangedPacket(BlockPos pos, MachineStatus status) {
        if(Minecraft.getInstance().level != null) {
            BlockEntity tile = Minecraft.getInstance().level.getBlockEntity(pos);
            if(tile instanceof CustomMachineTile machineTile && status != machineTile.getStatus()) {
                machineTile.setStatus(status);
                machineTile.refreshClientData();
                Minecraft.getInstance().level.sendBlockUpdated(pos, tile.getBlockState(), tile.getBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    public static void handleRefreshCustomMachineTilePacket(BlockPos pos, Identifier machine) {
        if(Minecraft.getInstance().level != null) {
            BlockEntity tile = Minecraft.getInstance().level.getBlockEntity(pos);
            if(tile instanceof CustomMachineTile machineTile) {
                machineTile.setId(machine);
                machineTile.refreshClientData();
                Minecraft.getInstance().level.sendBlockUpdated(pos, machineTile.getBlockState(), machineTile.getBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    public static void handleUpdateContainerPacket(int windowId, List<Data<?>> data) {
        LocalPlayer player = Minecraft.getInstance().player;
        if(player != null && player.containerMenu instanceof SyncableContainer container && player.containerMenu.containerId == windowId) {
            data.forEach(container::handleData);
        }
    }

    public static void handleUpdateMachinesPacket(Map<Identifier, CustomMachine> machines) {
        CustomMachinery.MACHINES.clear();
        CustomMachinery.MACHINES.putAll(machines);
        Minecraft mc = Minecraft.getInstance();
        if(mc.player == null || mc.level == null)
            return;
        ItemDisplayParameters params = new ItemDisplayParameters(mc.player.connection.enabledFeatures(), mc.player.canUseGameMasterBlocks() && mc.options.operatorItemsTab().get(), mc.level.registryAccess());
        CMRegistration.CUSTOM_MACHINE_TAB.get().buildContents(params);
        if(Minecraft.getInstance().screen instanceof MachineCreationScreen creationScreen)
            creationScreen.reloadList();
        if(ModList.get().isLoaded("jei"))
            CustomMachineryJEIPlugin.reloadMachines(machines);
    }

    public static void handleUpdateUpgradesPacket(Map<UpgradeLocation, MachineUpgrade> upgrades) {
        CustomMachinery.UPGRADES.refresh(upgrades);
        if(Minecraft.getInstance().screen instanceof UpgradeCreationScreen creationScreen)
            creationScreen.reloadList();
    }

    public static void handleUpdateTemplatesPacket(Map<Identifier, Pair<CustomMachine, Component>> templates) {
        CustomMachinery.TEMPLATES.clear();
        CustomMachinery.TEMPLATES.putAll(templates);
    }

    public static void handleUpdateMachineAppearancePacket(BlockPos pos, @Nullable MachineAppearance appearance) {
        if(Minecraft.getInstance().level != null) {
            BlockEntity tile = Minecraft.getInstance().level.getBlockEntity(pos);
            if(tile instanceof CustomMachineTile machineTile) {
                machineTile.setCustomAppearance(appearance);
                machineTile.refreshClientData();
                Minecraft.getInstance().level.sendBlockUpdated(pos, machineTile.getBlockState(), machineTile.getBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    public static void handleUpdateMachineGuiElementsPacket(BlockPos pos, @Nullable List<IGuiElement> elements) {
        Minecraft mc = Minecraft.getInstance();
        if(mc.level != null) {
            BlockEntity tile = mc.level.getBlockEntity(pos);
            if(tile instanceof CustomMachineTile machineTile) {
                machineTile.setCustomGuiElements(elements);
                if(mc.screen instanceof CustomMachineScreen screen) {
                    screen.resize(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
                    screen.getMenu().init();
                }
            }
        }
    }

    public static void handleOpenMachineCreationScreenPacket() {
        Minecraft.getInstance().setScreen(new MachineCreationScreen());
    }

    public static void handleOpenUpgradeCreationScreenPacket() {
        Minecraft.getInstance().setScreen(new UpgradeCreationScreen());
    }

    public static void handleOpenEditScreenPacket(Identifier machineId) {
        CustomMachine machine = CustomMachinery.MACHINES.get(machineId);
        if(machine == null && CustomMachinery.TEMPLATES.containsKey(machineId))
            machine = CustomMachinery.TEMPLATES.get(machineId).getFirst();
        if(machine != null)
            Minecraft.getInstance().setScreen(new MachineEditScreen(new MachineCreationScreen(), 288, 210, new CustomMachineBuilder(machine)));
    }
}
