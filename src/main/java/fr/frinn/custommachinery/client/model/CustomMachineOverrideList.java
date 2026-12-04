package fr.frinn.custommachinery.client.model;

import fr.frinn.custommachinery.CustomMachinery;
import fr.frinn.custommachinery.api.machine.MachineStatus;
import fr.frinn.custommachinery.common.init.CustomMachineItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public class CustomMachineOverrideList extends ItemOverrides {

    @Nullable
    @Override
    public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel world, @Nullable LivingEntity livingEntity, int seed) {
        return CustomMachineItem.getMachine(stack).map(machine -> CustomMachineBakedModel.getMachineItemModel(machine.getAppearance(MachineStatus.IDLE), CustomMachinery.rl("default/custom_machine_default"))).orElse(model);
    }
}
