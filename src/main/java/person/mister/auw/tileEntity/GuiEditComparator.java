package person.mister.auw.tileEntity;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiNamedTextField;

public class GuiEditComparator extends GuiEditTileEntity {
	private GuiNamedTextField signalField;

	public GuiEditComparator(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 0);
	}

	@Override
	public void initGui() {
		super.initGui();
		signalField = addField(width / 2 - 50, addY + 30, 100, "Output Signal*", tags.getIntOr("OutputSignal", 0));
	}

	@Override
	protected void update() {
		tags.putInt("OutputSignal", parse(signalField, Short::parseShort, (short)0));
	}
}
