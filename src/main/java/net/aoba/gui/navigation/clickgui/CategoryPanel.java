/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.navigation.clickgui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.aoba.event.events.MouseClickEvent;
import net.aoba.event.events.MouseMoveEvent;
import net.aoba.gui.GuiManager;
import net.aoba.gui.UIElement;
import net.aoba.gui.colors.Color;
import net.aoba.gui.navigation.Window;
import net.aoba.gui.types.Rectangle;
import net.aoba.gui.types.ResizeMode;
import net.aoba.gui.types.Size;
import net.aoba.gui.types.Thickness;
import net.aoba.module.Module;
import net.aoba.module.modules.misc.ClickGui;
import net.aoba.rendering.Renderer2D;
import net.aoba.settings.Setting;
import net.aoba.settings.types.BooleanSetting;
import net.aoba.settings.types.EnumSetting;
import net.aoba.settings.types.FloatSetting;
import net.aoba.settings.types.IntegerSetting;
import net.aoba.utils.input.CursorStyle;
import net.aoba.utils.types.MouseAction;
import net.aoba.utils.types.MouseButton;

/**
 * One draggable category card, drawn the way the 1.8.9 client draws its categories: a dark rounded
 * panel, a small header with the name on the left and a {@code +}/{@code -} chevron on the right,
 * and compact 16px module rows.
 *
 * <p>The panel paints itself rather than composing stock widgets, because the 1.8.9 look depends on
 * precise row heights, a hover wash, an accent bar and inline settings. Existing setting widgets are
 * still reused for the values a compact row cannot render (colour, shader, blocks, entities, hotbar,
 * keybinds, text), so nothing was re-implemented that already existed.</p>
 *
 * <p>Geometry is computed in {@link #relayout()} and kept in absolute screen coordinates. The panel
 * grows and shrinks with its content; the whole ClickGUI is scrolled by moving panels in
 * {@code GuiManager}, like the reference client's {@code guiYMoveLeft}.</p>
 */
public final class CategoryPanel extends Window {
	private static final float HEADER_HEIGHT = 18f;
	private static final float ROW_HEIGHT = 16f;
	private static final float PANEL_PADDING = 5f;

	private enum Kind {
		SLIDER, BOOLEAN, ENUM, WIDGET
	}

	/** A module setting rendered as one compact row inside the panel. */
	private static final class SettingEntry {
		final Setting<?> setting;
		final Kind kind;
		final UIElement widget;
		float x, y, width, height;

		SettingEntry(Setting<?> setting, Kind kind, UIElement widget) {
			this.setting = setting;
			this.kind = kind;
			this.widget = widget;
		}
	}

	/** A module row plus its lazily-built inline settings. */
	private static final class Row {
		final Module module;
		boolean expanded;
		boolean built;
		float y;
		float settingsY;
		float settingsHeight;
		final List<SettingEntry> settings = new ArrayList<>();

		Row(Module module) {
			this.module = module;
		}
	}

	private final String title;
	private final List<Row> rows = new ArrayList<>();
	private String query = "";
	private boolean open = true;
	private boolean panelHovered;
	private Row hoverRow;
	private SettingEntry hoverSetting;
	private SettingEntry activeSlider;
	private float appliedWidth = -1f;

	public CategoryPanel(String title, List<Module> modules, ClassicLayout.Bounds bounds) {
		super("column_category_" + title, bounds.x(), bounds.y(), bounds.width(), bounds.height());
		this.title = title;
		resizeMode = ResizeMode.None;
		setProperty(UIElement.MinWidthProperty, 72f);
		setProperty(UIElement.MinHeightProperty, HEADER_HEIGHT + 8f);
		setProperty(UIElement.PaddingProperty, new Thickness(0f));
		unbindProperty(UIElement.BackgroundProperty);
		unbindProperty(UIElement.BorderProperty);
		unbindProperty(UIElement.CornerRadiusProperty);
		unbindProperty(UIElement.BorderThicknessProperty);

		modules.stream().filter(m -> m.getCategory().getName().equalsIgnoreCase(title))
				.sorted(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER))
				.forEach(module -> rows.add(new Row(module)));

		applyWidth();
		position.setHeight(HEADER_HEIGHT + 8f);
	}

	// ------------------------------------------------------------------ public

	/** Shared search filter: keeps matching rows and relayouts the card around them. */
	public void filter(String value) {
		query = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
		hoverRow = null;
		hoverSetting = null;
		relayout();
	}

	/** Keeps a dragged or scrolled card reachable after a resolution change. */
	public void clampToScreen(int screenWidth, int screenHeight) {
		float w = Math.min(position.getWidth(), screenWidth);
		float x = Math.max(0f, Math.min(position.getX(), screenWidth - w));
		float y = Math.max(-4000f, Math.min(position.getY(), screenHeight - 30f));
		position.setX(x);
		position.setY(y);
		position.setWidth(w);
	}

	// ------------------------------------------------------------------ layout

	private boolean visible(Row row) {
		return query.isEmpty() || row.module.getName().toLowerCase(Locale.ROOT).contains(query);
	}

	private void applyWidth() {
		float wanted = ClickGui.columnWidth.getValue();
		float screenWidth = MC.getWindow().getScreenWidth();
		float cap = Math.max(72f, (screenWidth - 20f - 4f * 6f) / 5f);
		float width = Math.max(72f, Math.min(wanted, cap));
		if (Math.abs(width - position.getWidth()) > 0.01f) {
			position.setWidth(width);
			position.setX(Math.max(0f, Math.min(position.getX(), screenWidth - width)));
		}
	}

	/** Animations and the column-width preference are applied once per frame. */
	private void applyAppearance() {
		if (Math.abs(appliedWidth - ClickGui.columnWidth.getValue()) > 0.01f) {
			appliedWidth = ClickGui.columnWidth.getValue();
			applyWidth();
		}
	}

	private void relayout() {
		float x = position.getX();
		float y = position.getY();
		float width = position.getWidth();
		float cursor = y + HEADER_HEIGHT + 3f;

		if (open) {
			for (Row row : rows) {
				if (!visible(row))
					continue;
				row.y = cursor;
				cursor += ROW_HEIGHT;
				if (row.expanded) {
					buildSettings(row);
					measureSettings(row, width);
					row.settingsY = cursor + 2f;
					arrangeSettings(row, x, width);
					cursor = row.settingsY + row.settingsHeight + 4f;
				}
			}
			cursor += 3f;
		} else {
			cursor = y + HEADER_HEIGHT + 6f;
		}

		float desired = Math.max(HEADER_HEIGHT + 8f, cursor - y);
		if (Math.abs(desired - position.getHeight()) > 0.05f)
			position.setHeight(desired);
	}

	private void buildSettings(Row row) {
		if (row.built)
			return;
		row.built = true;
		for (Setting<?> setting : row.module.getSettings()) {
			if (setting == row.module.state)
				continue;
			if (setting instanceof FloatSetting || setting instanceof IntegerSetting) {
				row.settings.add(new SettingEntry(setting, Kind.SLIDER, null));
			} else if (setting instanceof BooleanSetting) {
				row.settings.add(new SettingEntry(setting, Kind.BOOLEAN, null));
			} else if (setting instanceof EnumSetting<?>) {
				row.settings.add(new SettingEntry(setting, Kind.ENUM, null));
			} else {
				UIElement widget = SettingsBuilder.build(setting);
				if (widget != null) {
					widget.setParent(this);
					widget.initialize();
					row.settings.add(new SettingEntry(setting, Kind.WIDGET, widget));
				}
			}
		}
	}

	private float settingsWidth(float panelWidth) {
		return Math.max(10f, panelWidth - 2f * (PANEL_PADDING + 4f));
	}

	private void measureSettings(Row row, float panelWidth) {
		float inner = settingsWidth(panelWidth);
		float cursor = 0f;
		for (SettingEntry entry : row.settings) {
			float height;
			if (entry.kind == Kind.SLIDER) {
				height = 17f;
			} else if (entry.kind == Kind.BOOLEAN || entry.kind == Kind.ENUM) {
				height = 12f;
			} else {
				entry.widget.measureCore(new Size(Math.max(10f, inner - 8f), Float.MAX_VALUE));
				height = Math.max(10f, entry.widget.getPreferredSize().height());
			}
			entry.height = height;
			entry.y = cursor;
			cursor += height + 1f;
		}
		row.settingsHeight = Math.max(0f, cursor - 1f);
	}

	private void arrangeSettings(Row row, float panelX, float panelWidth) {
		float inner = settingsWidth(panelWidth);
		float left = panelX + PANEL_PADDING + 4f;
		for (SettingEntry entry : row.settings) {
			entry.x = left;
			entry.y = row.settingsY + entry.y;
			entry.width = inner;
			if (entry.widget != null)
				entry.widget.arrange(new Rectangle(left + 4f, entry.y, Math.max(10f, inner - 8f), entry.height));
		}
	}

	// -------------------------------------------------------------------- draw

	@Override
	public void update() {
		super.update();
		applyAppearance();
		relayout();
	}

	@Override
	public void draw(Renderer2D renderer, float partialTicks) {
		if (!getProperty(UIElement.IsVisibleProperty))
			return;
		applyAppearance();
		relayout();

		Rectangle bounds = getActualSize();
		float x = bounds.x();
		float y = bounds.y();
		float width = bounds.width();
		float height = bounds.height();
		if (width <= 3f || height <= 3f)
			return;

		GuiStyle.fill(renderer, x, y, width, height, GuiStyle.RADIUS_PANEL, GuiStyle.PANEL);
		boolean accentEdge = open || panelHovered;
		GuiStyle.outline(renderer, x, y, width, height, GuiStyle.RADIUS_PANEL, 1f,
				accentEdge ? GuiStyle.withAlpha(GuiStyle.accentAt(y), 0.55f) : GuiStyle.LINE);

		float titleSize = GuiStyle.baseSize() + 0.5f;
		float headerTop = y + (HEADER_HEIGHT - GuiStyle.textHeight(titleSize, GuiStyle.WEIGHT_SEMI_BOLD)) / 2f;
		GuiStyle.text(renderer, title, x + 8f, headerTop, titleSize, GuiStyle.WEIGHT_SEMI_BOLD, GuiStyle.TEXT);

		String chevron = open ? "-" : "+";
		GuiStyle.textRight(renderer, chevron, x + width - 7f, headerTop, titleSize + 1.5f,
				GuiStyle.WEIGHT_MEDIUM,
				open ? GuiStyle.TEXT_DIM : GuiStyle.accentAt(y + 120f));

		if (!open)
			return;

		renderer.drawLine(x + 7f, y + HEADER_HEIGHT + 1f, x + width - 7f, y + HEADER_HEIGHT + 1f, 1f,
				GuiStyle.solid(GuiStyle.LINE));

		boolean anyVisible = rows.stream().anyMatch(this::visible);
		if (!anyVisible) {
			GuiStyle.textCenteredAt(renderer, "No modules", x + width / 2f,
					y + HEADER_HEIGHT + (height - HEADER_HEIGHT - GuiStyle.textHeight(7f, GuiStyle.WEIGHT_NORMAL)) / 2f,
					7f, GuiStyle.WEIGHT_NORMAL, GuiStyle.TEXT_DISABLED);
			return;
		}

		float nameSize = GuiStyle.baseSize();
		for (Row row : rows) {
			if (!visible(row))
				continue;
			drawRow(renderer, row, x, width, nameSize, partialTicks);
		}
	}

	private void drawRow(Renderer2D renderer, Row row, float panelX, float panelWidth, float nameSize,
			float partialTicks) {
		boolean enabled = row.module.state.getValue();
		boolean hovered = row == hoverRow;
		float rowX = panelX + 4f;
		float rowWidth = panelWidth - 8f;
		Color accent = GuiStyle.accentAt(row.y);

		if (hovered)
			GuiStyle.fill(renderer, rowX, row.y, rowWidth, ROW_HEIGHT - 1f, 5f, GuiStyle.HOVER);
		if (enabled) {
			GuiStyle.fill(renderer, rowX, row.y, rowWidth, ROW_HEIGHT - 1f, 5f,
					GuiStyle.withAlpha(accent, 0.10f));
			GuiStyle.fill(renderer, rowX + 1f, row.y + 3f, 2f, ROW_HEIGHT - 7f, 1f, accent);
		}

		float textWidth = rowWidth - 24f;
		String name = GuiStyle.ellipsize(row.module.getName(), textWidth, nameSize, GuiStyle.WEIGHT_MEDIUM);
		GuiStyle.textCenteredAt(renderer, name, panelX + panelWidth / 2f, row.y + 4f, nameSize,
				GuiStyle.WEIGHT_MEDIUM, GuiStyle.rowText(enabled, hovered));

		String bind = bindLabel(row.module);
		if (!bind.isEmpty() && !hovered)
			GuiStyle.textRight(renderer, bind, panelX + panelWidth - 9f, row.y + 5f, Math.max(6.5f, nameSize - 1.5f),
					GuiStyle.WEIGHT_NORMAL, GuiStyle.withAlpha(GuiStyle.TEXT_DIM, 0.75f));

		if (hovered && row.module.hasSettings())
			drawGear(renderer, panelX + panelWidth - 10f, row.y + ROW_HEIGHT / 2f, accent);

		boolean last = lastVisible(row);
		if (!last && !row.expanded)
			renderer.drawLine(rowX + 6f, row.y + ROW_HEIGHT - 1f, panelX + panelWidth - 8f,
					row.y + ROW_HEIGHT - 1f, 1f, GuiStyle.solid(GuiStyle.LINE));

		if (row.expanded)
			drawSettings(renderer, row, partialTicks);
	}

	private void drawGear(Renderer2D renderer, float cx, float cy, Color accent) {
		Color color = GuiStyle.withAlpha(accent, 0.85f);
		renderer.drawEllipse(cx, cy - 2.6f, 1.15f, 1.15f, GuiStyle.solid(color));
		renderer.drawEllipse(cx, cy, 1.15f, 1.15f, GuiStyle.solid(color));
		renderer.drawEllipse(cx, cy + 2.6f, 1.15f, 1.15f, GuiStyle.solid(color));
	}

	private void drawSettings(Renderer2D renderer, Row row, float partialTicks) {
		float insetX = row.settings.isEmpty() ? 0f : row.settings.get(0).x - 3f;
		float insetWidth = row.settings.isEmpty() ? 0f : row.settings.get(0).width + 6f;
		if (insetWidth <= 0f)
			return;

		GuiStyle.fill(renderer, insetX, row.settingsY - 2f, insetWidth, row.settingsHeight + 4f, 5f,
				GuiStyle.INSET);

		float labelSize = Math.max(7f, GuiStyle.baseSize() - 1f);
		for (SettingEntry entry : row.settings) {
			boolean hovered = entry == hoverSetting;
			if (hovered && entry.kind != Kind.WIDGET)
				GuiStyle.fill(renderer, entry.x - 1f, entry.y - 1f, entry.width + 2f, entry.height, 3f,
						GuiStyle.HOVER);

			if (entry.kind == Kind.WIDGET) {
				entry.widget.draw(renderer, partialTicks);
				continue;
			}

			float labelTop = entry.y + (entry.kind == Kind.SLIDER ? 0f : 1f);
			GuiStyle.text(renderer, GuiStyle.ellipsize(entry.setting.displayName, entry.width - 46f, labelSize,
					GuiStyle.WEIGHT_NORMAL), entry.x + 2f, labelTop, labelSize, GuiStyle.WEIGHT_NORMAL,
					hovered ? GuiStyle.TEXT : GuiStyle.TEXT_DIM);

			Color accent = GuiStyle.accentAt(entry.y);
			switch (entry.kind) {
			case SLIDER -> {
				GuiStyle.textRight(renderer, formatValue(entry), entry.x + entry.width - 2f, labelTop, labelSize,
						GuiStyle.WEIGHT_MEDIUM, GuiStyle.withAlpha(accent, hovered ? 1f : 0.85f));
				float trackY = entry.y + 13f;
				float trackWidth = entry.width - 4f;
				GuiStyle.fill(renderer, entry.x + 2f, trackY, trackWidth, 3f, 1.5f, GuiStyle.INSET);
				float ratio = ratio(entry);
				if (ratio > 0.001f)
					GuiStyle.fill(renderer, entry.x + 2f, trackY, trackWidth * ratio, 3f, 1.5f,
							GuiStyle.withAlpha(accent, 0.95f));
			}
			case BOOLEAN -> {
				boolean on = Boolean.TRUE.equals(entry.setting.getValue());
				float boxX = entry.x + entry.width - 10f;
				float boxY = entry.y + 2f;
				GuiStyle.fill(renderer, boxX, boxY, 7f, 7f, 2f,
						on ? GuiStyle.withAlpha(accent, 0.9f) : GuiStyle.INSET);
				GuiStyle.outline(renderer, boxX, boxY, 7f, 7f, 2f, 1f,
						on ? GuiStyle.withAlpha(accent, 0.9f) : GuiStyle.LINE);
				if (on)
					GuiStyle.fill(renderer, boxX + 2.2f, boxY + 2.2f, 2.6f, 2.6f, 1f, GuiStyle.TEXT);
			}
			case ENUM -> GuiStyle.textRight(renderer, GuiStyle.ellipsize(enumLabel(entry), entry.width * 0.55f,
					labelSize, GuiStyle.WEIGHT_NORMAL), entry.x + entry.width - 2f, labelTop, labelSize,
					GuiStyle.WEIGHT_NORMAL, GuiStyle.withAlpha(accent, hovered ? 1f : 0.8f));
			default -> {
			}
			}
		}
	}

	private boolean lastVisible(Row row) {
		for (int i = rows.indexOf(row) + 1; i < rows.size(); i++)
			if (visible(rows.get(i)))
				return false;
		return true;
	}

	// ------------------------------------------------------------------- input

	@Override
	public void onMouseClick(MouseClickEvent event) {
		if (!getProperty(UIElement.IsVisibleProperty))
			return;

		if (event.action == MouseAction.UP) {
			activeSlider = null;
			super.onMouseClick(event);
			forwardWidgetClick(event);
			return;
		}

		Rectangle bounds = getActualSize();
		float mouseX = (float) event.mouseX;
		float mouseY = (float) event.mouseY;
		if (!bounds.intersects(mouseX, mouseY))
			return;

		float x = bounds.x();
		float y = bounds.y();
		float width = bounds.width();

		if (mouseY <= y + HEADER_HEIGHT + 2f) {
			if (event.button == MouseButton.LEFT) {
				if (mouseX >= x + width - 20f) {
					open = !open;
					hoverRow = null;
					hoverSetting = null;
					invalidateMeasure();
					relayout();
				} else {
					parentPage.moveToFront(this);
					isMoving = true;
					GuiManager.setCursor(CursorStyle.Click);
				}
			}
			event.cancel();
			return;
		}

		if (!open)
			return;

		for (Row row : rows) {
			if (!visible(row))
				continue;
			if (mouseY < row.y || mouseY > row.y + ROW_HEIGHT)
				continue;

			if (event.button == MouseButton.RIGHT) {
				if (row.module.hasSettings())
					toggleSettings(row);
			} else if (event.button == MouseButton.LEFT) {
				if (row.module.hasSettings() && mouseX >= x + width - 16f)
					toggleSettings(row);
				else
					toggleModule(row.module);
			}
			event.cancel();
			return;
		}

		for (Row row : rows) {
			if (!row.expanded || !visible(row))
				continue;
			for (SettingEntry entry : row.settings) {
				if (mouseX < entry.x || mouseX > entry.x + entry.width || mouseY < entry.y
						|| mouseY > entry.y + entry.height)
					continue;

				switch (entry.kind) {
				case SLIDER -> {
					if (event.button == MouseButton.LEFT) {
						activeSlider = entry;
						setSliderFromMouse(entry, mouseX);
					}
				}
				case BOOLEAN -> {
					if (event.button == MouseButton.LEFT)
						toggleSetting(entry);
				}
				case ENUM -> {
					if (event.button == MouseButton.LEFT)
						cycleEnum(entry);
				}
				case WIDGET -> entry.widget.onMouseClick(event);
				}
				event.cancel();
				return;
			}
		}

		// Clicking the empty part of the card should not start a window drag.
		event.cancel();
	}

	@Override
	public void onMouseMove(MouseMoveEvent event) {
		if (isMoving) {
			super.onMouseMove(event);
			clampToScreen(MC.getWindow().getScreenWidth(), MC.getWindow().getScreenHeight());
			return;
		}

		forwardWidgetMove(event);

		Rectangle bounds = getActualSize();
		float mouseX = (float) event.getX();
		float mouseY = (float) event.getY();
		panelHovered = bounds.intersects(mouseX, mouseY);
		hoverRow = null;
		hoverSetting = null;

		if (!panelHovered || !open)
			return;

		for (Row row : rows) {
			if (!visible(row))
				continue;
			if (mouseY >= row.y && mouseY <= row.y + ROW_HEIGHT) {
				hoverRow = row;
				break;
			}
			if (!row.expanded)
				continue;
			for (SettingEntry entry : row.settings) {
				if (mouseX >= entry.x && mouseX <= entry.x + entry.width && mouseY >= entry.y
						&& mouseY <= entry.y + entry.height) {
					hoverSetting = entry;
					break;
				}
			}
			if (hoverSetting != null)
				break;
		}

		if (activeSlider != null)
			setSliderFromMouse(activeSlider, mouseX);
	}

	// ----------------------------------------------------------------- helpers

	private void forwardWidgetClick(MouseClickEvent event) {
		for (Row row : rows) {
			if (!row.expanded || !visible(row))
				continue;
			for (SettingEntry entry : row.settings) {
				if (entry.widget != null)
					entry.widget.onMouseClick(event);
			}
		}
	}

	private void forwardWidgetMove(MouseMoveEvent event) {
		for (Row row : rows) {
			if (!row.expanded || !visible(row))
				continue;
			for (SettingEntry entry : row.settings) {
				if (entry.widget != null)
					entry.widget.onMouseMove(event);
			}
		}
	}

	private void toggleSettings(Row row) {
		row.expanded = !row.expanded;
		if (row.expanded)
			buildSettings(row);
		hoverRow = null;
		hoverSetting = null;
		invalidateMeasure();
		relayout();
	}

	private void toggleModule(Module module) {
		if (!module.isDetectable(AOBA.moduleManager.antiCheat.getValue()))
			module.toggle();
	}

	private void toggleSetting(SettingEntry entry) {
		if (entry.setting instanceof BooleanSetting booleanSetting)
			booleanSetting.setValue(!Boolean.TRUE.equals(booleanSetting.getValue()));
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private void cycleEnum(SettingEntry entry) {
		if (!(entry.setting instanceof EnumSetting enumSetting))
			return;
		Object value = enumSetting.getValue();
		Object[] constants = value.getClass().getEnumConstants();
		if (constants == null || constants.length == 0)
			return;
		for (int i = 0; i < constants.length; i++) {
			if (constants[i] == value) {
				enumSetting.setValue(constants[(i + 1) % constants.length]);
				return;
			}
		}
	}

	private void setSliderFromMouse(SettingEntry entry, float mouseX) {
		float trackWidth = entry.width - 4f;
		if (trackWidth <= 0f)
			return;
		float ratio = Math.max(0f, Math.min(1f, (mouseX - entry.x - 2f) / trackWidth));
		if (entry.setting instanceof FloatSetting floatSetting) {
			float value = floatSetting.min_value + ratio * (floatSetting.max_value - floatSetting.min_value);
			if (floatSetting.step > 0f)
				value = floatSetting.min_value
						+ Math.round((value - floatSetting.min_value) / floatSetting.step) * floatSetting.step;
			floatSetting.setValue(value);
		} else if (entry.setting instanceof IntegerSetting integerSetting) {
			float value = integerSetting.min_value
					+ ratio * (integerSetting.max_value - integerSetting.min_value);
			if (integerSetting.step > 0f)
				value = integerSetting.min_value
						+ Math.round((value - integerSetting.min_value) / integerSetting.step) * integerSetting.step;
			integerSetting.setValue(Math.round(value));
		}
	}

	private float ratio(SettingEntry entry) {
		float min = 0f;
		float max = 1f;
		float value = 0f;
		if (entry.setting instanceof FloatSetting floatSetting) {
			min = floatSetting.min_value;
			max = floatSetting.max_value;
			value = floatSetting.getValue();
		} else if (entry.setting instanceof IntegerSetting integerSetting) {
			min = integerSetting.min_value;
			max = integerSetting.max_value;
			value = integerSetting.getValue();
		}
		float range = max - min;
		return range <= 0f ? 0f : Math.max(0f, Math.min(1f, (value - min) / range));
	}

	private String formatValue(SettingEntry entry) {
		if (entry.setting instanceof FloatSetting floatSetting) {
			float value = floatSetting.getValue();
			if (Math.abs(value - Math.round(value)) < 0.005f)
				return Integer.toString(Math.round(value));
			return String.format(Locale.ROOT, "%.2f", value);
		}
		if (entry.setting instanceof IntegerSetting integerSetting)
			return Integer.toString(integerSetting.getValue());
		return "";
	}

	private String enumLabel(SettingEntry entry) {
		Object value = entry.setting.getValue();
		return value == null ? "" : value.toString();
	}

	private String bindLabel(Module module) {
		String bind = module.getKeyBindDisplayName();
		if (bind == null || bind.isBlank())
			return "";
		String lower = bind.toLowerCase(Locale.ROOT);
		if (lower.equals("none") || lower.equals("unknown") || lower.equals("n/a"))
			return "";
		return bind.toUpperCase(Locale.ROOT);
	}

}
