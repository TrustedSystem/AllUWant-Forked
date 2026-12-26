package person.mister.auw.tileEntity;

import static person.mister.auw.Draw.*;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiNamedTextField;
import person.mister.auw.LegacyData;

public class GuiEditFlowerPot extends GuiEditTileEntity {
	private String item;
	private String data = "0";
	private GuiNamedTextField itemField;
	private GuiNamedTextField dataField;
	private float rotation;

	public GuiEditFlowerPot(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 0);
		Block plant = ((FlowerPotBlock)state.getBlock()).getPotted();
		item = plant == Blocks.AIR ? "0" : LegacyData.name(BuiltInRegistries.ITEM, plant.asItem());
	}

	/** The pot with this plant, an empty one if the item does not fit into pots. */
	public static BlockState potted(ItemStack plant) {
		if (plant.getItem() instanceof BlockItem blockItem) {
			for (Block block : BuiltInRegistries.BLOCK) {
				if (block instanceof FlowerPotBlock pot && pot.getPotted() == blockItem.getBlock()) {
					return pot.defaultBlockState();
				}
			}
		}

		return Blocks.FLOWER_POT.defaultBlockState();
	}

	@Override
	public void initGui() {
		super.initGui();
		itemField = addField(width / 2 - 50, addY + 30, 100, "Item", item);
		dataField = addField(width / 2 - 50, addY + 55, 100, "Metadata", data);
	}

	@Override
	protected void update() {
		if (itemField.getText().equals(item) && dataField.getText().equals(data)) {
			return;
		}

		item = itemField.getText();
		data = dataField.getText();
		state = potted(LegacyData.item(item, parse(dataField, Short::parseShort, (short)0)));
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		super.drawScreen(x, y, partial);
		drawCenteredString("In \"item\", try numbers 6, 30, 31, 32, 37, 38, 39, 40 and 81.", width / 2, addY + 70, -1);
		rotation = (rotation + 1.0F) % 360.0F;
		drawBlock(state, width / 2 - 37, height / 2 + 50, 80.0F, rotation);
	}
}
