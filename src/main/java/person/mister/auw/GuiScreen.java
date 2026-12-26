package person.mister.auw;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Gives the ported screens the life cycle they had in 1.7.10. */
public class GuiScreen extends Screen {
	protected final Minecraft mc = Minecraft.getInstance();
	protected final List<GuiButton> buttonList = new ArrayList<>();

	protected GuiScreen() {
		super(Component.literal("All U Want"));
	}

	/** Opens the screen, null goes back to the game. */
	public static void show(Screen screen) {
		Minecraft.getInstance().gui.setScreen(screen);
	}

	@Override
	protected final void init() {
		buttonList.clear();
		initGui();
	}

	/** Runs when the screen is opened, returned to or resized. */
	public void initGui() {
	}

	/** Also draws the dark gradient behind the screen, without blurring the world. */
	@Override
	public boolean isInGameUi() {
		return true;
	}

	@Override
	public final void extractRenderState(GuiGraphicsExtractor graphics) {
		Draw.g = graphics;
		drawScreen(graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
		Draw.wheel = 0;
	}

	public void drawScreen(int x, int y, float partial) {
		for (GuiButton button : buttonList) {
			button.drawButton(x, y);
		}
	}

	@Override
	public final boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		mouseClicked((int)event.x(), (int)event.y(), event.isLeftMouse() ? 0 : event.isRightMouse() ? 1 : event.button());
		return true;
	}

	@Override
	public final boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		Draw.wheel += (int)Math.signum(scrollY);
		return true;
	}

	protected void mouseClicked(int x, int y, int button) {
		for (GuiButton pressed : buttonList) {
			if (pressed.mousePressed(x, y)) {
				mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
				actionPerformed(pressed);
				break;
			}
		}
	}

	protected void actionPerformed(GuiButton button) {
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		keyTyped('\0', event.key());
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		keyTyped((char)event.codepoint(), 0);
		return true;
	}

	/** Called with the key code when a key goes down and then with the typed character, the other argument is 0. */
	protected void keyTyped(char character, int key) {
		if (key == InputConstants.KEY_ESCAPE) {
			// Also closes the container this screen may have been opened from.
			mc.player.closeContainer();
		}
	}

	/** Without a focused text field the game sends no typed characters unless a screen asks for them. */
	protected void listenForText() {
		mc.onTextInputFocusChange(this, true);
	}

	@Override
	public void removed() {
		mc.onTextInputFocusChange(this, false);
	}
}
