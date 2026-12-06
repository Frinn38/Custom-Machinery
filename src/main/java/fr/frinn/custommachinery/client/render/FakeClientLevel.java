package fr.frinn.custommachinery.client.render;

import fr.frinn.custommachinery.common.util.PartialBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Block.UpdateFlags;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.storage.TagValueInput;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

public class FakeClientLevel extends ClientLevel {

    private final FakeChunkSource fakeChunkSource;

    public FakeClientLevel(Minecraft mc) {
        super(Objects.requireNonNull(mc.getConnection()), Objects.requireNonNull(mc.level).getLevelData(), Level.OVERWORLD, mc.level.registryAccess().holderOrThrow(BuiltinDimensionTypes.OVERWORLD), 12, 12, mc.levelRenderer, false, -1, 0);
        this.fakeChunkSource = new FakeChunkSource();
    }

    public void setPartialBlockState(BlockPos pos, PartialBlockState state) {
        this.setBlock(pos, state.getBlockState(), Block.UPDATE_ALL_IMMEDIATE);
        CompoundTag tag = state.getNbt();
        BlockEntity be = this.getBlockEntity(pos);
        if (tag != null && !tag.isEmpty() && be != null)
            be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, this.registryAccess(), tag));
        if (be != null) {
            be.setLevel(this);
            be.onLoad();
        }
    }

    @Override
    public ClientChunkCache getChunkSource() {
        return this.fakeChunkSource;
    }

    private class FakeChunkSource extends ClientChunkCache {

        private final LevelLightEngine lightEngine = new LevelLightEngine(this, true, true);
        private final Map<ChunkPos, FakeChunk> chunkMap = new HashMap<>();

        public FakeChunkSource() {
            super(FakeClientLevel.this, 12);
        }

        @Override
        @Nullable
        public LevelChunk getChunk(int x, int z, ChunkStatus chunkStatus, boolean load) {
            ChunkPos pos = new ChunkPos(x, z);
            return chunkMap.computeIfAbsent(pos, key -> new FakeChunk(FakeClientLevel.this, key));
        }

        @Override
        public void tick(BooleanSupplier booleanSupplier, boolean b) {

        }

        @Override
        public String gatherStats() {
            return "";
        }

        @Override
        public int getLoadedChunksCount() {
            return 0;
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return this.lightEngine;
        }

        @Override
        public BlockGetter getLevel() {
            return FakeClientLevel.this;
        }
    }

    private class FakeChunk extends LevelChunk {

        public FakeChunk(Level level, ChunkPos pos) {
            super(level, pos);
        }

        @Override
        @Nullable
        public BlockState setBlockState(BlockPos pos, BlockState state, @UpdateFlags int flags) {
            return super.setBlockState(pos, state, flags);
        }
    }
}
