package dev.vectorcontrols;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.minecraft.core.Direction;
/** Common frequency-slot contract for standalone propellers and assembled bearings. */
public interface SteeringHost {
    Direction getBlockDirection();
    SteeringReceiver[] steeringReceivers();
    SmartBlockEntity steeringEntity();
}
