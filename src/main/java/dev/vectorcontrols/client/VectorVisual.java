package dev.vectorcontrols.client;

import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.SimplePropellerVisual;
import dev.vectorcontrols.VectorPropellerEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class VectorVisual extends SimplePropellerVisual<VectorPropellerEntity> {
    public VectorVisual(VisualizationContext context,VectorPropellerEntity be,float partial) {
        super(context,be,partial);
        // The native visual hard-codes the Andesite offset; marine rotors sit farther forward.
        var normal=net.minecraft.world.phys.Vec3.atLowerCornerOf(be.getBlockDirection().getNormal());
        propeller.position(net.minecraft.world.phys.Vec3.atLowerCornerOf(getVisualPosition()).add(normal.scale(be.getOffset())).toVector3f()).setChanged();
    }
    @Override public PartialModel getModel(BlockState state) {return state.getBlock() instanceof dev.vectorcontrols.UnderwaterPropellerBlock?VectorRenderer.EMPTY:VectorRenderer.model(state);}
    @Override public void beginFrame(DynamicVisual.Context context) {
        propeller.rotation(VectorRenderer.rotation(blockEntity,context.partialTick())).setChanged();
    }
}

