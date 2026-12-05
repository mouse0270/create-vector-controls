package dev.vectorcontrols;

import dev.eriksonn.aeronautics.index.AeroBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

@Mod(VectorPropellers.ID)
public final class VectorPropellers {
    public static final String ID = "vectorcontrols";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    public static final Supplier<VectorPropellerBlock> BLOCK = BLOCKS.register("andesite_propeller",
        () -> new VectorPropellerBlock(BlockBehaviour.Properties.ofFullCopy(AeroBlocks.ANDESITE_PROPELLER.get())));
    public static final Supplier<UnderwaterPropellerBlock> UNDERWATER_BLOCK = BLOCKS.register("underwater_propeller",
        () -> new UnderwaterPropellerBlock(BlockBehaviour.Properties.ofFullCopy(AeroBlocks.ANDESITE_PROPELLER.get())));
    public static final Supplier<BlockItem> UNDERWATER_ITEM = ITEMS.register("underwater_propeller", () -> new BlockItem(UNDERWATER_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> ITEM = ITEMS.register("andesite_propeller", () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    public static final Supplier<VectorPropellerBlock> WOODEN_BLOCK = BLOCKS.register("wooden_propeller",
        () -> new VectorPropellerBlock(BlockBehaviour.Properties.ofFullCopy(AeroBlocks.WOODEN_PROPELLER.get())));
    public static final Supplier<BlockItem> WOODEN_ITEM = ITEMS.register("wooden_propeller", () -> new BlockItem(WOODEN_BLOCK.get(), new Item.Properties()));
    public static final Supplier<VectorSmartPropellerBlock> SMART_BLOCK = BLOCKS.register("smart_propeller",
        () -> new VectorSmartPropellerBlock(BlockBehaviour.Properties.ofFullCopy(AeroBlocks.SMART_PROPELLER.get())));
    public static final Supplier<BlockItem> SMART_ITEM = ITEMS.register("smart_propeller", () -> new BlockItem(SMART_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockEntityType<VectorPropellerEntity>> ENTITY = ENTITIES.register("andesite_propeller",
        () -> BlockEntityType.Builder.of(VectorPropellerEntity::new, BLOCK.get(), WOODEN_BLOCK.get(), UNDERWATER_BLOCK.get()).build(null));
    public static final Supplier<BlockEntityType<VectorPropellerEntity>> SMART_ENTITY = ENTITIES.register("smart_propeller",
        () -> BlockEntityType.Builder.of(VectorPropellerEntity::new, SMART_BLOCK.get()).build(null));
    public static final Supplier<VectorBearingBlock> BEARING_BLOCK=BLOCKS.register("propeller_bearing",()->new VectorBearingBlock(BlockBehaviour.Properties.ofFullCopy(AeroBlocks.PROPELLER_BEARING.get()),false));
    public static final Supplier<VectorBearingBlock> GYRO_BEARING_BLOCK=BLOCKS.register("gyroscopic_propeller_bearing",()->new VectorBearingBlock(BlockBehaviour.Properties.ofFullCopy(AeroBlocks.GYROSCOPIC_PROPELLER_BEARING.get()),true));
    public static final Supplier<BlockItem> BEARING_ITEM=ITEMS.register("propeller_bearing",()->new BlockItem(BEARING_BLOCK.get(),new Item.Properties()));
    public static final Supplier<BlockItem> GYRO_BEARING_ITEM=ITEMS.register("gyroscopic_propeller_bearing",()->new BlockItem(GYRO_BEARING_BLOCK.get(),new Item.Properties()));
    public static final Supplier<BlockEntityType<VectorBearingEntity>> BEARING_ENTITY=ENTITIES.register("propeller_bearing",()->BlockEntityType.Builder.of(VectorBearingEntity::new,BEARING_BLOCK.get()).build(null));
    public static final Supplier<BlockEntityType<VectorBearingEntity>> GYRO_BEARING_ENTITY=ENTITIES.register("gyroscopic_propeller_bearing",()->BlockEntityType.Builder.of(VectorBearingEntity::new,GYRO_BEARING_BLOCK.get()).build(null));
    public static final ModConfigSpec CONFIG;
    public static final ModConfigSpec.DoubleValue MAX_ANGLE;
    public static final ModConfigSpec.DoubleValue SLEW;
    public static final ModConfigSpec.DoubleValue WATER_THRUST;
    public static final ModConfigSpec.BooleanValue WATER_PRESSURE;
    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        MAX_ANGLE = b.comment("Maximum tilt on a single steering axis; combined inputs follow Vector Thruster diagonal behavior.")
            .defineInRange("maxAngleDegrees", 30.0, 0.0, 60.0);
        SLEW = b.comment("Maximum steering movement in degrees per second.").defineInRange("degreesPerSecond", 120.0, 1.0, 3600.0);
        WATER_THRUST = b.comment("Multiplier of Aeronautics andesite thrust and flow. Deep Seas default is 3. Replaces underwaterThrust.").defineInRange("underwaterPowerMultiplier", 3.0, 0.0, 10000.0);
        WATER_PRESSURE = b.comment("Match Deep Seas Sable pressure scaling; disable for pressure-independent water thrust.").define("underwaterPressureScaling", true); CONFIG = b.build();
    }
    public VectorPropellers(IEventBus bus, ModContainer container) {
        // Keep pre-release development saves readable while writing only the new IDs.
        for(String name:java.util.List.of("andesite_propeller","wooden_propeller","smart_propeller","underwater_propeller","propeller_bearing","gyroscopic_propeller_bearing")){
            var oldId=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("vectorpropellers","vector_"+name);
            var newId=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ID,name);
            BLOCKS.addAlias(oldId,newId);ITEMS.addAlias(oldId,newId);
        }
        for(String name:java.util.List.of("andesite_propeller","smart_propeller","propeller_bearing","gyroscopic_propeller_bearing"))
            ENTITIES.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("vectorpropellers","vector_"+name),net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ID,name));
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus);
        var section=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ID,"vector_propellers");
        var simulatedTab=new dev.simulated_team.simulated.registrate.SimulatedRegistrate(section,ID);
        for(String name:java.util.List.of("andesite_propeller","wooden_propeller","smart_propeller","underwater_propeller","propeller_bearing","gyroscopic_propeller_bearing"))
            simulatedTab.addExtraItem(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ID,name));
        container.registerConfig(ModConfig.Type.SERVER, CONFIG, "vectorpropellers-server.toml");
        bus.addListener(ControllerPairing::register);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) { event.accept(ITEM.get()); event.accept(WOODEN_ITEM.get()); event.accept(SMART_ITEM.get()); event.accept(UNDERWATER_ITEM.get()); event.accept(BEARING_ITEM.get()); event.accept(GYRO_BEARING_ITEM.get()); }
        });
    }
}









