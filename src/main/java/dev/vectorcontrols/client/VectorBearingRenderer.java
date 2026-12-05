package dev.vectorcontrols.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.eriksonn.aeronautics.index.AeroPartialModels;
import dev.vectorcontrols.VectorBearingEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
public final class VectorBearingRenderer extends KineticBlockEntityRenderer<VectorBearingEntity> {
    public VectorBearingRenderer(BlockEntityRendererProvider.Context context){super(context);}
    @Override protected SuperByteBuffer getRotatedModel(VectorBearingEntity be,BlockState state){return CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF,state,be.getBlockDirection().getOpposite());}
    @Override protected void renderSafe(VectorBearingEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        renderRotatingBuffer(be,getRotatedModel(be,be.getBlockState()),pose,buffers.getBuffer(RenderType.solid()),light);
        var n=be.normal();
        pose.pushPose();pose.translate(.5+n.x*.25,.5+n.y*.25,.5+n.z*.25);
        pose.mulPose(be.renderTilt(partial));
        pose.mulPose(new Quaternionf().rotationAxis((float)Math.toRadians(be.getInterpolatedAngle(partial-1)),(float)Math.abs(n.x),(float)Math.abs(n.y),(float)Math.abs(n.z)));
        pose.translate(-n.x*.25,-n.y*.25,-n.z*.25);
        pose.mulPose(dev.simulated_team.simulated.util.SimMathUtils.getBlockStateOrientation(be.getBlockDirection()));
        pose.translate(-.5,-.5,-.5);
        CachedBuffers.partial(AeroPartialModels.BEARING_PLATE,be.getBlockState()).light(light).renderInto(pose,buffers.getBuffer(RenderType.solid()));
        pose.popPose();VectorRenderer.renderSlots(be,pose,buffers,light,overlay);
    }
}
