package person.mister.auw;

import static person.mister.auw.Draw.*;

import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Book page arrow. */
class GuiButtonMoreItems extends GuiButton {
	private final boolean nextPage;

	GuiButtonMoreItems(int id, int x, int y, boolean nextPage) {
		super(id, x, y, 23, 13, "");
		this.nextPage = nextPage;
	}

	@Override
	public void drawButton(int mouseX, int mouseY) {
		if (visible) {
			String sprite = (nextPage ? "widget/page_forward" : "widget/page_backward") + (enabled && isOver(mouseX, mouseY) ? "_highlighted" : "");
			g.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace(sprite), xPosition, yPosition, 23, 13, enabled ? -1 : 0xFF808080);
		}
	}
}
