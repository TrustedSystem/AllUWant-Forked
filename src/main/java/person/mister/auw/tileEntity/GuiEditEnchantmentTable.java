package person.mister.auw.tileEntity;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

public class GuiEditEnchantmentTable extends GuiEditTileEntity {
	public GuiEditEnchantmentTable(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 0);
	}

	@Override
	public void initGui() {
		super.initGui();
		addNameField();
	}
}
