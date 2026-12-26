package person.mister.auw;

import static person.mister.auw.Draw.*;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;

/** Text field with a centred label above it that also accepts the section sign. */
public class GuiNamedTextField extends EditBox {
	private static final int MAX_LENGTH = 65536;
	public String aboveText;
	private final int xPos;
	private final int yPos;
	private final int fieldWidth;
	private final int fieldHeight;
	private int xOffset;
	private int yOffset;
	private boolean enabled = true;

	public GuiNamedTextField(int x, int y, int width, int height, String aboveText) {
		this(x, y, width, height, aboveText, 0, 0);
	}

	public GuiNamedTextField(int x, int y, int width, int height, String aboveText, int xOffset, int yOffset) {
		this(font(), x, y, width, height, aboveText);
		this.xOffset = xOffset;
		this.yOffset = yOffset;
	}

	// The border is drawn here, one pixel outside of the field as in 1.7.10, so the parent only covers the text area.
	private GuiNamedTextField(Font font, int x, int y, int width, int height, String aboveText) {
		super(font, x + 4, y + (height - 8) / 2, width - 8, 9, Component.literal(aboveText));
		this.aboveText = aboveText;
		this.xPos = x;
		this.yPos = y;
		this.fieldWidth = width;
		this.fieldHeight = height;
		setBordered(false);
		setMaxLength(MAX_LENGTH);
	}

	public String getText() {
		return getValue();
	}

	public void setText(String text) {
		setValue(text);
	}

	public void setEnabled(boolean enabled) {
		setEditable(enabled);
		this.enabled = enabled;
	}

	public boolean getEnabled() {
		return enabled;
	}

	public void setVisible(boolean visible) {
		this.visible = visible;
	}

	public void drawTextBox() {
		if (!visible) {
			return;
		}

		drawRect(xPos - 1, yPos - 1, xPos + fieldWidth + 1, yPos + fieldHeight + 1, -6250336);
		drawRect(xPos, yPos, xPos + fieldWidth, yPos + fieldHeight, -16777216);
		extractRenderState(g);
		drawCenteredString(aboveText, xPos + xOffset + fieldWidth / 2, yOffset + yPos - 12, enabled ? -1 : 2004318071);
	}

	public void mouseClicked(int x, int y, int button) {
		if (!visible) {
			return;
		}

		setFocused(x >= xPos && x < xPos + fieldWidth && y >= yPos && y < yPos + fieldHeight);
		if (isFocused() && button == 0) {
			onClick(new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0)), false);
		}
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (event.codepoint() == '§' && canConsumeInput()) {
			insertText("§");
			return true;
		}

		return super.charTyped(event);
	}

	/** Same as the vanilla method, but the section sign is kept. */
	@Override
	public void insertText(String input) {
		if (input.indexOf('§') == -1) {
			super.insertText(input);
			return;
		}

		StringBuilder filtered = new StringBuilder();
		input.codePoints().filter(c -> c == '§' || StringUtil.isAllowedChatCharacter(c)).forEach(filtered::appendCodePoint);
		super.insertText("");
		int cursor = getCursorPosition();
		String text = filtered.substring(0, Math.min(filtered.length(), MAX_LENGTH - getValue().length()));
		setValue(new StringBuilder(getValue()).insert(cursor, text).toString());
		moveCursorTo(cursor + text.length(), false);
	}
}
