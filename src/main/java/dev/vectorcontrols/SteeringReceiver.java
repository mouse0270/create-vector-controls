package dev.vectorcontrols;

import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.infrastructure.config.AllConfigs;
import dev.ryanhcode.sable.Sable;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3d;

/** Each axis receiver owns its frequency data and its own network membership. */
public final class SteeringReceiver extends BlockEntityBehaviour implements IRedstoneLinkable {
    private final BehaviourType<SteeringReceiver> type;
    private final String key;
    private Frequency first = Frequency.EMPTY, second = Frequency.EMPTY;
    private boolean registered;
    public SteeringReceiver(com.simibubi.create.foundation.blockEntity.SmartBlockEntity be, BehaviourType<SteeringReceiver> type, String key) {
        super(be); this.type = type; this.key = key;
    }
    @Override public BehaviourType<?> getType() { return type; }
    @Override public boolean isSafeNBT() { return true; }
    @Override public boolean isListening() { return true; }
    @Override public int getTransmittedStrength() { return 0; }
    @Override public void setReceivedStrength(int value) { /* Poll at the receiver's physical location each tick. */ }
    @Override public BlockPos getLocation() { return getPos(); }
    @Override public Couple<Frequency> getNetworkKey() { return Couple.create(first, second); }
    @Override public boolean isAlive() {
        return !blockEntity.isRemoved() && !blockEntity.isChunkUnloaded() && getWorld().isLoaded(getPos())
            && getWorld().getBlockEntity(getPos()) == blockEntity;
    }
    @Override public void initialize() {
        super.initialize();
        if (!getWorld().isClientSide) { Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(getWorld(), this); registered = true; }
    }
    @Override public void unload() {
        if (registered) { Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(getWorld(), this); registered = false; }
        super.unload();
    }
    public ItemStack item(boolean firstSlot) { return (firstSlot ? first : second).getStack(); }
    public void frequency(boolean firstSlot, ItemStack stack) {
        if (registered) Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(getWorld(), this);
        Frequency value = Frequency.of(stack.copyWithCount(stack.isEmpty() ? 0 : 1));
        if (firstSlot) first = value; else second = value;
        if (registered) Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(getWorld(), this);
        blockEntity.setChanged(); blockEntity.sendData(); if(blockEntity instanceof VectorPropellerEntity be)MarineAssembly.frequencyChanged(be);
    }
    public int power() {
        if (!registered || first.getStack().isEmpty() && second.getStack().isEmpty()) return 0;
        int power = 0;
        double range = AllConfigs.server().logistics.linkRange.get();
        Vector3d origin = Sable.HELPER.projectOutOfSubLevel(getWorld(), center(getPos()));
        for (IRedstoneLinkable actor : Create.REDSTONE_LINK_NETWORK_HANDLER.getNetworkOf(getWorld(), this)) {
            if (actor.isListening() || !actor.isAlive()) continue;
            Vector3d other = Sable.HELPER.projectOutOfSubLevel(getWorld(), center(actor.getLocation()));
            if (origin.distanceSquared(other) < range * range) power = Math.max(power, actor.getTransmittedStrength());
        }
        return Math.clamp(power, 0, 15);
    }
    private static Vector3d center(BlockPos pos) { return new Vector3d(pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5); }
    @Override public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        CompoundTag data = new CompoundTag();
        data.put("first", first.getStack().saveOptional(registries)); data.put("second", second.getStack().saveOptional(registries));
        tag.put(key, data);
    }
    @Override public void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        if (registered) Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(getWorld(), this);
        CompoundTag data = tag.getCompound(key);
        first = Frequency.of(ItemStack.parseOptional(registries, data.getCompound("first")));
        second = Frequency.of(ItemStack.parseOptional(registries, data.getCompound("second")));
        if (registered) Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(getWorld(), this);
    }
}


