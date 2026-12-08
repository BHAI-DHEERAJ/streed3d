/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.gui.components;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.aoba.managers.rotation.goals.EasingFunction;
import net.aoba.settings.types.*;
import net.aoba.Aoba;
import net.aoba.event.events.MouseClickEvent;
import net.aoba.gui.GuiManager;
import net.aoba.gui.UIElement;
import net.aoba.gui.UIProperty;
import net.aoba.gui.colors.Colors;
import net.aoba.gui.colors.Color;
import net.aoba.managers.SettingManager;
import net.aoba.gui.types.Rectangle;
import net.aoba.gui.navigation.CloseableWindow;
import net.aoba.gui.types.BindingMode;
import net.aoba.gui.types.GridDefinition;
import net.aoba.gui.types.SizeToContent;
import net.aoba.gui.types.Thickness;
import net.aoba.gui.types.VerticalAlignment;
import net.aoba.gui.types.GridDefinition.RelativeUnit;
import net.aoba.module.AntiCheat;
import net.aoba.module.Module;
import net.aoba.rendering.shaders.Shader;
import net.aoba.rendering.utils.PolygonBank;
import net.aoba.settings.Setting;
import net.aoba.utils.input.CursorStyle;
import net.aoba.utils.types.MouseAction;
import net.aoba.utils.types.MouseButton;

public class ModuleComponent extends Component {
	private static final Shader DEFAULT_SHADER = Shader.solid(Colors.Transparent);
    private static final Shader ORANGE = Shader.solid(new Color(210, 210, 210));
    private static final Shader DIM = Shader.solid(new Color(210, 210, 210));
    private static final Shader HOVER = Shader.solid(new Color(255, 255, 255, 25));
    private static final Shader ACTIVE = Shader.solid(new Color(170, 170, 170, 160));
    private RectangleSetting savedSettingsPosition;
    private BooleanSetting savedSettingsOpen;
	private static final Map<Module, CloseableWindow> openSettingsWindows = new HashMap<>();

	private final StringComponent nameComponent;
	private final RectangleComponent toggleRectangleComponent;
	private final PolygonComponent gearComponent;
	private final Consumer<Boolean> stateListener = this::moduleStateChanged;
	private final Consumer<AntiCheat> antiCheatListener = _ -> updateStyling();

	public static final UIProperty<Module> ModuleProperty = new UIProperty<>("Module", null, false, false, ModuleComponent::onModulePropertyChanged);
	
	private static void onModulePropertyChanged(UIElement sender, Module oldValue, Module newValue) {
		if(sender instanceof ModuleComponent moduleComponent) {
			moduleComponent.onModuleChanged(oldValue, newValue);
			if (newValue == null) {
				moduleComponent.setProperty(UIElement.ToolTipProperty, null);
				moduleComponent.nameComponent.setProperty(StringComponent.TextProperty, "");
				moduleComponent.gearComponent.setProperty(UIElement.IsVisibleProperty, false);
				moduleComponent.updateStyling();
				return;
			}
			moduleComponent.setProperty(UIElement.ToolTipProperty, newValue.getDescription());
			moduleComponent.nameComponent.setProperty(StringComponent.TextProperty, newValue.getName());
			moduleComponent.gearComponent.setProperty(UIElement.IsVisibleProperty, newValue.hasSettings());
			moduleComponent.updateStyling();
		}
	}
	
	private void onModuleChanged(Module oldValue, Module newValue) {
		if(oldValue != null)
			oldValue.state.removeOnUpdate(stateListener);

        if (newValue != null) {
            newValue.state.addOnUpdate(stateListener);
            if (savedSettingsPosition == null) {
                savedSettingsPosition = RectangleSetting.builder().id("classic_settings_" + newValue.getName().toLowerCase(java.util.Locale.ROOT) + "_position")
                        .displayName(newValue.getName() + " Settings Position")
                        .defaultValue(new Rectangle(-1, -1, 270, 320)).build();
                SettingManager.registerGlobalSetting(savedSettingsPosition);
                savedSettingsOpen = BooleanSetting.builder().id("classic_settings_" + newValue.getName().toLowerCase(java.util.Locale.ROOT) + "_open")
                        .displayName(newValue.getName() + " Settings Open").defaultValue(false).build();
                SettingManager.registerGlobalSetting(savedSettingsOpen);
            }
        }
	}
	
	private void moduleStateChanged(Boolean state) {
		updateStyling();
	}

	public ModuleComponent() {
		setProperty(UIElement.CursorProperty, CursorStyle.Click);
		setProperty(UIElement.BorderProperty, Shader.solid(Colors.Transparent));
		setProperty(UIElement.BorderThicknessProperty, 0f);
		
		toggleRectangleComponent = new RectangleComponent();
		toggleRectangleComponent.setProperty(UIElement.PaddingProperty, new Thickness(3f, 1f));
		toggleRectangleComponent.unbindProperty(UIElement.CornerRadiusProperty);
        toggleRectangleComponent.setProperty(UIElement.CornerRadiusProperty, 0f);
		GridComponent grid = new GridComponent();
		grid.addColumnDefinition(new GridDefinition(1f, RelativeUnit.Relative));
		grid.addColumnDefinition(new GridDefinition(RelativeUnit.Auto));
		grid.setProperty(UIElement.MarginProperty, null);
		
		nameComponent = new StringComponent();
        nameComponent.setProperty(StringComponent.FontSizeProperty, 9f);
		nameComponent.setProperty(UIElement.VerticalAlignmentProperty, VerticalAlignment.Center);
		nameComponent.setProperty(UIElement.IsHitTestVisibleProperty, true);
		nameComponent.setOnClicked(this::onModuleTextClicked);

		grid.addChild(nameComponent);
		gearComponent = new PolygonComponent(PolygonBank.GEAR);
		gearComponent.setProperty(UIElement.WidthProperty, 11f);
        gearComponent.setProperty(UIElement.ForegroundProperty, ORANGE);
		gearComponent.setProperty(UIElement.HeightProperty, 11f);
		gearComponent.setProperty(UIElement.VerticalAlignmentProperty, VerticalAlignment.Center);
		gearComponent.setOnClicked(this::onGearClicked);
		grid.addChild(gearComponent);

		toggleRectangleComponent.setContent(grid);
		setContent(toggleRectangleComponent);
		updateStyling();

		AOBA.moduleManager.antiCheat.addOnUpdate(antiCheatListener);
	}

	@Override
	public void dispose() {
		Module module = getProperty(ModuleProperty);
		if (module != null)
			module.state.removeOnUpdate(stateListener);
		AOBA.moduleManager.antiCheat.removeOnUpdate(antiCheatListener);
		super.dispose();
	}
	
	@Override
	public void onMouseClick(MouseClickEvent event) {
		// Filtered rows must not forward clicks to their still-visible children.
		if (getProperty(UIElement.IsVisibleProperty))
			super.onMouseClick(event);
	}

	private void onModuleTextClicked(MouseClickEvent e) {
		if (e.button == MouseButton.RIGHT && e.action == MouseAction.DOWN) {
			openSettings(e);
			return;
		}
		if (e.button == MouseButton.LEFT && e.action == MouseAction.DOWN) {
			Module module = getProperty(ModuleComponent.ModuleProperty);
			
			if(module == null)
				return;
			
			if (!module.isDetectable(AOBA.moduleManager.antiCheat.getValue())) {
				module.toggle();
			}
			e.cancel();
		}
	}

	private void onGearClicked(MouseClickEvent e) {
		if (e.button == MouseButton.LEFT && e.action == MouseAction.DOWN)
			openSettings(e);
	}

    /** Restore windows that were open at shutdown after global settings load. */
    public void restoreSettingsWindow() {
        Module module = getProperty(ModuleProperty);
        if (module != null && savedSettingsOpen != null && savedSettingsOpen.getValue() && !openSettingsWindows.containsKey(module))
            openSettings(new MouseClickEvent(0, 0, MouseButton.LEFT, MouseAction.DOWN, 0));
    }

	private void openSettings(MouseClickEvent e) {
		{
			Module module = getProperty(ModuleComponent.ModuleProperty);
			if (module == null)
				return;

			CloseableWindow existing = openSettingsWindows.get(module);
			if (existing != null) {
                existing.close();
				e.cancel();
				return;
			}

			float actualX = actualSize.x();
			float actualY = actualSize.y();
			float actualWidth = actualSize.width();

			float screenWidth = MC.getWindow().getScreenWidth();
			float screenHeight = MC.getWindow().getScreenHeight();
			float settingsX = Math.max(0f, Math.min(actualX + actualWidth + 1, screenWidth - 270f));
			float settingsY = Math.max(0f, Math.min(actualY, screenHeight - 320f));
            CloseableWindow settingsTab = new CloseableWindow("classic_settings_window_" + module.getName(), settingsX, settingsY);
            SettingManager.unregisterGlobalSetting(settingsTab.position);
            if (savedSettingsPosition.getX() < 0 || savedSettingsPosition.getY() < 0)
                savedSettingsPosition.setSize(new Rectangle(settingsX, settingsY, 270, Math.min(320, screenHeight)));
            settingsTab.position = savedSettingsPosition;
            Consumer<Rectangle> positionListener = ignored -> settingsTab.invalidateMeasure();
            savedSettingsPosition.addOnUpdate(positionListener);
            settingsTab.setProperty(UIElement.MinWidthProperty, 180f);
            settingsTab.setProperty(UIElement.MinHeightProperty, 60f);
			StackPanelComponent stackPanel = new StackPanelComponent();
			stackPanel.setProperty(UIElement.MarginProperty, new Thickness(2f));
			stackPanel.setSpacing(3f);
			StringComponent titleComponent = new StringComponent(module.getName() + " Settings");
			titleComponent.setProperty(UIElement.IsHitTestVisibleProperty, false);
            titleComponent.setProperty(StringComponent.FontSizeProperty, 11f);
            titleComponent.setProperty(UIElement.ForegroundProperty, ORANGE);
			stackPanel.addChild(titleComponent);

			stackPanel.addChild(new SeparatorComponent());

			for (Setting<?> setting : module.getSettings()) {
				if (setting == module.state)
					continue;

				UIElement c;
				if (setting instanceof FloatSetting floatSetting) {
					SliderComponent slider = new SliderComponent();
					slider.setProperty(SliderComponent.MinimumProperty, floatSetting.min_value);
					slider.setProperty(SliderComponent.MaximumProperty, floatSetting.max_value);
					slider.setProperty(SliderComponent.StepProperty, floatSetting.step);
					slider.bindProperty(SliderComponent.ValueProperty, setting, BindingMode.TwoWay);
					slider.setProperty(SliderComponent.HeaderProperty, setting.displayName);
					c = slider;
                } else if (setting instanceof IntegerSetting integerSetting) {
                    SliderComponent slider = new SliderComponent();
                    slider.setProperty(SliderComponent.MinimumProperty, (float) integerSetting.min_value);
                    slider.setProperty(SliderComponent.MaximumProperty, (float) integerSetting.max_value);
                    slider.setProperty(SliderComponent.StepProperty, (float) integerSetting.step);
                    slider.setProperty(SliderComponent.ValueProperty, integerSetting.getValue().floatValue());
                    slider.setProperty(SliderComponent.HeaderProperty, setting.displayName);
                    slider.setOnValueChanged(v -> integerSetting.setValue(Math.round(v)));
                    c = slider;
                } else if (setting instanceof StringSetting) {
                    StackPanelComponent textStack = new StackPanelComponent();
                    textStack.addChild(new StringComponent(setting.displayName));
                    TextBoxComponent input = new TextBoxComponent();
                    input.bindProperty(TextBoxComponent.TextProperty, setting, BindingMode.TwoWay);
                    textStack.addChild(input);
                    c = textStack;
                } else if (setting instanceof RangeSetting rangeSetting) {
					RangeComponent range = new RangeComponent();
					range.setProperty(RangeComponent.MinimumProperty, rangeSetting.min_value);
					range.setProperty(RangeComponent.MaximumProperty, rangeSetting.max_value);
					range.setProperty(RangeComponent.StepProperty, rangeSetting.step);
					range.bindProperty(RangeComponent.ValueProperty, setting, BindingMode.TwoWay);
					range.setProperty(RangeComponent.HeaderProperty, setting.displayName);
					c = range;
				} else if (setting instanceof BooleanSetting) {
					CheckboxComponent boolCheckbox = new CheckboxComponent();
					boolCheckbox.setProperty(CheckboxComponent.HeaderProperty, setting.displayName);
					boolCheckbox.bindProperty(CheckboxComponent.IsCheckedProperty, setting, BindingMode.TwoWay);
					c = boolCheckbox;
				} else if (setting instanceof ShaderSetting) {
					ExpanderComponent shaderExpander = new ExpanderComponent(setting.displayName);
					ShaderComponent shaderControl = new ShaderComponent();
					shaderControl.bindProperty(ShaderComponent.ShaderProperty, setting, BindingMode.TwoWay);
					shaderExpander.setContent(shaderControl);
					c = shaderExpander;
				} else if (setting instanceof ColorSetting) {
                    ExpanderComponent colorExpander = new ExpanderComponent(setting.displayName);
                    ColorPickerComponent colorPicker = new ColorPickerComponent();
                    colorPicker.bindProperty(ColorPickerComponent.ColorProperty, setting, BindingMode.TwoWay);
                    colorExpander.setContent(colorPicker);
                    c = colorExpander;
				} else if (setting instanceof BlocksSetting) {
					ExpanderComponent blocksExpander = new ExpanderComponent(setting.displayName);
					blocksExpander.setContent(new BlocksComponent((BlocksSetting) setting));
					c = blocksExpander;
				} else if (setting instanceof EntitiesSetting) {
					ExpanderComponent entitiesExpander = new ExpanderComponent(setting.displayName);
					entitiesExpander.setContent(new EntitiesComponent((EntitiesSetting) setting));
					c = entitiesExpander;
                } else if (setting instanceof EnumSetting<?> enumSetting) {
                    c = new EnumCycleComponent(enumSetting);
				} else if (setting instanceof HotbarSetting) {
					c = new HotbarComponent((HotbarSetting) setting);
				} else if(setting instanceof KeybindSetting) {
					KeybindComponent keybind = new KeybindComponent();
					keybind.setProperty(KeybindComponent.HeaderProperty, setting.displayName);
					keybind.bindProperty(KeybindComponent.SelectedKeyProperty, setting, BindingMode.TwoWay);
					c = keybind;
				} else {
					c = null;
				}

				if (c != null) {
					stackPanel.addChild(c);
				}
			}

			ScrollComponent settingsScroll = new ScrollComponent();
			settingsScroll.setProperty(UIElement.MaxHeightProperty, Math.max(80f, screenHeight - settingsY - 30f));
			settingsScroll.setContent(stackPanel);
			settingsTab.setContent(settingsScroll);

            settingsTab.setProperty(UIElement.MaxWidthProperty, 400f);
            settingsTab.setSizeToContent(SizeToContent.None);
            settingsTab.setOnClose(() -> {
                savedSettingsPosition.removeOnUpdate(positionListener);
                savedSettingsOpen.setValue(false);
                openSettingsWindows.remove(module);
            });
            savedSettingsOpen.setValue(true);
			openSettingsWindows.put(module, settingsTab);
			Aoba.getInstance().guiManager.addWindow(settingsTab, "Modules");
			settingsTab.initialize();
			e.cancel();
		}
	}
	
    public void setLabelFontSize(float size) {
        nameComponent.setProperty(StringComponent.FontSizeProperty, size);
    }

	private void updateStyling() {
        Module module = getProperty(ModuleComponent.ModuleProperty);
        nameComponent.setProperty(ForegroundProperty, module != null && module.state.getValue() ? ORANGE : DIM);
        toggleRectangleComponent.unbindProperty(UIElement.BackgroundProperty);
        toggleRectangleComponent.setProperty(UIElement.BackgroundProperty, module != null && module.state.getValue() ? ACTIVE : DEFAULT_SHADER);
    }
    @Override public void draw(net.aoba.rendering.Renderer2D renderer, float partialTicks) {
        if (!getProperty(UIElement.IsVisibleProperty)) return;
        if (getProperty(UIElement.IsHoveredProperty)) {
            var rect = getActualSize();
            renderer.drawBox(rect.x(), rect.y(), rect.width(), rect.height(), HOVER);
        }
        super.draw(renderer, partialTicks);
    }
}
