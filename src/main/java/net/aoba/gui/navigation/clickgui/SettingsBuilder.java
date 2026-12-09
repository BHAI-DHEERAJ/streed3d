/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.navigation.clickgui;

import net.aoba.gui.UIElement;
import net.aoba.gui.components.BlocksComponent;
import net.aoba.gui.components.CheckboxComponent;
import net.aoba.gui.components.ColorPickerComponent;
import net.aoba.gui.components.EntitiesComponent;
import net.aoba.gui.components.EnumCycleComponent;
import net.aoba.gui.components.ExpanderComponent;
import net.aoba.gui.components.HotbarComponent;
import net.aoba.gui.components.KeybindComponent;
import net.aoba.gui.components.RangeComponent;
import net.aoba.gui.components.ShaderComponent;
import net.aoba.gui.components.SliderComponent;
import net.aoba.gui.components.StackPanelComponent;
import net.aoba.gui.components.StringComponent;
import net.aoba.gui.components.TextBoxComponent;
import net.aoba.gui.types.BindingMode;
import net.aoba.settings.types.BlocksSetting;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.ColorSetting;
import net.aoba.settings.types.EntitiesSetting;
import net.aoba.settings.types.EnumSetting;
import net.aoba.settings.types.FloatSetting;
import net.aoba.settings.types.HotbarSetting;
import net.aoba.settings.types.IntegerSetting;
import net.aoba.settings.types.KeybindSetting;
import net.aoba.settings.types.RangeSetting;
import net.aoba.settings.types.ShaderSetting;
import net.aoba.settings.types.StringSetting;

/**
 * Builds the stock Aoba widget for a setting, for the value types the compact rows cannot render
 * themselves (colour pickers, block/entity pickers, shader pickers, hotbar layout, free text).
 *
 * <p>Those widgets are already complete and interactive; duplicating them inline would mean
 * re-implementing the pickers, so the row expands and hosts the real component instead. The mapping
 * is the one the old {@code ModuleComponent} used, minus the setting types the compact rows now
 * draw themselves.</p>
 */
final class SettingsBuilder {
	private SettingsBuilder() {
	}

	/** @return a widget bound to {@code setting}, or {@code null} if no widget exists. */
	static UIElement build(net.aoba.settings.Setting<?> setting) {
		if (setting instanceof FloatSetting floatSetting) {
			SliderComponent slider = new SliderComponent();
			slider.setProperty(SliderComponent.MinimumProperty, floatSetting.min_value);
			slider.setProperty(SliderComponent.MaximumProperty, floatSetting.max_value);
			slider.setProperty(SliderComponent.StepProperty, floatSetting.step);
			slider.bindProperty(SliderComponent.ValueProperty, setting, BindingMode.TwoWay);
			slider.setProperty(SliderComponent.HeaderProperty, setting.displayName);
			return slider;
		}
		if (setting instanceof IntegerSetting integerSetting) {
			SliderComponent slider = new SliderComponent();
			slider.setProperty(SliderComponent.MinimumProperty, (float) integerSetting.min_value);
			slider.setProperty(SliderComponent.MaximumProperty, (float) integerSetting.max_value);
			slider.setProperty(SliderComponent.StepProperty, (float) integerSetting.step);
			slider.setProperty(SliderComponent.ValueProperty, integerSetting.getValue().floatValue());
			slider.setProperty(SliderComponent.HeaderProperty, setting.displayName);
			slider.setOnValueChanged(v -> integerSetting.setValue(Math.round(v)));
			return slider;
		}
		if (setting instanceof StringSetting) {
			StackPanelComponent stack = new StackPanelComponent();
			stack.setSpacing(2f);
			StringComponent label = new StringComponent(setting.displayName);
			label.setProperty(StringComponent.FontSizeProperty, 7f);
			stack.addChild(label);
			TextBoxComponent input = new TextBoxComponent();
			input.setProperty(TextBoxComponent.FontSizeProperty, 7f);
			input.bindProperty(TextBoxComponent.TextProperty, setting, BindingMode.TwoWay);
			stack.addChild(input);
			return stack;
		}
		if (setting instanceof RangeSetting rangeSetting) {
			RangeComponent range = new RangeComponent();
			range.setProperty(RangeComponent.MinimumProperty, rangeSetting.min_value);
			range.setProperty(RangeComponent.MaximumProperty, rangeSetting.max_value);
			range.setProperty(RangeComponent.StepProperty, rangeSetting.step);
			range.bindProperty(RangeComponent.ValueProperty, setting, BindingMode.TwoWay);
			range.setProperty(RangeComponent.HeaderProperty, setting.displayName);
			return range;
		}
		if (setting instanceof BooleanSetting) {
			CheckboxComponent checkbox = new CheckboxComponent();
			checkbox.setProperty(CheckboxComponent.HeaderProperty, setting.displayName);
			checkbox.bindProperty(CheckboxComponent.IsCheckedProperty, setting, BindingMode.TwoWay);
			return checkbox;
		}
		if (setting instanceof ShaderSetting) {
			ExpanderComponent expander = new ExpanderComponent(setting.displayName);
			ShaderComponent shader = new ShaderComponent();
			shader.bindProperty(ShaderComponent.ShaderProperty, setting, BindingMode.TwoWay);
			expander.setContent(shader);
			return expander;
		}
		if (setting instanceof ColorSetting) {
			ExpanderComponent expander = new ExpanderComponent(setting.displayName);
			ColorPickerComponent picker = new ColorPickerComponent();
			picker.bindProperty(ColorPickerComponent.ColorProperty, setting, BindingMode.TwoWay);
			expander.setContent(picker);
			return expander;
		}
		if (setting instanceof BlocksSetting blocks) {
			ExpanderComponent expander = new ExpanderComponent(setting.displayName);
			expander.setContent(new BlocksComponent(blocks));
			return expander;
		}
		if (setting instanceof EntitiesSetting entities) {
			ExpanderComponent expander = new ExpanderComponent(setting.displayName);
			expander.setContent(new EntitiesComponent(entities));
			return expander;
		}
		if (setting instanceof EnumSetting<?> enumSetting) {
			return new EnumCycleComponent(enumSetting);
		}
		if (setting instanceof HotbarSetting hotbar) {
			return new HotbarComponent(hotbar);
		}
		if (setting instanceof KeybindSetting) {
			KeybindComponent keybind = new KeybindComponent();
			keybind.setProperty(KeybindComponent.HeaderProperty, setting.displayName);
			keybind.bindProperty(KeybindComponent.SelectedKeyProperty, setting, BindingMode.TwoWay);
			return keybind;
		}
		return null;
	}
}
