package person.mister.auw.tileEntity;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Chests, dispensers and droppers. */
public class GuiEditContainer extends GuiEditTileEntity {
	private final int columns;
	private final int left;

	public GuiEditContainer(Screen parent, BlockPos pos, BlockState state, CompoundTag tags, int slots, int columns, int left) {
		super(parent, pos, state, tags, slots);
		this.columns = columns;
		this.left = left;
	}

	@Override
	public void initGui() {
		super.initGui();
		addNameField();
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		super.drawScreen(x, y, partial);
		for (int i = 0; i < items.length; i++) {
			drawSlot(i, i % columns * 18 + addX + left, i / columns * 18 + addY + 50, x, y, true);
		}
	}
}
