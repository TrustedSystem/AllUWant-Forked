package person.mister.auw;

import static person.mister.auw.Draw.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The unfinished block picker of the debug mode. As in 1.7.10 it only shows blocks, "place block" does nothing. */
public class GuiPickBlock extends GuiWithTextBoxes {
	private static final int LEGACY_BLOCKS = 256;
	private static final int FIRST_SHOWN = 1;
	private static final int LAST_SHOWN = 171;
	private static final int ROWS = 12;
	private final Screen parent;
	private final List<BlockState> blocks = new ArrayList<>();
	private final List<ItemStack> icons = new ArrayList<>();
	private BlockState block;
	private boolean update;
	private int addX;
	private int addY;
	private GuiNamedTextField id;
	private GuiNamedTextField meta;
	private float rotation;

	public GuiPickBlock(Screen parent, BlockPos pos) {
		this.parent = parent;
		block = mc.level.getBlockState(pos);
		for (int i = 0; i < LEGACY_BLOCKS; i++) {
			BlockState state = LegacyData.block("" + i, 0);
			if (state != null) {
				blocks.add(state);
				icons.add(new ItemStack(state.getBlock()));
			}
		}
	}

	@Override
	public void initGui() {
		super.initGui();
		addX = width / 2 - 208;
		addY = height / 2 - 126;
		buttonList.add(new GuiButton(6997, addX, 231 + addY, 95, 20, "back"));
		buttonList.add(new GuiButton(6998, 104 + addX, 231 + addY, 195, 20, "place block"));
		buttonList.add(new GuiButton(6999, addX, 210 + addY, 95, 20, update ? "update" : "no update"));
		id = new GuiNamedTextField(104 + addX, 210 + addY, 95, 10, "block id");
		meta = new GuiNamedTextField(208 + addX, 210 + addY, 95, 10, "metadata");
		textFields.add(id);
		textFields.add(meta);
		showBlock();
	}

	private void showBlock() {
		id.setText(LegacyData.name(BuiltInRegistries.BLOCK, block.getBlock()));
		meta.setText("" + LegacyData.metadata(block));
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id == 6997) {
			show(parent);
		} else if (button.id == 6998) {
			show(null);
		} else if (button.id == 6999) {
			update = !update;
			button.displayString = update ? "update" : "no update";
		}

		super.actionPerformed(button);
	}

	@Override
	protected void keyTyped(char key, int keyCode) {
		super.keyTyped(key, keyCode);
		try {
			BlockState typed = LegacyData.block(id.getText(), Integer.parseInt(meta.getText()));
			if (typed != null) {
				block = typed;
			}
		} catch (NumberFormatException e) {
			// The last block stays until the number is complete.
		}
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		if (x > addX && y > addY && x < addX + 240 && y < addY + 192) {
			int index = (x - addX) / 16 * ROWS + (y - addY) / 16 % ROWS;
			if (index < blocks.size()) {
				block = blocks.get(index);
				showBlock();
			}
		}
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		if (BaseMod.debugMode) {
			drawRect(addX, addY, width - addX, height - addY, -2005401788);
		}

		rotation = (rotation + 1.0F) % 360.0F;
		drawBlock(block, 300 + addX, 100 + addY, 50.0F, rotation);
		super.drawScreen(x, y, partial);
		for (int i = FIRST_SHOWN; i <= LAST_SHOWN && i < icons.size(); i++) {
			g.item(icons.get(i), i / ROWS * 16 + addX, i % ROWS * 16 + addY);
		}
	}
}
