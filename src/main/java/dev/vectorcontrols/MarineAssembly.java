package dev.vectorcontrols;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

/** Original 2x2 gearbox grouping. Membership is derived from blocks, never persisted as absolute ship positions. */
public final class MarineAssembly {
    private MarineAssembly(){}
    private static final ThreadLocal<Boolean> copying=ThreadLocal.withInitial(()->false);
    public record Group(BlockPos anchor,Direction facing) {
        public List<BlockPos> members(){return square(anchor,facing);}
        public Vector3d center(){var v=new Vector3d(anchor.getX()+.5,anchor.getY()+.5,anchor.getZ()+.5);for(Direction d:axes(facing))v.add(d.getStepX()*.5,d.getStepY()*.5,d.getStepZ()*.5);return v;}
    }
    private static Direction[] axes(Direction facing){return switch(facing.getAxis()){
        case X -> new Direction[]{Direction.UP,Direction.SOUTH};
        case Y -> new Direction[]{Direction.EAST,Direction.SOUTH};
        case Z -> new Direction[]{Direction.EAST,Direction.UP};
    };}
    public static List<BlockPos> square(BlockPos anchor,Direction facing){var d=axes(facing);return List.of(anchor,anchor.relative(d[0]),anchor.relative(d[1]),anchor.relative(d[0]).relative(d[1]));}
    public static VectorPropellerEntity member(Level level,BlockPos pos){return level!=null&&level.hasChunkAt(pos)&&level.getBlockEntity(pos) instanceof VectorPropellerEntity b&&b.isUnderwater()&&!b.isRemoved()?b:null;}
    public static VectorPropellerEntity leader(VectorPropellerEntity be){var g=be.assembly;var result=g==null?null:member(be.getLevel(),g.anchor());return result==null?be:result;}
    public static boolean connected(VectorPropellerEntity a,VectorPropellerEntity b){
        return a.assembly!=null&&a.assembly.equals(b.assembly)&&a.getBlockDirection()==b.getBlockDirection()&&a.getBlockPos().distManhattan(b.getBlockPos())==1;
    }
    public static void refresh(VectorPropellerEntity seed){
        Level level=seed.getLevel();if(level==null||level.isClientSide)return;
        long now=level.getGameTime();if(seed.lastAssemblyScan==now)return;
        if(seed.lastAssemblyScan!=Long.MIN_VALUE&&now%10!=0)return;
        Map<BlockPos,VectorPropellerEntity> found=new HashMap<>();Set<BlockPos> visited=new HashSet<>();ArrayDeque<BlockPos> queue=new ArrayDeque<>();queue.add(seed.getBlockPos());
        // Include the old members so a broken/rotated square also clears disconnected remnants.
        if(seed.assembly!=null)queue.addAll(seed.assembly.members());
        while(!queue.isEmpty()){
            var p=queue.removeFirst();if(!visited.add(p))continue;var be=member(level,p);if(be==null)continue;
            found.put(p,be);be.lastAssemblyScan=now;for(Direction d:Direction.values())queue.add(p.relative(d));
        }
        List<BlockPos> order=new ArrayList<>(found.keySet());order.sort(Comparator.<BlockPos>comparingInt(p->p.getX()).thenComparingInt(BlockPos::getY).thenComparingInt(BlockPos::getZ));
        Map<BlockPos,Group> desired=new HashMap<>();List<Group> groups=new ArrayList<>();
        // Greedy deterministic tiling gives disjoint squares even in 3x2 and 4x4 arrays.
        for(BlockPos anchor:order){
            var be=found.get(anchor);var state=be.getBlockState();var g=new Group(anchor,be.getBlockDirection());boolean valid=true;
            for(var p:g.members()){var other=found.get(p);if(other==null||other.receivers==null||desired.containsKey(p)||other.getBlockDirection()!=g.facing()||other.getBlockState().getValue(VectorPropellerBlock.REVERSED)!=state.getValue(VectorPropellerBlock.REVERSED)){valid=false;break;}}
            if(valid){groups.add(g);for(var p:g.members())desired.put(p,g);}
        }
        var changed=order.stream().map(found::get).filter(be->!Objects.equals(be.assembly,desired.get(be.getBlockPos()))).toList();
        if(changed.isEmpty()){for(var be:found.values())if(be.getBlockState().getValue(UnderwaterPropellerBlock.GROUPED)!=(be.assembly!=null))level.setBlock(be.getBlockPos(),be.getBlockState().setValue(UnderwaterPropellerBlock.GROUPED,be.assembly!=null),3);return;}
        // Remove old connections before changing membership; then all new connections become visible together.
        for(var be:changed){be.detachKinetics();if(be.hasNetwork())be.getOrCreateNetwork().remove(be);be.removeSource();}
        for(var be:changed)be.assembly=desired.get(be.getBlockPos());
        for(var g:groups)if(changed.stream().anyMatch(be->g.equals(be.assembly))){
            var source=found.get(g.anchor());
            for(var p:g.members()){var candidate=found.get(p);if(configured(candidate)){source=candidate;break;}}
            copySettings(source,g);
            // A mixed square takes its deterministic anchor's cosmetic finish.
            finishChanged(found.get(g.anchor()),found.get(g.anchor()).getBlockState().getValue(UnderwaterPropellerBlock.ANDESITE_FINISH));
        }
        for(var be:found.values()){
            boolean grouped=be.assembly!=null;var state=be.getBlockState();
            if(state.getValue(UnderwaterPropellerBlock.GROUPED)!=grouped)level.setBlock(be.getBlockPos(),state.setValue(UnderwaterPropellerBlock.GROUPED,grouped),3);
        }
        for(var be:changed){be.updateSpeed=true;be.setChanged();be.sendData();}
        for(var be:changed)be.attachKinetics();
    }
    private static boolean configured(VectorPropellerEntity be){if(be.receivers==null)return false;for(var r:be.receivers)if(!r.item(true).isEmpty()||!r.item(false).isEmpty())return true;return false;}
    private static void copySettings(VectorPropellerEntity source,Group group){
        if(source.receivers==null)return;copying.set(true);
        try{for(var p:group.members()){var other=member(source.getLevel(),p);if(other==null||other==source||other.receivers==null)continue;
            for(int c=0;c<4;c++)for(boolean first:new boolean[]{true,false})other.receivers[c].frequency(first,source.receivers[c].item(first));
            other.steeringMode.setValue(source.steeringMode.getValue());
        }}finally{copying.set(false);}
    }
    public static void frequencyChanged(VectorPropellerEntity source){if(source.assembly!=null&&!copying.get())copySettings(source,source.assembly);}
    public static void modeChanged(VectorPropellerEntity source,int value){
        if(source.assembly==null||copying.get())return;copying.set(true);
        try{for(var p:source.assembly.members()){var other=member(source.getLevel(),p);if(other!=null&&other!=source&&other.steeringMode!=null&&other.steeringMode.getValue()!=value)other.steeringMode.setValue(value);}}finally{copying.set(false);}
    }
    public static boolean outerFace(VectorPropellerEntity be,Direction side){return be.assembly==null||!be.assembly.members().contains(be.getBlockPos().relative(side));}
    public static void finishChanged(VectorPropellerEntity source,boolean andesite){
        var level=source.getLevel();if(level==null||level.isClientSide)return;
        var positions=source.assembly==null?List.of(source.getBlockPos()):source.assembly.members();
        for(var pos:positions){var be=member(level,pos);if(be!=null&&be.getBlockState().getValue(UnderwaterPropellerBlock.ANDESITE_FINISH)!=andesite)
            level.setBlock(pos,be.getBlockState().setValue(UnderwaterPropellerBlock.ANDESITE_FINISH,andesite),3);}
    }
}


