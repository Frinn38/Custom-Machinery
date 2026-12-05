package fr.frinn.custommachinery.common.integration.kubejs.requirements;

import fr.frinn.custommachinery.api.integration.kubejs.RecipeJSBuilder;
import fr.frinn.custommachinery.common.requirement.StructureRequirement;
import fr.frinn.custommachinery.common.requirement.StructureRequirement.Action;
import fr.frinn.custommachinery.common.util.BlockIngredient;
import fr.frinn.custommachinery.common.util.BlockStructure;

import java.util.List;
import java.util.Map;

public interface StructureRequirementJS extends RecipeJSBuilder {

    default RecipeJSBuilder destroyStructure(List<List<String>> pattern, Map<Character, List<BlockIngredient>> keys) {
        return requireStructure(pattern, keys, Action.DESTROY);
    }

    default RecipeJSBuilder breakStructure(List<List<String>> pattern, Map<Character, List<BlockIngredient>> keys) {
        return requireStructure(pattern, keys, Action.BREAK);
    }

    default RecipeJSBuilder requireStructure(List<List<String>> pattern, Map<Character, List<BlockIngredient>> keys) {
        return requireStructure(pattern, keys, Action.CHECK);
    }

    default RecipeJSBuilder placeStructure(List<List<String>> pattern, Map<Character, List<BlockIngredient>> keys, boolean drops) {
        return requireStructure(pattern, keys, drops ? Action.PLACE_BREAK : Action.PLACE_DESTROY);
    }

    default RecipeJSBuilder requireStructure(List<List<String>> pattern, Map<Character, List<BlockIngredient>> keys, Action action) {
        try {
            return addRequirement(new StructureRequirement(BlockStructure.makeStructure(pattern, keys), action));
        } catch (IllegalStateException e) {
            return error("Error while creating structure requirement: {}\nPattern: {}\nKeys: {}", e.getMessage(), pattern, keys);
        }
    }
}
