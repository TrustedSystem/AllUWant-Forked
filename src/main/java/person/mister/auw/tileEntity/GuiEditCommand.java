package person.mister.auw.tileEntity;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiNamedTextField;

public class GuiEditCommand extends GuiEditTileEntity {
	private GuiNamedTextField successField;
	private GuiNamedTextField commandField;

	public GuiEditCommand(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 0);
	}

	@Override
	public void initGui() {
		super.initGui();
		addNameField();
		successField = addField(width / 2 - 50, addY + 55, 100, "Success Count", tags.getIntOr("SuccessCount", 0));
		commandField = addField(width / 2 - 150, addY + 80, 300, "Command", tags.getStringOr("Command", ""));
	}

	@Override
	protected void update() {
		super.update();
		tags.putInt("SuccessCount", parse(successField, Integer::parseInt, tags.getIntOr("SuccessCount", 0)));
		tags.putString("Command", commandField.getText());
	}
}
