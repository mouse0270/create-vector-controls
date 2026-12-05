package dev.vectorcontrols.tests;
import dev.vectorcontrols.client.VectorRenderer;

import dev.vectorcontrols.*;
import com.mojang.math.Axis;
import com.mojang.blaze3d.platform.Lighting;
import com.simibubi.create.AllPartialModels;
import dev.eriksonn.aeronautics.index.AeroPartialModels;
import dev.simulated_team.simulated.util.SimMathUtils;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Opt-in icon photography using the production baked models and textures. */
@EventBusSubscriber(modid="vectorcontrols_tests", value=Dist.CLIENT)
public final class IconPhotos {
    private static int ticks;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("vectorcontrols.iconPhotos")) return;
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null) return;
        ticks++;
        if(ticks==10) mc.setScreen(new Preview());
        if(ticks==40) Screenshot.grab(mc.gameDirectory,System.getProperty("vectorcontrols.iconName","vector-andesite-icon-teal.png"),mc.getMainRenderTarget(),m->{});
        if(ticks==55) {System.out.println("VECTOR_ICON_RENDER_COMPLETE");mc.stop();}
    }
    private static final class Preview extends Screen {
        private final VectorPropellerEntity be;
        Preview() {
            super(Component.literal("Vector Andesite icon preview"));
            var state=VectorPropellers.BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,Direction.SOUTH);
            be=new VectorPropellerEntity(BlockPos.ZERO,state);
            be.setLevel(Minecraft.getInstance().level);be.initialize();
        }
        @Override public void render(GuiGraphics g,int mx,int my,float partial) {
            g.fill(0,0,width,height,(0xff000000 | Integer.parseInt(System.getProperty("vectorcontrols.iconColor","426e70"),16)));g.flush();
            Lighting.setupFor3DItems();
            var pose=g.pose();pose.pushPose();
            float size=Math.min(width,height)*.37f;
            pose.translate(width*.5,height*.5,200);
            pose.scale(size,-size,size);
            pose.mulPose(Axis.XP.rotationDegrees(20));
            pose.mulPose(Axis.YP.rotationDegrees(-35));
            pose.translate(-.5,-.5,-.5);
            var mc=Minecraft.getInstance();var buffers=mc.renderBuffers().bufferSource();
            var state=be.getBlockState();int light=0xf000f0;
            mc.getBlockRenderer().renderSingleBlock(state,pose,buffers,light,OverlayTexture.NO_OVERLAY);
            CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF,state,Direction.NORTH).light(light).renderInto(pose,buffers.getBuffer(RenderType.solid()));
            pose.pushPose();pose.translate(.5,.5,.5+be.getOffset());
            pose.mulPose(SimMathUtils.getBlockStateOrientation(Direction.SOUTH));
            pose.mulPose(Axis.YP.rotationDegrees(25));
            pose.translate(-.5,-.5,-.5);
            CachedBuffers.partial(AeroPartialModels.ANDESITE_PROPELLER,state).light(light).renderInto(pose,buffers.getBuffer(RenderType.solid()));
            pose.popPose();
            VectorRenderer.renderSlots(be,pose,buffers,light,OverlayTexture.NO_OVERLAY);
            buffers.endBatch();pose.popPose();Lighting.setupFor3DItems();
        }
        @Override public boolean isPauseScreen(){return false;}
    }
}
