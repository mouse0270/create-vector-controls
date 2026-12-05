package dev.vectorcontrols.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlock;
import dev.eriksonn.aeronautics.index.AeroPartialModels;
import dev.simulated_team.simulated.util.SimMathUtils;
import dev.vectorcontrols.VectorPropellerBlock;
import dev.vectorcontrols.VectorPropellerEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3d;

public final class VectorRenderer extends KineticBlockEntityRenderer<VectorPropellerEntity> {
    private static final PartialModel BLUE_SLOT=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/slot_blue"));
    private static final PartialModel RED_SLOT=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/slot_red"));
    private static final PartialModel WATER_ROTOR=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/underwater/rotor"));
    private static final PartialModel WATER_REVERSED=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/underwater/rotor_reversed"));
    static final PartialModel EMPTY=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/empty"));
    private static final PartialModel MARINE_JOINT=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/underwater/joint"));
    private static final PartialModel MARINE_SPINDLE=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/underwater/spindle"));
    private static final PartialModel MARINE_SINGLE_SPINDLE=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/underwater/spindle_single"));
    private static final PartialModel WATER_ANDESITE=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/underwater/rotor_andesite"));
    private static final PartialModel WATER_ANDESITE_REVERSED=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/underwater/rotor_reversed_andesite"));
    private static final PartialModel JOINT_ANDESITE=PartialModel.of(ResourceLocation.fromNamespaceAndPath("vectorcontrols","block/underwater/joint_andesite"));
    static void registerModels() { /* Load partial model declarations before model baking. */ }
    public VectorRenderer(BlockEntityRendererProvider.Context context) {super(context);}
    static PartialModel model(BlockState state) { if(state.getBlock() instanceof dev.vectorcontrols.UnderwaterPropellerBlock)return state.getValue(dev.vectorcontrols.UnderwaterPropellerBlock.ANDESITE_FINISH)?(state.getValue(BasePropellerBlock.REVERSED)?WATER_ANDESITE_REVERSED:WATER_ANDESITE):(state.getValue(BasePropellerBlock.REVERSED)?WATER_REVERSED:WATER_ROTOR);
        if(state.getBlock() instanceof dev.vectorcontrols.VectorSmartPropellerBlock)return state.getValue(BasePropellerBlock.REVERSED)?AeroPartialModels.SMART_PROPELLER_REVERSED:AeroPartialModels.SMART_PROPELLER;
        if(state.is(dev.vectorcontrols.VectorControls.WOODEN_BLOCK.get()))return state.getValue(BasePropellerBlock.REVERSED)?AeroPartialModels.WOODEN_PROPELLER_REVERSED:AeroPartialModels.WOODEN_PROPELLER;
        return state.getValue(BasePropellerBlock.REVERSED)?AeroPartialModels.ANDESITE_PROPELLER_REVERSED:AeroPartialModels.ANDESITE_PROPELLER;
    }
    static float spin(VectorPropellerEntity be,float partial) {
        return (float)Math.toRadians(2*(be.getPreviousAngle()*(1-partial)+be.getAngle()*partial))
            +getRotationOffsetForPosition(be,be.getBlockPos(),be.getBlockDirection().getAxis());
    }
    static Quaternionf rotation(VectorPropellerEntity be,float partial) {
        Direction.Axis axis=be.getBlockDirection().getAxis();
        return be.tilt(partial).rotateAxis(spin(be,partial),axis==Direction.Axis.X?1:0,axis==Direction.Axis.Y?1:0,axis==Direction.Axis.Z?1:0)
            .mul(SimMathUtils.getBlockStateOrientation(be.getBlockDirection()));
    }
    @Override protected SuperByteBuffer getRotatedModel(VectorPropellerEntity be, BlockState state) {
        return CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF,state,be.getBlockDirection().getOpposite());
    }
    @Override protected void renderSafe(VectorPropellerEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        boolean visual=VisualizationManager.supportsVisualization(be.getLevel());
        if(be.isSmart() || be.isUnderwater() || !visual) {
            if(be.isSmart()||!visual)renderRotatingBuffer(be,getRotatedModel(be,be.getBlockState()),pose,buffers.getBuffer(RenderType.solid()),light);
            if(be.isAssemblyLeader()){
                Vector3d f=be.isSmart()?be.renderDirection(partial):be.forward();
                var center=be.rotorCenter().sub(be.getBlockPos().getX(),be.getBlockPos().getY(),be.getBlockPos().getZ());
                if(be.assembly!=null){
                    pose.pushPose();pose.translate(center.x,center.y,center.z);pose.mulPose(SimMathUtils.getBlockStateOrientation(be.getBlockDirection()));pose.translate(-.5,-.5,-.5);
                    CachedBuffers.partial(be.getBlockState().getValue(dev.vectorcontrols.UnderwaterPropellerBlock.ANDESITE_FINISH)?JOINT_ANDESITE:MARINE_JOINT,be.getBlockState()).light(light).renderInto(pose,buffers.getBuffer(RenderType.solid()));pose.popPose();
                }
                pose.pushPose();pose.translate(center.x+f.x*be.getOffset(),center.y+f.y*be.getOffset(),center.z+f.z*be.getOffset());
                if(be.isSmart()) {var d=be.renderDirection(partial);pose.mulPose(new Quaternionf().rotationTo(0,1,0,(float)d.x,(float)d.y,(float)d.z).rotateY(spin(be,partial)));}
                else pose.mulPose(rotation(be,partial));
                if(be.isUnderwater()){
                    // Shares the rotor transform so the spindle remains connected while steering.
                    pose.pushPose();pose.translate(-.5,-.5,-.5);
                    CachedBuffers.partial(be.assembly==null?MARINE_SINGLE_SPINDLE:MARINE_SPINDLE,be.getBlockState()).light(light).renderInto(pose,buffers.getBuffer(RenderType.solid()));pose.popPose();
                }
                int layers=be.assembly==null?1:2;
                for(int layer=0;layer<layers;layer++){
                    pose.pushPose();
                    if(layers==2){pose.translate(0,layer*.25,0);pose.mulPose(new Quaternionf().rotateY(layer*(float)Math.PI/4));pose.scale(1.35f,1,1.35f);}
                    pose.translate(-.5,-.5,-.5);
                    CachedBuffers.partial(model(be.getBlockState()),be.getBlockState()).light(light).renderInto(pose,buffers.getBuffer(RenderType.solid()));pose.popPose();
                }
                pose.popPose();
            }
        }        if(be.isSmart()) {
            Vector3d d=be.renderDirection(partial);
            pose.pushPose();pose.translate(.5,.5,.5);
            pose.mulPose(new Quaternionf().rotationTo(0,1,0,(float)d.x,(float)d.y,(float)d.z));
            if(be.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS)==Direction.Axis.X)pose.mulPose(new Quaternionf().rotateY((float)Math.PI/2));
            pose.translate(-.5,-.5625,-.5);
            CachedBuffers.partial(AeroPartialModels.SMART_PROPELLER_HINGE,be.getBlockState()).light(light).renderInto(pose,buffers.getBuffer(RenderType.solid()));
            pose.popPose();
        }
        renderSlots(be,pose,buffers,light,overlay);
    }
    public static void renderSlots(dev.vectorcontrols.SteeringHost host,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        var be=host.steeringEntity();
        if(host instanceof VectorPropellerEntity marine && !marine.isAssemblyLeader())return;
        // Match Create Redstone Link after its blockstate rotation: red is first, blue is second.
        // Keep saved frequency order and controller bindings unchanged.
        for(int channel=0;channel<4;channel++) for(int slot=0;slot<2;slot++) {
            Vector3d p=VectorPropellerBlock.slotPosition(host,channel,slot==0);
            Vector3d n=VectorPropellerBlock.channelNormal(host.getBlockDirection(),channel);
            ItemStack stack=host.steeringReceivers()[channel].item(slot==0);
            pose.pushPose();pose.translate(p.x,p.y,p.z);
            pose.mulPose(new Quaternionf().rotationTo(0,0,1,(float)n.x,(float)n.y,(float)n.z));
            pose.pushPose();pose.translate(-.5,-.5,-.5);
            CachedBuffers.partial(slot==0?RED_SLOT:BLUE_SLOT,be.getBlockState()).light(light).renderInto(pose,buffers.getBuffer(RenderType.solid()));
            pose.popPose();
            if(!stack.isEmpty()) {
                pose.translate(0,0,.045);pose.scale(.22f,.22f,.22f);
                Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,light,overlay,pose,buffers,be.getLevel(),0);
            }
            pose.popPose();
        }
    }
}










