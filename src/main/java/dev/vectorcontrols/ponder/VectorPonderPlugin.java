package dev.vectorcontrols.ponder;

import dev.vectorcontrols.VectorPropellers;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/** Client-only registration; no dependency on Propulsion or Deep Seas. */
public final class VectorPonderPlugin implements PonderPlugin {
    public void registerSharedText(net.createmod.ponder.api.registration.SharedTextRegistrationHelper helper){
        helper.registerSharedText("gyro.intro","This is Aeronautics' helicopter, fitted with a Vector Gyroscopic Propeller Bearing. Shaft rotation still powers its player-built rotor.");
        helper.registerSharedText("gyro.level","The craft banks 10 degrees. With no steering input, the gyro keeps the rotor upright by compensating for the bank.");
        helper.registerSharedText("gyro.steer","Hold Left on a paired Link Controller. Wireless steering adds a deliberate tilt to the gyro-corrected direction.");
        helper.registerSharedText("gyro.invert","Select Inverted while holding the same Left input. Steering reverses; automatic leveling still works.");
        helper.registerSharedText("gyro.release","Release the controller. The rotor returns upright while the craft remains banked.");
        helper.registerSharedText("gyro.limit","Automatic correction is limited to 12 degrees. At a 25-degree bank, the rotor still leans about 13 degrees: this is not an unlimited stabilizer.");
        helper.registerSharedText("gyro.lock","Direct redstone power disables automatic leveling. The rotor follows the craft; wireless steering remains a separate control.");
        helper.registerSharedText("gyro.restore","Remove direct redstone power to restore leveling. The gyro supplies automatic correction; the controller adds your steering.");
        helper.registerSharedText("analog.diagonal","Raise Up and Left together. Their signals combine, aiming the propeller diagonally up-left.");
        helper.registerSharedText("analog.diagonal_inverted","Keep both levers raised and select Inverted. The same Up + Left input now aims down-right.");
        helper.registerSharedText("analog.layout","Each lever powers the Redstone Link beside it. Match both frequency items to the corresponding propeller channel.");
        helper.registerSharedText("analog.low","Up signal: 5 of 15. A low redstone strength gives a small steering angle.");
        helper.registerSharedText("analog.medium","Up signal: 10 of 15. Raising the lever tilts the propeller farther while shaft speed stays unchanged.");
        helper.registerSharedText("analog.full","Up signal: 15 of 15. The propeller reaches its configured maximum tilt on this axis.");
        helper.registerSharedText("analog.opposite","Lower Up and raise Down to steer the opposite way. Watch the levers and the head move together.");
        helper.registerSharedText("analog.horizontal","The other two channels steer Left and Right in the same way.");
        helper.registerSharedText("analog.cancel","Equal Left and Right signals cancel. The head centers even though both links are powered.");
        helper.registerSharedText("analog.release","Return every lever to zero to center the propeller. A paired Link Controller is an alternative wireless input.");
        helper.registerSharedText("pair.intro","Shaft rotation powers thrust. Wireless redstone steers the head. These controls work on every Vector propeller and bearing.");
        helper.registerSharedText("pair.blue","Choose a channel using its hover label. Right-click the blue frequency slot with an item.");
        helper.registerSharedText("pair.red","Set the red slot too. Both slots may use the same item; together, they identify this steering channel.");
        helper.registerSharedText("pair.click","Hold a Link Controller and right-click either slot. Do not crouch: crouching opens the controller configuration instead.");
        helper.registerSharedText("pair.key","While pairing, press the controller key you want to assign. Both frequency items are copied to that key.");
        helper.registerSharedText("pair.use","Use the controller and hold the assigned key to steer. Release it and the propeller returns to center.");
        helper.registerSharedText("pair.repeat","Repeat for Left, Right, Down and Up with different item pairs. The same controller can steer multiple propellers with matching pairs.");
        helper.registerSharedText("invert.normal","With Normal controls, an Up signal tilts the head up. This example keeps the shaft turning throughout.");
        helper.registerSharedText("invert.hold","Aim at the center of the propeller head. Hold right-click to open Steering Controls.");
        helper.registerSharedText("invert.select","Select Inverted. The same Up signal now aims down; Down now aims up.");
        helper.registerSharedText("invert.left_normal","Normal: a Left signal aims left. The inversion setting applies to both steering axes.");
        helper.registerSharedText("invert.left_inverted","Inverted: that same Left signal aims right. Right now aims left.");
        helper.registerSharedText("invert.scope","Inversion keeps your frequencies and shaft rotation unchanged. On bearings, hold on the front hub; a short click still operates the bearing.");
        helper.registerSharedText("finish.intro","Underwater propellers have two cosmetic finishes. Apply a material to the housing, away from the frequency plates.");
        helper.registerSharedText("finish.andesite","Right-click the housing with Andesite Alloy to use the gray andesite finish. The alloy is not consumed.");
        helper.registerSharedText("finish.brass","Apply a Brass Ingot to restore the brass finish. Thrust, stress, shaft speed and steering stay the same.");
        helper.registerSharedText("finish.plates","Frequency plates still assign frequency items. Click the housing away from the plates when changing the finish.");
        helper.registerSharedText("finish.group","On a 2x2 assembly, apply the material to any housing corner. One click changes the entire assembly.");
        helper.registerSharedText("finish.group_andesite","Andesite Alloy changes all four housings and both rotor layers together. Frequencies and inversion are preserved.");
        helper.registerSharedText("finish.group_brass","A Brass Ingot changes the whole assembly back. Both materials are reusable, and the finish is retained when saving or breaking the blocks.");
        helper.registerSharedText("water.square","Place four Vector Underwater Propellers in a flat 2x2 square. All must face the same way and have matching blade reversal settings.");
        helper.registerSharedText("water.merge","They merge automatically into one larger, two-layer rotor. No glue or extra assembly tool is needed to form the propeller.");
        helper.registerSharedText("water.shafts","Connect a shaft to any one rear input. One connection powers the whole assembly.");
        helper.registerSharedText("water.drive","One powered input drives the whole rotor. The assembly consumes the stress of four propellers.");
        helper.registerSharedText("water.controls","The merged housing has one shared frequency pair per outer side. Controller pairing works as before; hold on the shared front hub to invert steering.");
        helper.registerSharedText("water.wet","Submerge the blades to produce underwater thrust. Partly exposed blades produce less thrust; dry blades produce none.");
        helper.registerSharedText("water.split","Removing a member splits the assembly. Only the propeller connected to the shaft keeps spinning.");
    }
    public String getModId(){return VectorPropellers.ID;}
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper){
        for(String block:new String[]{"andesite_propeller","wooden_propeller","smart_propeller","underwater_propeller","propeller_bearing","gyroscopic_propeller_bearing"}){
            var id=ResourceLocation.fromNamespaceAndPath(VectorPropellers.ID,block);
            helper.addStoryBoard(id,"workbench",(scene,util)->VectorScenes.pairing(scene,util,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id)));
            helper.addStoryBoard(id,"workbench",(scene,util)->VectorScenes.analog(scene,util,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id)));
            helper.addStoryBoard(id,"workbench",(scene,util)->VectorScenes.inversion(scene,util,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id)));
        }
        helper.addStoryBoard(ResourceLocation.fromNamespaceAndPath(VectorPropellers.ID,"gyroscopic_propeller_bearing"),ResourceLocation.fromNamespaceAndPath("aeronautics","gyroscopic_propeller_bearing/helicopter"),GyroScenes::stabilize);
        helper.addStoryBoard(ResourceLocation.fromNamespaceAndPath(VectorPropellers.ID,"underwater_propeller"),"underwater",VectorScenes::underwater);
        helper.addStoryBoard(ResourceLocation.fromNamespaceAndPath(VectorPropellers.ID,"underwater_propeller"),"underwater",VectorScenes::finishes);
    }
}




