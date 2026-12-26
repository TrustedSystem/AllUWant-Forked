package person.mister.auw;

import static person.mister.auw.Draw.*;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import person.mister.auw.packets.Packets;
import person.mister.auw.tileEntity.GuiEditTileEntity;

/** The first menu: what to do with the block or the entity the player looks at. */
public class GuiPickAction extends GuiWithTextBoxes {
	private static final int FIRST_BLOCK_BUTTON = 19;
	private static final Block[] NEW_BLOCKS = {
		Blocks.SPAWNER, Blocks.CHEST, Blocks.FURNACE, Blocks.JUKEBOX, Blocks.DISPENSER, Blocks.DROPPER, Blocks.OAK_SIGN, Blocks.NOTE_BLOCK,
		Blocks.MOVING_PISTON, Blocks.BREWING_STAND, Blocks.ENCHANTING_TABLE, Blocks.COMMAND_BLOCK, Blocks.BEACON, Blocks.SKELETON_SKULL,
		Blocks.HOPPER, Blocks.COMPARATOR, Blocks.FLOWER_POT
	};
	private final BlockHitResult hit;
	private final CompoundTag tags;
	private final int idToKill;
	private GuiEditTileEntity tileEntityEditor;
	private int addX;
	private int addY;
	private final SecretCode debugCode = new SecretCode("qwertyuiopasdfghjklpoiuytrewqzxcvbnm");
	private final SecretCode urfCode = new SecretCode("thereisnourflevel");
	private boolean urfs;

	/** Counts how much of a text was typed. */
	private static class SecretCode {
		private final String text;
		private int index;

		SecretCode(String text) {
			this.text = text;
		}

		/** Returns true when the text is complete. */
		boolean type(char key) {
			if (index == text.length()) {
				return false;
			}

			if (text.charAt(index) != key) {
				index = 0;
			}

			if (text.charAt(index) == key) {
				index++;
			}

			return index == text.length();
		}
	}

	/** The tags are null if the block has no tile entity. */
	public GuiPickAction(BlockHitResult hit, CompoundTag tags) {
		this.hit = hit;
		this.tags = tags;
		this.idToKill = Packets.PacketEntity.KILL_NOTHING;
		if (tags != null) {
			BlockPos pos = hit.getBlockPos();
			tileEntityEditor = GuiEditTileEntity.forBlock(null, pos, mc.level.getBlockState(pos), tags);
		}
	}

	public GuiPickAction(CompoundTag tags, int id) {
		this.hit = null;
		this.tags = tags;
		this.idToKill = id;
	}

	@Override
	public void initGui() {
		super.initGui();
		addX = width / 2 - 160;
		addY = height / 2 - 120;
		buttonList.add(new GuiButton(0, width / 2 - 50, height - addY - 20, 100, 20, "Cancel"));
		if (urfs) {
			addPlayButton();
		}

		if (hit == null) {
			buttonList.add(new GuiButton(10, width / 2 - 50, height / 2 - 20, 100, 20, "Edit Entity"));
			return;
		}

		if (tileEntityEditor != null) {
			buttonList.add(new GuiButton(12, width / 2 - 50, height / 2 - 10, 100, 20, "Edit Tile Entity"));
		}

		buttonList.add(new GuiButton(14, width / 2 - 35, addY + 150, 70, 20, "Place Entity"));
		if (BaseMod.debugMode) {
			buttonList.add(new GuiButton(15, width / 2 - 85, addY + 80, 70, 20, "Place Block"));
			buttonList.add(new GuiButton(16, width / 2, addY + 80, 70, 20, "Replace Block"));
		}

		buttonList.add(new GuiButton(19, addX, addY + 25, 50, 20, "Spawner"));
		buttonList.add(new GuiButton(20, addX + 54, addY + 25, 40, 20, "Chest"));
		buttonList.add(new GuiButton(21, addX + 98, addY + 25, 50, 20, "Furnace"));
		buttonList.add(new GuiButton(22, addX + 153, addY + 25, 50, 20, "Jukebox"));
		buttonList.add(new GuiButton(23, addX + 208, addY + 25, 60, 20, "Dispenser"));
		buttonList.add(new GuiButton(24, addX + 273, addY + 25, 48, 20, "Dropper"));
		buttonList.add(new GuiButton(25, addX, addY, 30, 20, "Sign"));
		buttonList.add(new GuiButton(26, addX + 35, addY, 60, 20, "Note Block"));
		buttonList.add(new GuiButton(27, addX + 100, addY, 40, 20, "Piston"));
		buttonList.add(new GuiButton(28, addX + 145, addY, 75, 20, "Brewing Stand"));
		buttonList.add(new GuiButton(29, addX + 224, addY, 96, 20, "Enchantment Table"));
		buttonList.add(new GuiButton(30, addX, addY + 50, 75, 20, "Command Block"));
		buttonList.add(new GuiButton(31, addX + 78, addY + 50, 40, 20, "Beacon"));
		buttonList.add(new GuiButton(32, addX + 122, addY + 50, 30, 20, "Head"));
		buttonList.add(new GuiButton(33, addX + 156, addY + 50, 40, 20, "Hopper"));
		buttonList.add(new GuiButton(34, addX + 200, addY + 50, 60, 20, "Comparator"));
		buttonList.add(new GuiButton(35, addX + 265, addY + 50, 57, 20, "Flower Pot"));
	}

	private void addPlayButton() {
		buttonList.add(new GuiButton(-1245, width - addX - 60, height - addY - 30, 60, 30, "Play"));
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id == 0) {
			show(null);
		} else if (button.id == 10) {
			show(new GuiPickEntity(null, tags, entity -> Packets.send(new Packets.PacketEntity(entity, idToKill))));
		} else if (button.id == 12) {
			show(tileEntityEditor);
		} else if (button.id == 14) {
			show(new GuiPickEntity(null, null, entity -> Packets.send(new Packets.PacketEntity(entity, idToKill))));
		} else if (button.id == 15) {
			show(new GuiPickBlock(this, hit.getBlockPos().relative(hit.getDirection())));
		} else if (button.id == 16) {
			show(new GuiPickBlock(this, hit.getBlockPos()));
		} else if (button.id >= FIRST_BLOCK_BUTTON) {
			show(GuiEditTileEntity.forNewBlock(null, hit, NEW_BLOCKS[button.id - FIRST_BLOCK_BUTTON]));
		}
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		listenForText();
		if (BaseMod.debugMode) {
			drawRect(addX, addY, width - addX, height - addY, -2005401788);
			drawString("lol secret", addX, addY + 80, 65280);
		}

		if (urfs) {
			drawRect(addX, addY, width - addX, height - addY, -860159999);
			for (int i = 0; i < 10; i++) {
				for (int j = 0; j < 30; j++) {
					int textX = width / 10 * i + new Random(j).nextInt() % 400 + 200;
					int textY = height / 30 * j + new Random(i).nextInt() % 19 + 10;
					drawCenteredString("YES THERE IS!!!!!", textX, textY, 16711680);
				}
			}

			drawRect(width / 2 - 60, height / 2 - 3, width / 2 + 60, height / 2 + 12, -65536);
			drawCenteredString("(There is an urf level)", width / 2, height / 2, -1);
		}

		super.drawScreen(x, y, partial);
	}

	@Override
	protected void keyTyped(char key, int keyCode) {
		// Every key arrives here twice, only the second time with its character.
		if (key != '\0') {
			if (debugCode.type(key)) {
				BaseMod.debugMode = true;
			}

			if (urfCode.type(key)) {
				urfs = true;
				addPlayButton();
			}
		}

		if (key == ' ') {
			BaseMod.debugMode = false;
			debugCode.index = 0;
			urfs = false;
			urfCode.index = 0;
		}

		super.keyTyped(key, keyCode);
	}
}
