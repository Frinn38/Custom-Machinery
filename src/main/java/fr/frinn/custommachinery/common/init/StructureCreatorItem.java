package fr.frinn.custommachinery.common.init;

import com.google.common.collect.HashBiMap;
import com.google.common.collect.Lists;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import fr.frinn.custommachinery.api.machine.MachineTile;
import fr.frinn.custommachinery.common.util.BlockIngredient;
import fr.frinn.custommachinery.common.util.BlockStructure;
import fr.frinn.custommachinery.common.util.PartialBlockState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public class StructureCreatorItem extends Item {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public StructureCreatorItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if(context.getPlayer() == null)
            return InteractionResult.FAIL;
        BlockPos pos = context.getClickedPos();
        BlockState state = context.getLevel().getBlockState(pos);
        ItemStack stack = context.getItemInHand();
        if(state.getBlock() instanceof CustomMachineBlock) {
            if(!context.getLevel().isClientSide())
                finishStructure(stack, pos, state.getValue(BlockStateProperties.HORIZONTAL_FACING), (ServerPlayer) context.getPlayer());
            return InteractionResult.SUCCESS;
        } else if(!getSelectedBlocks(stack).contains(pos)) {
            addSelectedBlock(stack, pos);
            return InteractionResult.SUCCESS;
        } else if(getSelectedBlocks(stack).contains(pos)){
            removeSelectedBlock(stack, pos);
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        int amount = getSelectedBlocks(stack).size();
        if(amount == 0)
            builder.accept(Component.translatable("custommachinery.structure_creator.no_blocks").withStyle(ChatFormatting.RED));
        else
            builder.accept(Component.translatable("custommachinery.structure_creator.amount", getSelectedBlocks(stack).size()).withStyle(ChatFormatting.BLUE));
        builder.accept(Component.translatable("custommachinery.structure_creator.select").withStyle(ChatFormatting.GREEN));
        builder.accept(Component.translatable("custommachinery.box_creator.select_machine").withStyle(ChatFormatting.GREEN));
        builder.accept(Component.translatable("custommachinery.structure_creator.reset").withStyle(ChatFormatting.GOLD));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if(player.isCrouching() && player.getItemInHand(hand).getItem() == this) {
            ItemStack stack = player.getItemInHand(hand);
            stack.remove(CMRegistration.STRUCTURE_CREATOR_DATA);
            return InteractionResult.SUCCESS.heldItemTransformedTo(stack);
        }
        return super.use(level, player, hand);
    }

    public static List<BlockPos> getSelectedBlocks(ItemStack stack) {
        return Optional.ofNullable(stack.get(CMRegistration.STRUCTURE_CREATOR_DATA)).map(ArrayList::new).orElse(new ArrayList<>());
    }

    public static void addSelectedBlock(ItemStack stack, BlockPos pos) {
        stack.update(CMRegistration.STRUCTURE_CREATOR_DATA, new ArrayList<>(), list -> {
            List<BlockPos> newList = new ArrayList<>(list);
            newList.add(pos);
            return newList;
        });
    }

    public static void removeSelectedBlock(ItemStack stack, BlockPos pos) {
        stack.update(CMRegistration.STRUCTURE_CREATOR_DATA, new ArrayList<>(), list -> {
            List<BlockPos> newList = new ArrayList<>(list);
            newList.remove(pos);
            return newList;
        });
    }

    private void finishStructure(ItemStack stack, BlockPos machinePos, Direction machineFacing, ServerPlayer player) {
        List<BlockPos> blocks = getSelectedBlocks(stack);
        if(blocks.size() <= 1) {
            player.sendSystemMessage(Component.translatable("custommachinery.structure_creator.no_blocks"));
            return;
        }
        Level level = player.level();

        PartialBlockState[][][] states = getStructureArray(blocks, machinePos, machineFacing, level);
        HashBiMap<Character, List<BlockIngredient>> keys = HashBiMap.create();
        AtomicInteger charIndex = new AtomicInteger(97);
        Arrays.stream(states)
                .flatMap(Arrays::stream)
                .flatMap(Arrays::stream)
                .filter(state -> state != PartialBlockState.MACHINE && state != PartialBlockState.ANY)
                .distinct()
                .forEach(state -> {
                    if(charIndex.get() == 109) charIndex.incrementAndGet(); //Avoid 'm' as it's reserved for the machine.
                    keys.put((char)charIndex.getAndIncrement(), Collections.singletonList(new BlockIngredient(false, state, null)));
                    if(charIndex.get() == 122) charIndex.set(65); //All lowercase are used, so switch to uppercase.
                });
        List<List<String>> pattern = new ArrayList<>();
        for (PartialBlockState[][] floorStates : states) {
            List<String> floor = new ArrayList<>();
            for (PartialBlockState[] rowStates : floorStates) {
                StringBuilder row = new StringBuilder();
                for (PartialBlockState state : rowStates) {
                    char key;
                    if (state == PartialBlockState.MACHINE)
                        key = 'm';
                    else if (state == PartialBlockState.ANY)
                        key = ' ';
                    else
                        key = keys.inverse().entrySet().stream()
                                .filter(entry -> entry.getKey().stream().anyMatch(ingredient -> ingredient.getAll().contains(state)))
                                .map(Entry::getValue)
                                .findFirst()
                                .orElse('?');
                    row.append(key);
                }
                floor.add(row.toString());
            }
            pattern.add(floor);
        }

        JsonElement patternJson = BlockStructure.PATTERN_CODEC.encodeStart(JsonOps.INSTANCE, pattern).result().orElseThrow(IllegalStateException::new);
        JsonElement keysJson = BlockStructure.KEYS_CODEC.encodeStart(JsonOps.INSTANCE, keys).result().orElseThrow(IllegalStateException::new);

        JsonObject both = new JsonObject();
        both.add("keys", keysJson);
        both.add("pattern", patternJson);
        String kubeString = ".requireStructure(" + patternJson + ", " + keysJson + ")";
        Component jsonText = Component.literal("[JSON]").withStyle(style -> style.applyFormats(ChatFormatting.YELLOW).withHoverEvent(new HoverEvent.ShowText(Component.literal(both.toString()))).withClickEvent(new ClickEvent.CopyToClipboard(both.toString())));
        Component prettyJsonText = Component.literal("[PRETTY JSON]").withStyle(style -> style.applyFormats(ChatFormatting.GOLD).withHoverEvent(new HoverEvent.ShowText(Component.literal(GSON.toJson(both)))).withClickEvent(new ClickEvent.CopyToClipboard(GSON.toJson(both))));
        Component kubeJSText = Component.literal("[KUBEJS]").withStyle(style -> style.applyFormats(ChatFormatting.DARK_PURPLE).withHoverEvent(new HoverEvent.ShowText(Component.literal(kubeString))).withClickEvent(new ClickEvent.CopyToClipboard(kubeString)));
        Component message = Component.translatable("custommachinery.structure_creator.message", jsonText, prettyJsonText, kubeJSText);
        player.sendSystemMessage(message);
    }

    private PartialBlockState[][][] getStructureArray(List<BlockPos> blocks, BlockPos machinePos, Direction machineFacing, Level level) {
        blocks.add(machinePos);
        int minX = blocks.stream().mapToInt(BlockPos::getX).min().orElse(0);
        int maxX = blocks.stream().mapToInt(BlockPos::getX).max().orElse(0);
        int minY = blocks.stream().mapToInt(BlockPos::getY).min().orElse(0);
        int maxY = blocks.stream().mapToInt(BlockPos::getY).max().orElse(0);
        int minZ = blocks.stream().mapToInt(BlockPos::getZ).min().orElse(0);
        int maxZ = blocks.stream().mapToInt(BlockPos::getZ).max().orElse(0);
        PartialBlockState[][][] states;
        if(machineFacing.getAxis() == Direction.Axis.X)
            states = new PartialBlockState[maxY - minY + 1][maxX - minX + 1][maxZ - minZ + 1];
        else
            states = new PartialBlockState[maxY - minY + 1][maxZ - minZ + 1][maxX - minX + 1];
        AABB box = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
        Map<BlockState, PartialBlockState> cache = new HashMap<>();
        BlockPos.betweenClosedStream(box).forEach(p -> {
            BlockState state = level.getBlockState(p);
            PartialBlockState partial;
            if(!blocks.contains(p))
                partial = PartialBlockState.ANY;
            else if(p.equals(machinePos))
                partial = PartialBlockState.MACHINE;
            else if(level.getBlockEntity(p) instanceof MachineTile tile)
                partial = PartialBlockState.machine(state.getValue(BlockStateProperties.HORIZONTAL_FACING), tile.getId());
            else if(cache.containsKey(state))
                partial = cache.get(state);
            else {
                partial = new PartialBlockState(state, Lists.newArrayList(state.getProperties()), Optional.ofNullable(level.getBlockEntity(p)).map(be -> be.saveWithFullMetadata(level.registryAccess())).orElse(null));
                cache.put(state, partial);
            }

            //Rotate the structure to default machine facing SOUTH
            switch (machineFacing) {
                case EAST -> {
                    if(partial != PartialBlockState.MACHINE)
                        partial = partial.rotate(Rotation.CLOCKWISE_90);
                    states[p.getY() - minY][p.getX() - minX][maxZ - p.getZ()] = partial;
                }
                case WEST -> {
                    if(partial != PartialBlockState.MACHINE)
                        partial = partial.rotate(Rotation.COUNTERCLOCKWISE_90);
                    states[p.getY() - minY][maxX - p.getX()][p.getZ() - minZ] = partial;
                }
                case NORTH -> {
                    if(partial != PartialBlockState.MACHINE)
                        partial = partial.rotate(Rotation.CLOCKWISE_180);
                    states[p.getY() - minY][maxZ - p.getZ()][maxX - p.getX()] = partial;
                }
                case SOUTH -> states[p.getY() - minY][p.getZ() - minZ][p.getX() - minX] = partial;
            }
        });
        return states;
    }
}
