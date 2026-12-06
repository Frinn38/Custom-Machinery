package fr.frinn.custommachinery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.datafixers.util.Pair;
import fr.frinn.custommachinery.client.ClientHandler;
import fr.frinn.custommachinery.common.config.CMConfig;
import fr.frinn.custommachinery.common.util.BlockIngredient;
import fr.frinn.custommachinery.common.util.CycleTimer;
import fr.frinn.custommachinery.common.util.PartialBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.neoforged.neoforge.client.NeoForgeRenderTypes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class StructureRenderer {

    private final int time;
    private final long start;
    private final Function<Direction, Map<BlockPos, List<BlockIngredient>>> blocksGetter;
    private final CycleTimer timer;

    public StructureRenderer(int time, Function<Direction, Map<BlockPos, List<BlockIngredient>>> blocksGetter) {
        this.time = time;
        this.start = System.currentTimeMillis();
        this.blocksGetter = blocksGetter;
        this.timer = new CycleTimer(CMConfig.CONFIG.blockTagCycleTime);
    }

    public void render(PoseStack pose, MultiBufferSource buffer, Direction direction, Level level, BlockPos machinePos) {
        Map<BlockPos, List<BlockIngredient>> blocks = this.blocksGetter.apply(direction);
        this.timer.onDraw();
        FakeClientLevel fakeLevel = new FakeClientLevel(Minecraft.getInstance());
        ModelBlockRenderer blockRenderer = new ModelBlockRenderer(true, false, Minecraft.getInstance().getBlockColors());

        blocks.forEach((pos, ingredients) -> {
            pose.pushPose();
            pose.translate(pos.getX(), pos.getY(), pos.getZ());
            if(!(pos.getX() == 0 && pos.getY() == 0 && pos.getZ() == 0) && !ingredients.isEmpty() && ingredients.getFirst() != BlockIngredient.ANY) {
                Pair<PartialBlockState, Boolean> pair = this.timer.get(ingredients.stream().flatMap(blockIngredient -> blockIngredient.getAll().stream().map(state -> Pair.of(state, blockIngredient.not()))).toList());
                BlockPos blockPos = machinePos.offset(pos);
                if(pair != null && pair.getFirst() != PartialBlockState.ANY) {
                    if(level.getBlockState(blockPos).isAir()) {
                        renderTransparentBlock(fakeLevel, pos, pair.getFirst(), pose, buffer, blockRenderer);
                        if(pair.getSecond())
                            renderNope(pose, buffer);
                    } else if(ingredients.stream().noneMatch(blockIngredient -> blockIngredient.test(new BlockInWorld(level, blockPos, false))))
                        renderNope(pose, buffer);
                }
            }
            pose.popPose();
        });
    }

    private void renderTransparentBlock(FakeClientLevel fakeLevel, BlockPos pos, PartialBlockState state, PoseStack pose, MultiBufferSource buffer, ModelBlockRenderer blockRenderer) {
        fakeLevel.setPartialBlockState(pos, state);
        BlockState blockState = fakeLevel.getBlockState(pos);

        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(blockState);
        VertexConsumer builder = buffer.getBuffer(NeoForgeRenderTypes.BLOCK_ITEM_LAYERED_TRANSLUCENT.get());
        BlockQuadOutput output = (x, y, z, quad, instance) -> {
            instance.multiplyColor(ARGB.color(204, 255, 255, 255));
            builder.putBakedQuad(pose.last(), quad, instance);
        };

        pose.pushPose();
        pose.translate(0.1F, 0.1F, 0.1F);
        pose.scale(0.8F, 0.8F, 0.8F);
        blockRenderer.tesselateBlock(output, 0, 0, 0, fakeLevel, pos, blockState, model, 42L);
        pose.popPose();
    }

    private void renderNope(PoseStack pose, MultiBufferSource buffer) {
        VertexConsumer builder = buffer.getBuffer(NeoForgeRenderTypes.BLOCK_ITEM_LAYERED_CUTOUT.get());
        pose.translate(-0.01F, -0.01F, -0.01F);
        pose.scale(1.02F, 1.02F, 1.02F);
        BlockStateModel model = ClientHandler.getNopeModel();
        if(model != Minecraft.getInstance().getModelManager().getBlockStateModelSet().missingModel()) {
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), RandomSource.create(0), parts);
            QuadInstance instance = new QuadInstance();
            instance.setColor(ARGB.color(204, 255, 255, 255));
            parts.forEach(part -> {
                Arrays.stream(Direction.values())
                        .flatMap(direction -> part.getQuads(direction).stream())
                        .forEach(quad -> builder.putBakedQuad(pose.last(), quad, instance));
                part.getQuads(null)
                        .forEach(quad -> builder.putBakedQuad(pose.last(), quad, instance));
            });
        }
    }

    public boolean shouldRender() {
        return System.currentTimeMillis() < this.start + this.time;
    }
}
