package person.mister.auw;

import static person.mister.auw.Draw.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;

public class GuiWithTextBoxes extends GuiScreen {
	private static final int COLOR_BUTTON = 9016;
	protected final List<GuiNamedTextField> textFields = new ArrayList<>();
	private boolean keepFocus;
	private boolean clicked;
	private boolean keyPressed;

	/** Adds the button that types a section sign into the focused field. */
	public void colorButton(int x, int y) {
		buttonList.add(new GuiButton(COLOR_BUTTON, x, y, 15, 20, "§"));
	}

	@Override
	public void initGui() {
		textFields.clear();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		keyPressed |= BaseMod.key.matches(event);
		textFields.forEach(field -> field.keyPressed(event));
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		textFields.forEach(field -> field.charTyped(event));
		return super.charTyped(event);
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id == COLOR_BUTTON) {
			for (GuiNamedTextField field : textFields) {
				if (field.isFocused()) {
					field.charTyped(new CharacterEvent('§'));
					keepFocus = true;
					break;
				}
			}
		}
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		clicked |= button == 0;
		super.mouseClicked(x, y, button);
		if (!keepFocus) {
			textFields.forEach(field -> field.mouseClicked(x, y, button));
		}

		keepFocus = false;
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		textFields.forEach(GuiNamedTextField::drawTextBox);
		super.drawScreen(x, y, partial);
	}

	protected GuiButton getButtonFromId(int id) {
		for (GuiButton button : buttonList) {
			if (button.id == id) {
				return button;
			}
		}

		return null;
	}

	public void drawStack(ItemStack stack, int x, int y, int mouseX, int mouseY, boolean slot, boolean tooltip) {
		if (slot) {
			drawSprite("container/slot", x - 1, y - 1, 18, 18);
		}

		g.item(stack, x, y);
		g.itemDecorations(font(), stack, x, y);
		if (tooltip && x > mouseX - 17 && x < mouseX && y > mouseY - 17 && y < mouseY && !stack.isEmpty()) {
			drawGradientRect(x, y, x + 16, y + 16, -2130706433, -2130706433);
			renderTooltip(stack, mouseX, mouseY);
		}
	}

	/** Draws a stack that is highlighted under the mouse. Returns true while the mouse or the bound key is held on it to edit it. */
	protected boolean drawEditableStack(ItemStack stack, int x, int y, int mouseX, int mouseY, boolean slot) {
		drawStack(stack, x, y, mouseX, mouseY, slot, false);
		clicked &= isMouseDown();
		keyPressed &= BaseMod.isKeyDown();
		if (mouseX < x || mouseX >= x + 18 || mouseY < y || mouseY >= y + 18) {
			return false;
		}

		drawGradientRect(x, y, x + 16, y + 16, -2130706433, -2130706433);
		if (!stack.isEmpty()) {
			renderTooltip(stack, mouseX, mouseY);
		}

		return clicked || keyPressed;
	}

	protected void renderTooltip(ItemStack stack, int x, int y) {
		g.setTooltipForNextFrame(font(), stack, x, y);
	}
}
