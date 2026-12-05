package fr.frinn.custommachinery.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.frinn.custommachinery.common.init.CMRegistration;
import fr.frinn.custommachinery.common.init.StructureCreatorItem;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

import java.util.Collections;
import java.util.List;

public class StructureCreatorRenderer {

    public static void renderSelectedBlocks(PoseStack pose) {
        if(Minecraft.getInstance().player != null && Minecraft.getInstance().player.getMainHandItem().getItem() == CMRegistration.STRUCTURE_CREATOR_ITEM.get()) {
            MultiBufferSource.BufferSource buffer = Minecraft.getInstance().renderBuffers().bufferSource();
            VertexConsumer builder = buffer.getBuffer(RenderTypes.lines());
            Vec3 playerPos = Minecraft.getInstance().gameRenderer.getMainCamera().position();
            List<BlockPos> blocks = StructureCreatorItem.getSelectedBlocks(Minecraft.getInstance().player.getMainHandItem());
            blocks.forEach(pos -> {
                AABB box = new AABB(pos);
                pose.pushPose();
                pose.translate(-playerPos.x(), -playerPos.y(), -playerPos.z());
                BlockOutlineRenderState state = new BlockOutlineRenderState(BlockPos.ZERO, false, false, Shapes.create(box), Collections.emptyList());
                if(SharedConstants.DEBUG_SHAPES)
                    ShapeRenderer.renderShape(pose, builder, state.shape(), 0, 0, 0, ARGB.colorFromFloat(1.0F, 1.0F, 1.0F, 1.0F), 10);
                else
                    ShapeRenderer.renderShape(pose, builder, state.shape(), 0, 0, 0, ARGB.colorFromFloat(1.0F, 0.0F, 0.0F, 1.0F), 10);
                pose.popPose();
            });
            buffer.endBatch(RenderTypes.lines());
        }
    }
}
