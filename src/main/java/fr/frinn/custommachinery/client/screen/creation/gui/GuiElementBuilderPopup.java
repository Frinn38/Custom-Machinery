package fr.frinn.custommachinery.client.screen.creation.gui;

import fr.frinn.custommachinery.api.component.IMachineComponentTemplate;
import fr.frinn.custommachinery.api.guielement.IGuiElement;
import fr.frinn.custommachinery.client.screen.BaseScreen;
import fr.frinn.custommachinery.client.screen.creation.MachineEditScreen;
import fr.frinn.custommachinery.client.screen.popup.PopupScreen;
import fr.frinn.custommachinery.client.screen.widget.SuggestedEditBox;
import fr.frinn.custommachinery.common.guielement.ProgressBarGuiElement.Orientation;
import fr.frinn.custommachinery.impl.util.TextureInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.GridLayout.RowHelper;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Function;

public abstract class GuiElementBuilderPopup<E extends IGuiElement> extends PopupScreen {

    public final MutableProperties properties;
    @Nullable
    public final E baseElement;
    private final Consumer<E> onFinish;

    private Button confirm;

    public GuiElementBuilderPopup(BaseScreen parent, MutableProperties properties, @Nullable E from, Consumer<E> onFinish) {
        super(parent, 256, 196);
        this.properties = properties;
        this.baseElement = from;
        this.onFinish = onFinish;
    }

    public abstract E makeElement();

    public abstract void addWidgets(PropertiesListBuilder builder);

    //Empty for allowing creation, error message for denying
    public Component canCreate() {
        return Component.empty();
    }

    private void save() {
        this.onFinish.accept(this.makeElement());
        this.parent.closePopup(this);
    }

    @Override
    protected void init() {
        super.init();
        GridLayout layout = new GridLayout(this.x, this.y);
        layout.defaultCellSetting().paddingTop(5).paddingHorizontal(10);
        RowHelper row = layout.createRowHelper(2);
        LayoutSettings center = row.newCellSettings().alignHorizontallyCenter();

        PropertiesListBuilder builder = new PropertiesListBuilder(Component.translatable("custommachinery.gui.creation.gui.edit"), this.xSize - 20, row);
        this.addWidgets(builder);
        this.confirm = row.addChild(Button.builder(Component.translatable("custommachinery.gui.popup.confirm").withStyle(ChatFormatting.GREEN), button -> this.save()).size(50, 20).build(), center);
        row.addChild(Button.builder(Component.translatable("custommachinery.gui.popup.cancel").withStyle(ChatFormatting.RED), button -> this.parent.closePopup(this)).size(50, 20).build(), center);

        layout.arrangeElements();
        this.ySize = layout.getHeight() + 10;
        layout.visitWidgets(this::addRenderableWidget);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
        Component canCreate = this.canCreate();
        if(canCreate.getString().isEmpty())
            this.confirm.active = true;
        else {
            this.confirm.active = false;
            if(this.confirm.isHovered())
                graphics.setTooltipForNextFrame(this.font, canCreate, mouseX, mouseY);
        }
    }

    public class PropertiesListBuilder {

        private final Font font = GuiElementBuilderPopup.this.font;
        private final RowHelper row;

        private PropertiesListBuilder(Component title, int width, RowHelper row) {
            this.row = row;
            //Just for ensuring width of the grid
            row.addChild(new StringWidget(width, 0, Component.empty(), this.font), 2);
            row.addChild(new StringWidget(title, this.font), 2, row.newCellSettings().alignHorizontallyCenter());
        }

        public <W extends AbstractWidget> W addProperty(Component name, W widget) {
            return this.addProperty(name, widget, this.row.newCellSettings().alignHorizontallyLeft().alignVerticallyMiddle());
        }

        public <W extends AbstractWidget> W addProperty(Component name, W widget, LayoutSettings settings) {
            this.row.addChild(new StringWidget(name, this.font), this.row.newCellSettings().alignHorizontallyLeft().alignVerticallyMiddle());
            this.row.addChild(widget, settings);
            return widget;
        }

        public void addDefaultTexture(Consumer<TextureInfo> responder, @Nullable TextureInfo baseTexture) {
            this.addTexture(Component.translatable("custommachinery.gui.creation.gui.texture"), responder, baseTexture);
        }

        public void addHoveredTexture(Consumer<TextureInfo> responder, @Nullable TextureInfo baseTexture) {
            this.addTexture(Component.translatable("custommachinery.gui.creation.gui.texture_hovered"), responder, baseTexture);
        }

        public void addEmptyTexture(Consumer<TextureInfo> responder, @Nullable TextureInfo baseTexture) {
            this.addTexture(Component.translatable("custommachinery.gui.creation.gui.empty"), responder, baseTexture);
        }

        public void addFilledTexture(Consumer<TextureInfo> responder, @Nullable TextureInfo baseTexture) {
            this.addTexture(Component.translatable("custommachinery.gui.creation.gui.filled"), responder, baseTexture);
        }

        public void addToggleTexture(Consumer<TextureInfo> responder, @Nullable TextureInfo baseTexture) {
            this.addTexture(Component.translatable("custommachinery.gui.creation.gui.button.texture_toggle"), responder, baseTexture);
        }

        public void addToggleHoveredTexture(Consumer<TextureInfo> responder, @Nullable TextureInfo baseTexture) {
            this.addTexture(Component.translatable("custommachinery.gui.creation.gui.button.texture_toggle_hovered"), responder, baseTexture);
        }

        public void addTexture(Component name, Consumer<TextureInfo> responder, @Nullable TextureInfo baseTexture) {
            SuggestedEditBox texture = new SuggestedEditBox(this.font, 0, 0, 100, 20, name, 5);
            texture.setMaxLength(Integer.MAX_VALUE);
            texture.setResponder(s -> {
                int u = baseTexture == null ? 0 : baseTexture.u();
                int v = baseTexture == null ? 0 : baseTexture.v();
                if(s.isBlank() && baseTexture != null)
                    responder.accept(baseTexture);
                Identifier id = Identifier.tryParse(s);
                if(id != null)
                    responder.accept(new TextureInfo(id, u, v));
            });
            texture.setValue(baseTexture == null ? "" : baseTexture.texture().toString());
            texture.hideSuggestions();
            texture.addSuggestions(Minecraft.getInstance().getResourceManager().listResources("textures", id -> true).keySet().stream().map(Identifier::toString).toList());
            texture.setFilter(s -> Identifier.tryParse(s) != null);
            this.addProperty(name, texture);
        }

        public void addPriority() {
            EditBox priority = new EditBox(this.font, 0, 0, 100, 20, Component.translatable("custommachinery.gui.creation.gui.priority"));
            priority.setResponder(value -> GuiElementBuilderPopup.this.properties.setPriority(Integer.parseInt(value)));
            priority.setFilter(value -> {
                try {
                    Integer.parseInt(value);
                    return true;
                } catch (NumberFormatException ignored) {
                    return false;
                }
            });
            priority.setValue("" + GuiElementBuilderPopup.this.properties.getPriority());
            this.addProperty(Component.translatable("custommachinery.gui.creation.gui.priority"), priority);
        }

        public void addId() {
            SuggestedEditBox id = new SuggestedEditBox(this.font, 0, 0, 100, 20, Component.translatable("custommachinery.gui.creation.gui.id"), 5);
            id.setResponder(GuiElementBuilderPopup.this.properties::setId);
            id.setValue(GuiElementBuilderPopup.this.properties.getId());
            if(GuiElementBuilderPopup.this.parent instanceof MachineEditScreen editScreen)
                id.addSuggestions(editScreen.getBuilder().getComponents().stream().map(IMachineComponentTemplate::getId).filter(s -> !s.isEmpty()).toList());
            this.addProperty(Component.translatable("custommachinery.gui.creation.gui.id"), id);
        }

        public Checkbox addCheckBox(Component name, boolean selected) {
            Checkbox checkbox = Checkbox.builder(Component.empty(), this.font).selected(selected).build();
            this.addProperty(name, checkbox);
            return checkbox;
        }

        @SafeVarargs
        public final <T> CycleButton<T> addCycle(Component name, Function<T, Component> valueStringifier, T defaultValue, T... values) {
            CycleButton<T> cycle = CycleButton.builder(valueStringifier, defaultValue).withValues(values).displayOnlyValue().create(0, 0, 100, 20, name);
            this.addProperty(name, cycle);
            return cycle;
        }

        public CycleButton<Orientation> addOrientation(Orientation defaultValue) {
            return this.addCycle(Component.translatable("custommachinery.gui.creation.gui.bar.orientation"), orientation -> Component.literal(orientation.name()), defaultValue, Orientation.values());
        }
    }
}
