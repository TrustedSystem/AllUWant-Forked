package person.mister.auw.tileEntity;

import static person.mister.auw.Draw.*;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiNamedTextField;

public class GuiEditBrewing extends GuiEditTileEntity {
	/** The places the slots have in the texture of today, the last one is for the fuel. */
	private static final int[] SLOTS_X = {131, 154, 177, 154, 92};
	private static final int[] SLOTS_Y = {151, 158, 151, 117, 117};
	private static final int[] BUBBLES = {29, 24, 20, 16, 11, 6, 0};
	private GuiNamedTextField brewTimeField;

	public GuiEditBrewing(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 5);
	}

	@Override
	public void initGui() {
		super.initGui();
		addNameField();
		brewTimeField = addField(width / 2 - 40, addY + 55, 75, "Burn Time", tags.getIntOr("BrewTime", 0));
	}

	@Override
	protected void update() {
		super.update();
		tags.putInt("BrewTime", parse(brewTimeField, Short::parseShort, (short)0));
	}

	@Override
	protected int debugColor() {
		return 444071799;
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		super.drawScreen(x, y, partial);
		int guiX = addX + 75;
		int guiY = addY + 100;
		drawTexture("container/brewing_stand", guiX, guiY, 0, 0, 176, 80);
		drawTexture("container/brewing_stand", guiX, guiY + 80, 0, 160, 176, 6);
		drawCenteredString(name(), width / 2 + 3, addY + 105, -1);
		int brewTime = tags.getIntOr("BrewTime", 0);
		if (brewTime > 0) {
			int progress = (int)(28.0F * (1.0F - brewTime / (float)Math.max(1, tags.getIntOr("total_brew_time", 400))));
			drawSpritePart("container/brewing_stand/brew_progress", 9, 28, 0, 0, guiX + 97, guiY + 16, 9, progress);
			int bubbles = BUBBLES[brewTime / 2 % 7];
			drawSpritePart("container/brewing_stand/bubbles", 12, 29, 0, 29 - bubbles, guiX + 63, guiY + 43 - bubbles, 12, bubbles);
		}

		for (int i = 0; i < items.length; i++) {
			drawSlot(i, SLOTS_X[i] + addX, SLOTS_Y[i] + addY, x, y, false);
		}
	}
}
