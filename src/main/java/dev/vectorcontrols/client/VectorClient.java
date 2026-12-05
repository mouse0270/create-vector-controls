package dev.vectorcontrols.client;

import dev.vectorcontrols.VectorControls;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=VectorControls.ID, bus=EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class VectorClient {
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(VectorControls.ENTITY.get(),VectorRenderer::new);
        event.registerBlockEntityRenderer(VectorControls.SMART_ENTITY.get(),VectorRenderer::new);
        event.registerBlockEntityRenderer(VectorControls.BEARING_ENTITY.get(),VectorBearingRenderer::new);
        event.registerBlockEntityRenderer(VectorControls.GYRO_BEARING_ENTITY.get(),VectorGyroRenderer::new);
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        VectorRenderer.registerModels();
        net.createmod.ponder.foundation.PonderIndex.addPlugin(new dev.vectorcontrols.ponder.VectorPonderPlugin());
        event.enqueueWork(() -> {
            net.minecraft.client.renderer.item.ItemProperties.register(VectorControls.UNDERWATER_ITEM.get(),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(VectorControls.ID,"andesite_finish"),
                (stack,level,entity,seed)->Boolean.TRUE.equals(stack.getOrDefault(net.minecraft.core.component.DataComponents.BLOCK_STATE,net.minecraft.world.item.component.BlockItemStateProperties.EMPTY).get(dev.vectorcontrols.UnderwaterPropellerBlock.ANDESITE_FINISH))?1:0);
            registerTooltip(VectorControls.ITEM.get(),dev.eriksonn.aeronautics.index.AeroBlocks.ANDESITE_PROPELLER.get());
            registerTooltip(VectorControls.WOODEN_ITEM.get(),dev.eriksonn.aeronautics.index.AeroBlocks.WOODEN_PROPELLER.get());
            registerTooltip(VectorControls.SMART_ITEM.get(),dev.eriksonn.aeronautics.index.AeroBlocks.SMART_PROPELLER.get());
            registerTooltip(VectorControls.UNDERWATER_ITEM.get(),dev.eriksonn.aeronautics.index.AeroBlocks.ANDESITE_PROPELLER.get());
            registerTooltip(VectorControls.BEARING_ITEM.get(),dev.eriksonn.aeronautics.index.AeroBlocks.PROPELLER_BEARING.get());
            registerTooltip(VectorControls.GYRO_BEARING_ITEM.get(),dev.eriksonn.aeronautics.index.AeroBlocks.GYROSCOPIC_PROPELLER_BEARING.get());
        });
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(VectorControls.GYRO_BEARING_ENTITY.get()).factory(dev.eriksonn.aeronautics.content.blocks.propeller.bearing.gyroscopic_propeller_bearing.GyroscopicPropellerBearingVisual::new).skipVanillaRender(be -> false).apply());
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(VectorControls.ENTITY.get())
            .factory(VectorVisual::new).skipVanillaRender(be -> false).apply());
    }
    private static void registerTooltip(net.minecraft.world.item.Item item,net.minecraft.world.level.block.Block stressSource){
        // Same source blocks as the entities' getStressConfigKey, including dynamic bearing stress.
        com.simibubi.create.foundation.item.TooltipModifier.REGISTRY.register(item,
            new com.simibubi.create.foundation.item.ItemDescription.Modifier(item,net.createmod.catnip.lang.FontHelper.Palette.STANDARD_CREATE)
                .andThen(new com.simibubi.create.foundation.item.KineticStats(stressSource)));
    }}



