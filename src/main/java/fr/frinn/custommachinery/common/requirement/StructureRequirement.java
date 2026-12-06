package fr.frinn.custommachinery.common.requirement;

import fr.frinn.custommachinery.api.codec.NamedCodec;
import fr.frinn.custommachinery.api.component.MachineComponentType;
import fr.frinn.custommachinery.api.crafting.CraftingResult;
import fr.frinn.custommachinery.api.crafting.ICraftingContext;
import fr.frinn.custommachinery.api.crafting.IRequirementList;
import fr.frinn.custommachinery.api.integration.jei.IDisplayInfo;
import fr.frinn.custommachinery.api.integration.jei.IDisplayInfo.DisplayInfoContext;
import fr.frinn.custommachinery.api.integration.jei.IDisplayInfo.TooltipPredicate;
import fr.frinn.custommachinery.api.requirement.IRequirement;
import fr.frinn.custommachinery.api.requirement.RequirementIOMode;
import fr.frinn.custommachinery.api.requirement.RequirementType;
import fr.frinn.custommachinery.client.render.CustomMachineRenderer;
import fr.frinn.custommachinery.common.component.StructureMachineComponent;
import fr.frinn.custommachinery.common.init.CMRegistration;
import fr.frinn.custommachinery.common.network.CPlaceStructurePacket;
import fr.frinn.custommachinery.common.util.BlockIngredient;
import fr.frinn.custommachinery.common.util.BlockStructure;
import fr.frinn.custommachinery.common.util.Utils;
import fr.frinn.custommachinery.common.util.tooltip.StructureTooltipComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

public record StructureRequirement(BlockStructure structure, Action action) implements IRequirement<StructureMachineComponent> {

    public static final NamedCodec<StructureRequirement> CODEC = NamedCodec.record(structureRequirementInstance ->
            structureRequirementInstance.group(
                    BlockStructure.CODEC.forGetter(requirement -> requirement.structure),
                    NamedCodec.enumCodec(Action.class).optionalFieldOf("action", Action.CHECK).forGetter(requirement -> requirement.action)
            ).apply(structureRequirementInstance, StructureRequirement::new), "Structure requirement"
    );

    @Override
    public RequirementType<StructureRequirement> getType() {
        return CMRegistration.STRUCTURE_REQUIREMENT.get();
    }

    @Override
    public MachineComponentType<StructureMachineComponent> getComponentType() {
        return CMRegistration.STRUCTURE_MACHINE_COMPONENT.get();
    }

    @Override
    public RequirementIOMode getMode() {
        return RequirementIOMode.INPUT;
    }

    @Override
    public boolean test(StructureMachineComponent component, ICraftingContext context) {
        return switch(this.action) {
            case CHECK, DESTROY, BREAK -> component.checkStructure(this.structure);
            default -> true;
        };
    }

    @Override
    public void gatherRequirements(IRequirementList<StructureMachineComponent> list) {
        if(this.action == Action.CHECK)
            list.worldCondition(this::check);
        else
            list.processDelayed(1.0D, this::process);
    }

    public CraftingResult process(StructureMachineComponent component, ICraftingContext context) {
        switch(this.action) {
            case BREAK -> component.destroyStructure(this.structure, true);
            case DESTROY -> component.destroyStructure(this.structure, false);
            case PLACE_BREAK -> component.placeStructure(this.structure, true);
            case PLACE_DESTROY -> component.placeStructure(this.structure, false);
        }
        return CraftingResult.success();
    }

    public CraftingResult check(StructureMachineComponent component, ICraftingContext context) {
        if(component.checkStructure(this.structure))
            return CraftingResult.success();
        else return CraftingResult.error(Component.translatable("custommachinery.requirements.structure.error"));
    }

    @Override
    public void getDefaultDisplayInfo(IDisplayInfo info, DisplayInfoContext context) {
        info.addTooltip(Component.translatable("custommachinery.requirements.structure.info"));
        info.addTooltip(Component.translatable("custommachinery.requirements.structure.click"));
        info.addTooltipComponent(new StructureTooltipComponent(context.machine(), this.structure));

        Map<List<BlockIngredient>, Integer> map = new HashMap<>();
        this.structure.keys().forEach((key, ingredients) -> {
            long amount = this.structure.pattern().stream().flatMap(List::stream).flatMap(s -> s.chars().mapToObj(i -> (char)i)).filter(c -> c == key).count();
            List<BlockIngredient> similarIngredients = map.keySet().stream()
                    .filter(list -> list.stream().allMatch(ingredient -> ingredients.stream().anyMatch(ingredient2 -> ingredient2.sameBlock(ingredient))))
                    .findFirst()
                    .orElse(null);
            if(similarIngredients == null)
                map.put(ingredients, (int)amount);
            else
                map.put(similarIngredients, map.get(similarIngredients) + (int)amount);
        });
        map.forEach((ingredients, amount) -> {
            if(!ingredients.isEmpty() && amount > 0) {
                Component block = Component.translatable("custommachinery.requirements.structure.list", amount, Utils.blockIngredientName(ingredients).withStyle(ChatFormatting.GOLD));
                info.addTooltip(Component.literal("✓").withStyle(ChatFormatting.GREEN).append(block), ((player, advancedTooltips) -> hasBlockItem(player, ingredients, amount)));
                info.addTooltip(Component.literal(" ").append(block), ((player, advancedTooltips) -> !hasBlockItem(player, ingredients, amount)));
            }
        });

        switch(this.action) {
            case BREAK -> info.addTooltip(Component.translatable("custommachinery.requirements.structure.break").withStyle(ChatFormatting.DARK_RED));
            case DESTROY -> info.addTooltip(Component.translatable("custommachinery.requirements.structure.destroy").withStyle(ChatFormatting.DARK_RED));
            case PLACE_BREAK, PLACE_DESTROY -> info.addTooltip(Component.translatable("custommachinery.requirements.structure.place").withStyle(ChatFormatting.DARK_RED));
        }
        info.addTooltip(Component.translatable("custommachinery.requirements.structure.creative").withStyle(ChatFormatting.DARK_PURPLE), TooltipPredicate.CREATIVE);
        info.addTooltip(Component.translatable("custommachinery.requirements.structure.creative2").withStyle(ChatFormatting.DARK_PURPLE), TooltipPredicate.CREATIVE);
        info.setClickAction(inputWithModifiers -> {
            if(inputWithModifiers.hasShiftDown())
                ClientPacketDistributor.sendToServer(new CPlaceStructurePacket(context.machine().getId(), this.structure));
            else
                CustomMachineRenderer.addRenderBlock(context.machine().getId(), this.structure::getBlocks);
        });
        info.setItemIcon(Items.STRUCTURE_BLOCK);
    }

    public enum Action {
        CHECK,
        DESTROY,
        BREAK,
        PLACE_BREAK,
        PLACE_DESTROY
    }

    private boolean hasBlockItem(Player player, List<BlockIngredient> block, long amount) {
        return StreamSupport.stream(player.getInventory().spliterator(), false)
                .filter(stack -> stack.getItem() instanceof BlockItem && block.stream().anyMatch(blockIngredient -> blockIngredient.test(((BlockItem)stack.getItem()).getBlock())))
                .mapToLong(ItemStack::getCount)
                .sum() >= amount;
    }
}