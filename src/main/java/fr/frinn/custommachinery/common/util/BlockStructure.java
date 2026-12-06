package fr.frinn.custommachinery.common.util;

import com.google.common.base.Joiner;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import fr.frinn.custommachinery.api.codec.NamedCodec;
import fr.frinn.custommachinery.impl.codec.DefaultCodecs;
import fr.frinn.custommachinery.impl.codec.NamedMapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BlockStructure {

    public static final NamedCodec<List<List<String>>> PATTERN_CODEC = NamedCodec.STRING.forcedListOf().forcedListOf("Structure pattern");
    public static final NamedCodec<Map<Character, List<BlockIngredient>>> KEYS_CODEC = NamedCodec.unboundedMap(DefaultCodecs.CHARACTER, BlockIngredient.CODEC.listOf(), "Structure keys");
    public static final NamedMapCodec<BlockStructure> CODEC = NamedCodec.record(builderInstance ->
            builderInstance.group(
                    PATTERN_CODEC.fieldOf("pattern").forGetter(structure -> structure.pattern),
                    KEYS_CODEC.fieldOf("keys").forGetter(structure -> structure.keys)
            ).apply(builderInstance, BlockStructure::makeStructure), "Structure"
    );

    private final Map<BlockPos, List<BlockIngredient>> blocks_north;
    private final Map<BlockPos, List<BlockIngredient>> blocks_east;
    private final Map<BlockPos, List<BlockIngredient>> blocks_south;
    private final Map<BlockPos, List<BlockIngredient>> blocks_west;
    private final BoundingBox box;
    private final List<List<String>> pattern;
    private final Map<Character, List<BlockIngredient>> keys;

    private BlockStructure(Map<BlockPos, List<BlockIngredient>> blocks, List<List<String>> pattern, Map<Character, List<BlockIngredient>> keys) {
        this.blocks_south = blocks;
        this.blocks_west = rotate(blocks, Rotation.CLOCKWISE_90);
        this.blocks_north = rotate(blocks, Rotation.CLOCKWISE_180);
        this.blocks_east = rotate(blocks, Rotation.COUNTERCLOCKWISE_90);
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for(BlockPos pos : blocks.keySet()) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        this.box = BoundingBox.encapsulatingPositions(this.blocks_north.keySet()).orElse(new BoundingBox(BlockPos.ZERO));
        this.pattern = pattern;
        this.keys = keys;
    }

    public static BlockStructure makeStructure(List<List<String>> pattern, Map<Character, List<BlockIngredient>> keys) {
        BlockStructure.Builder builder = BlockStructure.Builder.start();
        for(List<String> levels : pattern)
            builder.aisle(levels);
        for(Map.Entry<Character, List<BlockIngredient>> key : keys.entrySet())
            builder.where(key.getKey(), key.getValue());
        return builder.build();
    }

    public Map<BlockPos, List<BlockIngredient>> getBlocks(Direction direction) {
        return switch (direction) {
            case SOUTH -> blocks_south;
            case EAST -> this.blocks_east;
            case WEST -> this.blocks_west;
            default -> this.blocks_north;
        };
    }

    public boolean match(LevelReader world, BlockPos machinePos, Direction machineFacing) {
        Map<BlockPos, List<BlockIngredient>> blocks = getBlocks(machineFacing);
        BlockPos.MutableBlockPos worldPos = new BlockPos.MutableBlockPos();
        for(BlockPos pos : blocks.keySet()) {
            List<BlockIngredient> ingredients = blocks.get(pos);
            worldPos.set(pos.getX() + machinePos.getX(), pos.getY() + machinePos.getY(), pos.getZ() + machinePos.getZ());
            BlockInWorld info = new BlockInWorld(world, worldPos, false);
            if(ingredients.stream().noneMatch(blockIngredient -> blockIngredient.test(info)))
                return false;
        }
        return true;
    }

    public BoundingBox box() {
        return this.box;
    }

    public List<List<String>> pattern() {
        return this.pattern;
    }

    public Map<Character, List<BlockIngredient>> keys() {
        return this.keys;
    }

    private Map<BlockPos, List<BlockIngredient>> rotate(Map<BlockPos, List<BlockIngredient>> blocks, Rotation rotation) {
        Map<BlockPos, List<BlockIngredient>> rotated = new HashMap<>();
        blocks.forEach((pos, ingredients) -> {
            List<BlockIngredient> rotatedIngredients = ingredients.stream().map(blockIngredient -> blockIngredient.rotate(rotation)).toList();
            rotated.put(pos.rotate(rotation), rotatedIngredients);
        });
        return rotated;
    }

    public static class Builder {

        private static final Joiner COMMA_JOIN = Joiner.on(",");
        private static final Map<Character, List<BlockIngredient>> DEFAULT_KEYS = Map.of(' ', List.of(BlockIngredient.ANY), 'm', List.of(BlockIngredient.MACHINE));

        private final List<List<String>> pattern = Lists.newArrayList();
        private final Map<Character, List<BlockIngredient>> keys = Maps.newHashMap();

        private int aisleHeight;
        private int rowWidth;

        private Builder() {
            this.keys.putAll(DEFAULT_KEYS);
        }

        /**
         * Adds a single aisle to this pattern, going in the y-axis. (so multiple calls to this will increase the y-size by 1)
         */
        public void aisle(List<String> aisle) {
            if (!aisle.isEmpty() && !StringUtils.isEmpty(aisle.getFirst())) {
                if (this.pattern.isEmpty()) {
                    this.aisleHeight = aisle.size();
                    this.rowWidth = aisle.getFirst().length();
                }

                if (aisle.size() != this.aisleHeight) {
                    throw new IllegalArgumentException("Expected aisle with height of " + this.aisleHeight + ", but was given one with a height of " + aisle.size() + ")");
                } else {
                    for(String s : aisle) {
                        if (s.length() != this.rowWidth) {
                            throw new IllegalArgumentException("Not all rows in the given aisle are the correct width (expected " + this.rowWidth + ", found one with " + s.length() + ")");
                        }

                        for(char c0 : s.toCharArray()) {
                            if (!this.keys.containsKey(c0)) {
                                this.keys.put(c0, Collections.emptyList());
                            }
                        }
                    }

                    this.pattern.add(aisle);
                }
            } else {
                throw new IllegalArgumentException("Empty pattern for aisle");
            }
        }

        public static Builder start() {
            return new Builder();
        }

        public void where(char symbol, List<BlockIngredient> blockMatcher) {
            this.keys.put(symbol, blockMatcher);
        }

        public BlockStructure build() {
            this.checkMissingPredicates();
            BlockPos machinePos = this.getMachinePos();
            Map<BlockPos, List<BlockIngredient>> blocks = new HashMap<>();
            for(int i = 0; i < this.pattern.size(); ++i) {
                for(int j = 0; j < this.aisleHeight; ++j) {
                    for(int k = 0; k < this.rowWidth; ++k) {
                        blocks.put(new BlockPos(k - machinePos.getX(), i - machinePos.getY(), j - machinePos.getZ()), this.keys.get((this.pattern.get(i)).get(j).charAt(k)));
                    }
                }
            }
            //Remove default keys, or they will be serialized by the codec.
            DEFAULT_KEYS.forEach(this.keys::remove);
            return new BlockStructure(Collections.unmodifiableMap(blocks), Collections.unmodifiableList(this.pattern), Collections.unmodifiableMap(this.keys));
        }

        private BlockPos getMachinePos() {
            BlockPos machinePos = null;
            for(int i = 0; i < this.pattern.size(); ++i) {
                for(int j = 0; j < this.aisleHeight; ++j) {
                    for(int k = 0; k < this.rowWidth; ++k) {
                       if((this.pattern.get(i)).get(j).charAt(k) == 'm')
                           if(machinePos == null)
                               machinePos = new BlockPos(k, i, j);
                           else
                               throw new IllegalStateException("The structure pattern need exactly one 'm' character to defined the machine position, several found !");
                    }
                }
            }
            if(machinePos != null)
                return machinePos;
            throw new IllegalStateException("You need to define the machine position in the structure with character 'm'");
        }

        private void checkMissingPredicates() {
            List<Character> list = Lists.newArrayList();

            for(Map.Entry<Character, List<BlockIngredient>> entry : this.keys.entrySet()) {
                if (entry.getValue().isEmpty()) {
                    list.add(entry.getKey());
                }
            }

            if (!list.isEmpty()) {
                throw new IllegalStateException("Blocks for character(s) " + COMMA_JOIN.join(list) + " are missing");
            }
        }
    }
}
