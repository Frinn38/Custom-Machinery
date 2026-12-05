package fr.frinn.custommachinery;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.mojang.datafixers.util.Pair;
import fr.frinn.custommachinery.common.command.CMCommand;
import fr.frinn.custommachinery.common.component.handler.FluidComponentHandler;
import fr.frinn.custommachinery.common.component.handler.ItemComponentHandler;
import fr.frinn.custommachinery.common.config.CMConfig;
import fr.frinn.custommachinery.common.init.BoxCreatorItem;
import fr.frinn.custommachinery.common.init.CMRegistration;
import fr.frinn.custommachinery.common.init.CustomMachineBlock;
import fr.frinn.custommachinery.common.init.StructureCreatorItem;
import fr.frinn.custommachinery.common.integration.theoneprobe.TOPInfoProvider;
import fr.frinn.custommachinery.common.machine.CustomMachine;
import fr.frinn.custommachinery.common.machine.CustomMachineJsonReloadListener;
import fr.frinn.custommachinery.common.machine.MachineLocation;
import fr.frinn.custommachinery.common.network.SLootTablesPacket;
import fr.frinn.custommachinery.common.network.SUpdateMachinesPacket;
import fr.frinn.custommachinery.common.network.SUpdateTemplatesPacket;
import fr.frinn.custommachinery.common.network.SUpdateUpgradesPacket;
import fr.frinn.custommachinery.common.upgrade.MachineUpgrade;
import fr.frinn.custommachinery.common.upgrade.UpgradeLocation;
import fr.frinn.custommachinery.common.upgrade.Upgrades;
import fr.frinn.custommachinery.common.upgrade.UpgradesCustomReloadListener;
import fr.frinn.custommachinery.common.util.CMLogger;
import fr.frinn.custommachinery.common.util.LootTableHelper;
import fr.frinn.custommachinery.impl.util.TextureInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Mod(CustomMachinery.MODID)
public class CustomMachinery {

    public static final String MODID = "custommachinery";

    public static final Logger LOGGER = LogManager.getLogger(CMLogger.NAME);

    public static final Map<Identifier, CustomMachine> MACHINES = new HashMap<>();
    public static final Map<Identifier, Pair<CustomMachine, Component>> TEMPLATES = new HashMap<>();
    public static final BiMap<Identifier, CustomMachineBlock> CUSTOM_BLOCK_MACHINES = HashBiMap.create();
    public static final Upgrades UPGRADES = new Upgrades();

    public CustomMachinery(final ModContainer CONTAINER, final IEventBus MOD_BUS) {
        CONTAINER.registerConfig(Type.COMMON, CMConfig.CONFIG_SPEC);

        CMRegistration.APPEARANCE_PROPERTIES.register(MOD_BUS);
        CMRegistration.BLOCKS.register(MOD_BUS);
        CMRegistration.CREATIVE_TABS.register(MOD_BUS);
        CMRegistration.DATA_COMPONENTS.register(MOD_BUS);
        CMRegistration.DATAS.register(MOD_BUS);
        CMRegistration.ITEMS.register(MOD_BUS);
        CMRegistration.GUI_ELEMENTS.register(MOD_BUS);
        CMRegistration.LOOT_ITEM_FUNCTIONS.register(MOD_BUS);
        CMRegistration.MACHINE_COMPONENTS.register(MOD_BUS);
        CMRegistration.MENUS.register(MOD_BUS);
        CMRegistration.PROCESSORS.register(MOD_BUS);
        CMRegistration.RECIPE_SERIALIZERS.register(MOD_BUS);
        CMRegistration.RECIPE_TYPES.register(MOD_BUS);
        CMRegistration.REQUIREMENTS.register(MOD_BUS);
        CMRegistration.TICKET_TYPES.register(MOD_BUS);
        CMRegistration.TILE_ENTITIES.register(MOD_BUS);

        MOD_BUS.addListener(this::commonSetup);
        MOD_BUS.addListener(this::sendIMCMessages);
        MOD_BUS.addListener(this::registerCapabilities);
        MOD_BUS.addListener(this::reloadConfig);

        final IEventBus GAME_BUS = NeoForge.EVENT_BUS;

        GAME_BUS.addListener(this::serverStarting);
        GAME_BUS.addListener(this::syncDatapacks);
        GAME_BUS.addListener(this::registerReloadListener);
        GAME_BUS.addListener(this::registerCommands);
        GAME_BUS.addListener(this::playerLeftClick);
        GAME_BUS.addListener(this::onReloadStart);
        GAME_BUS.addListener(this::onDatapackSync);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        CMLogger.init();
    }

    private void sendIMCMessages(final InterModEnqueueEvent event) {
        if(ModList.get().isLoaded("theoneprobe"))
            InterModComms.sendTo("theoneprobe", "getTheOneProbe", TOPInfoProvider::new);
    }

    private void registerCapabilities(final RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                CMRegistration.CUSTOM_MACHINE_TILE.get(),
                (be, side) -> be.getComponentManager().getComponentHandler(CMRegistration.ITEM_MACHINE_COMPONENT.get())
                        .map(handler -> ((ItemComponentHandler)handler).getItemHandlerForSide(side))
                        .orElse(null)
        );
        event.registerBlockEntity(
                Capabilities.Fluid.BLOCK,
                CMRegistration.CUSTOM_MACHINE_TILE.get(),
                (be, side) -> be.getComponentManager().getComponentHandler(CMRegistration.FLUID_MACHINE_COMPONENT.get())
                        .map(handler -> ((FluidComponentHandler)handler).getFluidHandler(side))
                        .orElse(null)
        );
        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                CMRegistration.CUSTOM_MACHINE_TILE.get(),
                (be, side) -> be.getComponentManager().getComponent(CMRegistration.ENERGY_MACHINE_COMPONENT.get())
                        .map(energy -> energy.getEnergyHandler(side))
                        .orElse(null)
        );
    }

    private void reloadConfig(final ModConfigEvent.Reloading event) {
        if(event.getConfig().getSpec() == CMConfig.CONFIG_SPEC)
            CMLogger.setDebugLevel(CMConfig.CONFIG.debugLevel.get().getLevel());
    }

    private void serverStarting(final ServerStartingEvent event) {
        LootTableHelper.generate(event.getServer());
        //Check machine file timestamps here because the server is not available on first load in CustomMachineJsonReloadListener
        //On /reload the timestamps will be checked by the CustomMachineJsonReloadListener because server will be available then
        MACHINES.forEach((id, machine) -> {
            if(!machine.getLocation().canEdit())
                return;
            File file = machine.getLocation().getFile(event.getServer());
            if(file != null && file.exists()) {
                try {
                    BasicFileAttributes attributes = Files.getFileAttributeView(file.toPath(), BasicFileAttributeView.class).readAttributes();
                    machine.setLocation(MachineLocation.fromLoader(machine.getLocation().loader(), machine.getId(), machine.getLocation().packName(), attributes.creationTime(), attributes.lastModifiedTime()));
                } catch (IOException ignored) {

                }
            }
        });
        //Same for upgrades
        Map<UpgradeLocation, MachineUpgrade> timestamped = new LinkedHashMap<>();
        UPGRADES.getAllUpgrades().forEach((location, upgrade) -> {
            if(!location.canEdit())
                timestamped.put(location, upgrade);
            else {
                File file = location.getFile(event.getServer());
                if(file != null && file.exists()) {
                    try {
                        BasicFileAttributes attributes = Files.getFileAttributeView(file.toPath(), BasicFileAttributeView.class).readAttributes();
                        timestamped.put(UpgradeLocation.fromLoader(location.loader(), location.id(), location.packName(), attributes.creationTime(), attributes.lastModifiedTime()), upgrade);
                    } catch (IOException ignored) {
                        timestamped.put(location, upgrade);
                    }
                } else
                    timestamped.put(location, upgrade);
            }
        });
        UPGRADES.refresh(timestamped);
    }

    private void syncDatapacks(final OnDatapackSyncEvent event) {
        if(event.getPlayer() != null)
            CustomMachinery.syncData(event.getPlayer());
        else {
            LootTableHelper.generate(event.getPlayerList().getServer());
            event.getPlayerList().getPlayers().forEach(CustomMachinery::syncData);
        }
    }

    private void registerReloadListener(final AddServerReloadListenersEvent event) {
        event.addListener(rl("machine_loader"), new CustomMachineJsonReloadListener());
        event.addListener(rl("upgrade_loader"), new UpgradesCustomReloadListener());
    }

    public static void syncData(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SUpdateMachinesPacket(CustomMachinery.MACHINES));
        PacketDistributor.sendToPlayer(player, new SUpdateTemplatesPacket(CustomMachinery.TEMPLATES));
        PacketDistributor.sendToPlayer(player, new SUpdateUpgradesPacket(CustomMachinery.UPGRADES.getAllUpgrades()));
        PacketDistributor.sendToPlayer(player, new SLootTablesPacket(LootTableHelper.getLoots()));
    }

    private void registerCommands(final RegisterCommandsEvent event) {
        event.getDispatcher().register(CMCommand.register("custommachinery"));
        event.getDispatcher().register(CMCommand.register("cm"));
    }

    private void playerLeftClick(final PlayerInteractEvent.LeftClickBlock event) {
        ItemStack stackInHand = event.getEntity().getItemInHand(event.getHand());
        if(stackInHand.getItem() == CMRegistration.BOX_CREATOR_ITEM.get()) {
            BoxCreatorItem.setSelectedBlock(true, stackInHand, event.getPos());
            event.setCanceled(true);
        } else if(stackInHand.getItem() == CMRegistration.STRUCTURE_CREATOR_ITEM.get()) {
            if(!StructureCreatorItem.getSelectedBlocks(stackInHand).contains(event.getPos()))
                StructureCreatorItem.addSelectedBlock(stackInHand, event.getPos());
            else
                StructureCreatorItem.removeSelectedBlock(stackInHand, event.getPos());
            event.setCanceled(true);
        }
    }

    private void onReloadStart(final CommandEvent event) {
        if(event.getParseResults().getReader().getString().equals("reload") && event.getParseResults().getContext().getSource().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
            CMLogger.reset();
    }

    private void onDatapackSync(final OnDatapackSyncEvent event)  {
        event.sendRecipes(CMRegistration.CUSTOM_MACHINE_RECIPE.get());
        event.sendRecipes(CMRegistration.CUSTOM_CRAFT_RECIPE.get());
    }

    public static Identifier rl(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    public static TextureInfo texture(String path) {
        return new TextureInfo(rl(path));
    }
}
