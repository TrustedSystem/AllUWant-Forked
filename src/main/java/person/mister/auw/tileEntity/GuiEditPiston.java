package person.mister.auw.tileEntity;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiButton;
import person.mister.auw.GuiNamedTextField;
import person.mister.auw.LegacyData;

/** The block a piston moves at the moment. */
public class GuiEditPiston extends GuiEditTileEntity {
	private GuiNamedTextField idField;
	private GuiNamedTextField dataField;
	private GuiNamedTextField faceField;
	private GuiNamedTextField progField;
	private GuiButton extButton;

	public GuiEditPiston(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 0);
		this.tags.putString("id", "minecraft:piston");
	}

	@Override
	public void initGui() {
		super.initGui();
		BlockState moved = tags.read("blockState", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
		idField = addField(width / 2 - 50, addY + 30, 100, "Block ID", LegacyData.name(BuiltInRegistries.BLOCK, moved.getBlock()));
		dataField = addField(width / 2 - 50, addY + 55, 100, "Block Metadata", LegacyData.metadata(moved));
		faceField = addField(width / 2 - 50, addY + 80, 100, "Direction", tags.getIntOr("facing", 0));
		progField = addField(width / 2 - 50, addY + 105, 100, "Progress", tags.getFloatOr("progress", 0.0F));
		extButton = new GuiButton(2, width / 2 - 50, addY + 120, 100, 20, "");
		buttonList.add(extButton);
		updateButton();
	}

	private void updateButton() {
		extButton.displayString = tags.getBooleanOr("extending", false) ? "Extending" : "Contracting";
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		super.actionPerformed(button);
		if (button.id == 2) {
			tags.putBoolean("extending", !tags.getBooleanOr("extending", false));
			updateButton();
		}
	}

	@Override
	protected void update() {
		BlockState moved = LegacyData.block(idField.getText(), parse(dataField, Integer::parseInt, 0));
		if (moved == null) {
			formatError = true;
		} else {
			tags.store("blockState", BlockState.CODEC, moved);
		}

		tags.putInt("facing", parse(faceField, Integer::parseInt, tags.getIntOr("facing", 0)));
		tags.putFloat("progress", parse(progField, Float::parseFloat, tags.getFloatOr("progress", 0.0F)));
	}
}
