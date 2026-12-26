package person.mister.auw.tileEntity;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiNamedTextField;

public class GuiEditHopper extends GuiEditContainer {
	private GuiNamedTextField cooldownField;

	public GuiEditHopper(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 5, 5, 115);
	}

	@Override
	public void initGui() {
		super.initGui();
		cooldownField = addField(width / 2 - 50, addY + 85, 100, "Transfer Cooldown", tags.getIntOr("TransferCooldown", 0));
	}

	@Override
	protected void update() {
		super.update();
		tags.putInt("TransferCooldown", parse(cooldownField, Short::parseShort, (short)0));
	}
}
