package dev.vectorcontrols.client;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eriksonn.aeronautics.content.blocks.propeller.bearing.gyroscopic_propeller_bearing.GyroscopicPropellerBearingRenderer;
import dev.eriksonn.aeronautics.content.blocks.propeller.bearing.gyroscopic_propeller_bearing.GyroscopicPropellerBearingBlockEntity;
import dev.vectorcontrols.SteeringHost;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
public final class VectorGyroRenderer extends GyroscopicPropellerBearingRenderer {
    public VectorGyroRenderer(BlockEntityRendererProvider.Context context){super(context);}
    @Override protected void renderSafe(GyroscopicPropellerBearingBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        super.renderSafe(be,partial,pose,buffers,light,overlay);
        VectorRenderer.renderSlots((SteeringHost)be,pose,buffers,light,overlay);
    }
}
