package person.mister.auw;

import static person.mister.auw.Draw.*;

public class GuiButton {
	public final int id;
	public int xPosition;
	public int yPosition;
	public int width;
	public int height;
	public String displayString;
	public boolean enabled = true;
	public boolean visible = true;

	public GuiButton(int id, int x, int y, int width, int height, String text) {
		this.id = id;
		this.xPosition = x;
		this.yPosition = y;
		this.width = width;
		this.height = height;
		this.displayString = text;
	}

	protected boolean isOver(int mouseX, int mouseY) {
		return mouseX >= xPosition && mouseY >= yPosition && mouseX < xPosition + width && mouseY < yPosition + height;
	}

	public boolean mousePressed(int mouseX, int mouseY) {
		return enabled && visible && isOver(mouseX, mouseY);
	}

	public void drawButton(int mouseX, int mouseY) {
		if (!visible) {
			return;
		}

		boolean hovered = isOver(mouseX, mouseY);
		drawSprite(!enabled ? "widget/button_disabled" : hovered ? "widget/button_highlighted" : "widget/button", xPosition, yPosition, width, height);
		drawCenteredString(displayString, xPosition + width / 2, yPosition + (height - 8) / 2, !enabled ? -6250336 : hovered ? 16777120 : 14737632);
	}
}
