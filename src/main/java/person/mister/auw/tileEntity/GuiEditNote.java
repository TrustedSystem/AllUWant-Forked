package person.mister.auw.tileEntity;

import static person.mister.auw.Draw.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiNamedTextField;

public class GuiEditNote extends GuiEditTileEntity {
	private static final int MAX_NOTE = 24;
	private GuiNamedTextField noteField;
	private byte note;

	public GuiEditNote(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		// The instrument comes from the blocks around it.
		super(parent, pos, Block.updateFromNeighbourShapes(state, Minecraft.getInstance().level, pos), tags, 0);
		note = state.getValue(NoteBlock.NOTE).byteValue();
	}

	@Override
	public void initGui() {
		super.initGui();
		noteField = addField(width / 2 - 50, addY + 30, 100, "Note number", note);
	}

	@Override
	protected void update() {
		note = parse(noteField, Byte::parseByte, note);
		state = state.setValue(NoteBlock.NOTE, Math.clamp(note, 0, MAX_NOTE));
	}

	private static byte whiteNote(int key) {
		return (byte)(2 * key - key / 7 - (key + 4) / 7);
	}

	private static byte blackNote(int key) {
		return (byte)(1 + 2 * key + key / 5 + (key + 3) / 5);
	}

	private void pressKey(byte pressed) {
		note = pressed;
		noteField.setText("" + note);
		update();
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		super.drawScreen(x, y, partial);
		byte previous = note;
		for (int i = 0; i < 15; i++) {
			int left = addX + 50 + i * 15;
			drawRect(left, addY + 50, left + 15, addY + 100, -65536);
			drawRect(left + 1, addY + 51, left + 14, addY + 99, -1);
			if (whiteNote(i) == note) {
				drawRect(left, addY + 50, left + 15, addY + 100, 855703296);
			}

			if (isMouseDown() && x > left && x < left + 15 && y > addY + 50 && y < addY + 100) {
				pressKey(whiteNote(i));
			}
		}

		for (int i = 0; i < 10; i++) {
			int left = addX + 60 + (i + i / 5 + (i + 3) / 5) * 15;
			drawRect(left, addY + 50, left + 10, addY + 80, -16777216);
			if (blackNote(i) == note) {
				drawRect(left, addY + 50, left + 10, addY + 80, 1431699286);
			}

			if (isMouseDown() && x > left && x < left + 10 && y > addY + 50 && y < addY + 80) {
				pressKey(blackNote(i));
			}
		}

		if (note != previous) {
			float pitch = (float)Math.pow(2.0, (note - 12) / 12.0);
			mc.getSoundManager().play(SimpleSoundInstance.forUI(state.getValue(NoteBlock.INSTRUMENT).getSoundEvent(), pitch, 0.25F));
		}
	}
}
