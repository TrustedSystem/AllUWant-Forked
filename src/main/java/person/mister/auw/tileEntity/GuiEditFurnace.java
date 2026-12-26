package person.mister.auw.tileEntity;

import static person.mister.auw.Draw.*;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiNamedTextField;

public class GuiEditFurnace extends GuiEditTileEntity {
	private static final int[] SLOTS_X = {131, 131, 190};
	private static final int[] SLOTS_Y = {117, 153, 135};
	private static final String BURN_TIME = "lit_time_remaining";
	private static final String FULL_BURN_TIME = "lit_total_time";
	private static final String COOK_TIME = "cooking_time_spent";
	private static final String FULL_COOK_TIME = "cooking_total_time";
	private GuiNamedTextField burnTimeField;
	private GuiNamedTextField cookTimeField;

	public GuiEditFurnace(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 3);
	}

	@Override
	public void initGui() {
		super.initGui();
		addNameField();
		burnTimeField = addField(width / 2 - 80, addY + 55, 75, "Burn Time", tags.getIntOr(BURN_TIME, 0));
		cookTimeField = addField(width / 2 + 10, addY + 55, 75, "Cook Time", tags.getIntOr(COOK_TIME, 0));
	}

	@Override
	protected void update() {
		super.update();
		short burnTime = parse(burnTimeField, Short::parseShort, (short)0);
		tags.putInt(BURN_TIME, burnTime);
		tags.putInt(COOK_TIME, parse(cookTimeField, Short::parseShort, (short)0));
		// The game only sets these two when an item is put in or starts to burn.
		if (tags.getIntOr(FULL_BURN_TIME, 0) <= 0) {
			tags.putInt(FULL_BURN_TIME, 200);
		}

		if (tags.getIntOr(FULL_COOK_TIME, 0) <= 0) {
			tags.putInt(FULL_COOK_TIME, state.is(Blocks.FURNACE) ? 200 : 100);
		}

		state = state.setValue(AbstractFurnaceBlock.LIT, burnTime > 0);
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		super.drawScreen(x, y, partial);
		int guiX = addX + 75;
		int guiY = addY + 100;
		drawTexture("container/furnace", guiX, guiY, 0, 0, 176, 80);
		drawTexture("container/furnace", guiX, guiY + 80, 0, 160, 176, 6);
		drawCenteredString(name(), width / 2 + 3, addY + 105, -1);
		int burnTime = tags.getIntOr(BURN_TIME, 0);
		if (burnTime > 0) {
			int flame = Math.min(12, burnTime * 12 / Math.max(1, tags.getIntOr(FULL_BURN_TIME, 200)));
			drawSpritePart("container/furnace/lit_progress", 14, 14, 0, 12 - flame, guiX + 56, guiY + 48 - flame, 14, flame + 2);
		}

		int arrow = tags.getIntOr(COOK_TIME, 0) * 24 / Math.max(1, tags.getIntOr(FULL_COOK_TIME, 200));
		drawSpritePart("container/furnace/burn_progress", 24, 16, 0, 0, guiX + 79, guiY + 34, arrow + 1, 16);
		for (int i = 0; i < items.length; i++) {
			drawSlot(i, SLOTS_X[i] + addX, SLOTS_Y[i] + addY, x, y, false);
		}
	}
}
