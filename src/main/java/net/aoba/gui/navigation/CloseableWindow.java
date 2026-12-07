/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.gui.navigation;

import net.aoba.event.events.MouseClickEvent;
import net.aoba.gui.colors.Color;
import net.aoba.gui.UIElement;
import net.aoba.gui.types.Thickness;
import net.aoba.gui.types.ResizeMode;
import net.aoba.gui.types.Rectangle;
import net.aoba.rendering.Renderer2D;
import net.aoba.rendering.shaders.Shader;
import net.aoba.utils.types.MouseAction;
import net.aoba.utils.types.MouseButton;

public class CloseableWindow extends Window {
	private Runnable onClose;
    private boolean disposeOnClose = true;
	private static Shader closeButtonShader = Shader.solid(new Color(255, 0, 0, 255));

	public CloseableWindow(String ID, float x, float y) {
        super(ID, x, y);
        resizeMode = ResizeMode.None;
        setProperty(UIElement.PaddingProperty, new Thickness(7f));
        unbindProperty(UIElement.BackgroundProperty); unbindProperty(UIElement.BorderProperty);
        unbindProperty(UIElement.CornerRadiusProperty); unbindProperty(UIElement.BorderThicknessProperty);
        setProperty(UIElement.BackgroundProperty, Shader.solid(new Color(18, 18, 20, 235)));
        setProperty(UIElement.BorderProperty, Shader.solid(new Color(80, 80, 80, 230)));
        setProperty(UIElement.CornerRadiusProperty, 0f); setProperty(UIElement.BorderThicknessProperty, 1f);
    }

    public void close() {
        net.aoba.gui.GuiManager.requestFocus(null);
        if (onClose != null) onClose.run();
        if (parentPage != null) parentPage.removeWindow(this);
        if (disposeOnClose) dispose();
        else setProperty(UIElement.IsVisibleProperty, false);
    }
    public void setDisposeOnClose(boolean value) { disposeOnClose = value; }

	@Override
	public void onMouseClick(MouseClickEvent event) {
		// Check to see if the event is cancelled. If not, execute branch.
		if (!event.isCancelled()) {
			if (event.button == MouseButton.LEFT && event.action == MouseAction.DOWN) {
				float mouseX = (float) event.mouseX;
				float mouseY = (float) event.mouseY;

				Rectangle pos = getActualSize();

				Rectangle closeHitbox = new Rectangle(pos.x() + pos.width() - 18, pos.y() + 3, 14.0f, 14.0f);
				if (closeHitbox.intersects(mouseX, mouseY)) {
                    close();
					event.cancel();
					return;
				}
			}
		}

		super.onMouseClick(event);
	}

	@Override
	public void draw(Renderer2D renderer, float partialTicks) {
		super.draw(renderer, partialTicks);
		Rectangle pos = getActualSize();
		float x = pos.x();
		float y = pos.y();
		float width = pos.width();
        renderer.drawLine(x + width - 15, y + 6, x + width - 8, y + 13, closeButtonShader);
        renderer.drawLine(x + width - 15, y + 13, x + width - 8, y + 6, closeButtonShader);
	}

	public void setOnClose(Runnable runnable) {
		onClose = runnable;
	}
}
