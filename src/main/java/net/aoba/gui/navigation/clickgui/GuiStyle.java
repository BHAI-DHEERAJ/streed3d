/* CypherV6. Licensed under GPL-3.0-or-later. */
package net.aoba.gui.navigation.clickgui;

import java.util.HashMap;
import java.util.Map;
import net.aoba.Aoba;
import net.aoba.gui.colors.Color;
import net.aoba.gui.font.FontManager;
import net.aoba.gui.font.UIFont;
import net.aoba.module.modules.misc.ClickGui;
import net.aoba.rendering.Renderer2D;
import net.aoba.rendering.shaders.Shader;

/**
 * Design tokens for the ClickGUI, ported from the 1.8.9 client's {@code Glass} class.
 *
 * <p>The chrome is deliberately low-contrast and near-neutral: panels sit at {@link #PANEL}, rows
 * only get a faint white wash on hover, and the colour comes from the theme gradient
 * ({@link #accentAt(float)}), exactly like the 1.8.9 glass panels. Radii are 10 for panels and 6 for
 * rows.</p>
 *
 * <p>Shaders are cached and quantised. Hover and toggle animations ask for the same handful of
 * colours every frame, so allocating a {@link Shader} per draw call would churn pipelines; snapping
 * channels to 8 levels is invisible on these near-black surfaces and keeps the cache bounded.</p>
 */
final class GuiStyle {
	/** 1.8.9: {@code Glass.PANEL_SOLID_DARK} — the card behind every category. */
	static final Color PANEL = new Color(12, 13, 17, 232);
	/** 1.8.9: {@code Glass.HOVER} — the row wash. */
	static final Color HOVER = new Color(255, 255, 255, 20);
	/** 1.8.9: {@code Glass.LINE} — hairlines and separators. */
	static final Color LINE = new Color(255, 255, 255, 26);
	/** 1.8.9: {@code Glass.INSET} — slider tracks and chips. */
	static final Color INSET = new Color(255, 255, 255, 14);
	/** 1.8.9: {@code Glass.TEXT}. */
	static final Color TEXT = new Color(236, 238, 244);
	/** 1.8.9: {@code Glass.TEXT_DIM}. */
	static final Color TEXT_DIM = new Color(150, 155, 168);
	/** 1.8.9: {@code Glass.TEXT_DISABLED}. */
	static final Color TEXT_DISABLED = new Color(104, 108, 120);

	static final float RADIUS_PANEL = 10f;
	static final float RADIUS_ROW = 6f;

	/** Header strip height, matching the 1.8.9 button height of 13 plus padding. */
	static final float HEADER_HEIGHT = 16f;
	/** Module row height; the 1.8.9 client used 16. */
	static final float ROW_HEIGHT = 16f;
	/** Setting row height for everything except sliders. */
	static final float SETTING_HEIGHT = 12f;
	/** Slider rows carry a track underneath the label, so they are taller. */
	static final float SLIDER_HEIGHT = 17f;

	private static final int QUANT = 8;
	private static final int CACHE_LIMIT = 4096;
	private static final Map<Integer, Shader> SOLIDS = new HashMap<>();
	private static final Map<Integer, Shader> GRADIENTS = new HashMap<>();

	private GuiStyle() {
	}

	/** Gradient stops, mirroring the 1.8.9 theme pairs. */
	private static Color[] stops(ClickGui.Theme theme) {
		return switch (theme) {
		case Midnight -> new Color[] { new Color(64, 138, 255), new Color(34, 211, 238) };
		case Purple -> new Color[] { new Color(196, 132, 255), new Color(246, 116, 184) };
		case Dark -> new Color[] { new Color(81, 99, 149), new Color(97, 67, 133) };
		};
	}

	/**
	 * The accent for a vertical position, so stacked panels share one gradient sweep — the 1.8.9
	 * client did the same with {@code Theme.getGradient(theme, y)}: a slow sine drift between the
	 * theme's two colours, phase-shifted by y so neighbouring cards do not pulse in lockstep.
	 */
	static Color accentAt(float y) {
		Color[] pair = stops(ClickGui.theme.getValue());
		double phase = System.currentTimeMillis() / 1.0E8 * 400000.0 + y * 0.35;
		float t = (float) ((Math.sin(phase) + 1.0) * 0.5);
		return mix(pair[0], pair[1], t);
	}

	/** Flat accent used for small chips where a sweep would be noise. */
	static Color accent() {
		return stops(ClickGui.theme.getValue())[0];
	}

	static Color accentAlt() {
		return stops(ClickGui.theme.getValue())[1];
	}

	static Shader accentShader(float y) {
		return gradient(accentAt(y), accentAt(y + 14f), 90f);
	}

	/** Text colour for a module row: enabled is bright, disabled dim, hover always bright. */
	static Color rowText(boolean enabled, boolean hover) {
		if (hover)
			return TEXT;
		return enabled ? TEXT : TEXT_DIM;
	}

	static Color withAlpha(Color color, float alpha) {
		int a = Math.round(Math.max(0f, Math.min(1f, alpha)) * 255f);
		int rgb = color.getColorAsInt();
		return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, a);
	}

	static Color mix(Color from, Color to, float t) {
		float k = Math.max(0f, Math.min(1f, t));
		int a = from.getColorAsInt();
		int b = to.getColorAsInt();
		return new Color(lerpChannel(a, b, 16, k), lerpChannel(a, b, 8, k), lerpChannel(a, b, 0, k),
				lerpChannel(a, b, 24, k));
	}

	private static int lerpChannel(int a, int b, int shift, float t) {
		int ca = (a >> shift) & 0xFF;
		int cb = (b >> shift) & 0xFF;
		int v = Math.round(ca + (cb - ca) * t);
		return Math.max(0, Math.min(255, v));
	}

	/** Exponential approach used by every hover/toggle animation. */
	static float approach(float current, float target, float rate) {
		float delta = target - current;
		if (Math.abs(delta) < 0.0015f)
			return target;
		return current + delta * rate;
	}

	static void fill(Renderer2D renderer, float x, float y, float width, float height, float radius, Color color) {
		if (color == null || color.getAlpha() <= 0f || width <= 0f || height <= 0f)
			return;
		renderer.drawRoundedBox(x, y, width, height, radius, solid(color));
	}

	static void outline(Renderer2D renderer, float x, float y, float width, float height, float radius, float thickness,
			Color color) {
		if (color == null || color.getAlpha() <= 0f || width <= 0f || height <= 0f)
			return;
		renderer.drawRoundedBoxOutline(x, y, width, height, radius, thickness, solid(color));
	}

	// ------------------------------------------------------------------ text

	static UIFont uiFont() {
		String id = ClickGui.font.getValue() == ClickGui.Font.Helvetica ? "helvetica" : "lato_regular";
		UIFont font = Aoba.getInstance().fontManager.getFont(id);
		return font != null ? font : Aoba.getInstance().fontManager.getDefaultFont();
	}

	static float textWidth(String text, float size, int weight) {
		if (text == null || text.isEmpty())
			return 0f;
		return uiFont().getRenderer(size, weight).width(text);
	}

	/** Matches {@code StringComponent}'s line metrics so mixed rows stay on one baseline. */
	static float textHeight(float size, int weight) {
		return Math.round(size * 1.5f);
	}

	/** {@code StringComponent} nudges text down as the size grows; ours must match exactly. */
	private static float drawOffset(float size) {
		return (size - 6f) * 7f / 6f;
	}

	/** Draws a line with its top at {@code top}. */
	static void text(Renderer2D renderer, String text, float x, float top, float size, int weight, Color color) {
		if (renderer == null || text == null || text.isEmpty() || color == null || color.getAlpha() <= 0f)
			return;
		renderer.drawString(text, x, top + drawOffset(size), solid(color), uiFont().getRenderer(size, weight), size);
	}

	static void textRight(Renderer2D renderer, String text, float right, float top, float size, int weight, Color color) {
		text(renderer, text, right - textWidth(text, size, weight), top, size, weight, color);
	}

	/** Draws a line centred on {@code centreX}. */
	static void textCenteredAt(Renderer2D renderer, String text, float centreX, float top, float size, int weight,
			Color color) {
		text(renderer, text, centreX - textWidth(text, size, weight) / 2f, top, size, weight, color);
	}

	static String ellipsize(String text, float maxWidth, float size, int weight) {
		if (text == null || maxWidth <= 0f)
			return "";
		if (textWidth(text, size, weight) <= maxWidth)
			return text;
		String suffix = "..";
		float suffixWidth = textWidth(suffix, size, weight);
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (textWidth(sb.toString() + c, size, weight) + suffixWidth > maxWidth)
				break;
			sb.append(c);
		}
		return sb.isEmpty() ? "" : sb + suffix;
	}

	// --------------------------------------------------------------- shaders

	static Shader solid(Color color) {
		if (color == null || color.getAlpha() <= 0f)
			return null;
		if (SOLIDS.size() > CACHE_LIMIT)
			SOLIDS.clear();
		int value = color.getColorAsInt();
		int r = ((value >> 16) & 0xFF) & ~(QUANT - 1);
		int g = ((value >> 8) & 0xFF) & ~(QUANT - 1);
		int b = (value & 0xFF) & ~(QUANT - 1);
		int a = Math.max(0, Math.min(255, Math.round(((value >> 24) & 0xFF) / (float) QUANT) * QUANT));
		int key = (r << 24) | (g << 16) | (b << 8) | a;
		return SOLIDS.computeIfAbsent(key, ignored -> Shader.solid(new Color(r, g, b, a)));
	}

	static Shader gradient(Color start, Color end, float angle) {
		if (start == null || end == null)
			return null;
		int a = start.getColorAsInt();
		int b = end.getColorAsInt();
		int angleKey = Math.round(angle);
		int key = a ^ Integer.rotateLeft(b, 7) ^ Integer.rotateLeft(angleKey, 19);
		if (GRADIENTS.size() > CACHE_LIMIT)
			GRADIENTS.clear();
		return GRADIENTS.computeIfAbsent(key, ignored -> Shader.gradient(start, end, angle));
	}

	static final int WEIGHT_NORMAL = FontManager.WEIGHT_NORMAL;
	static final int WEIGHT_MEDIUM = FontManager.WEIGHT_MEDIUM;
	static final int WEIGHT_SEMI_BOLD = FontManager.WEIGHT_SEMI_BOLD;
	static final int WEIGHT_BOLD = FontManager.WEIGHT_BOLD;

	/** Base text size the ClickGUI renders at when the user has not touched the setting. */
	static float baseSize() {
		return Math.max(7f, ClickGui.fontSize.getValue());
	}
}
