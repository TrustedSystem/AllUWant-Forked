package person.mister.auw.tileEntity;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiNamedTextField;
import person.mister.auw.LegacyData;

public class GuiEditRecordPlayer extends GuiEditTileEntity {
	private static final String RECORD = "RecordItem";
	private String itemID = "";
	private GuiNamedTextField itemIDField;

	public GuiEditRecordPlayer(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 1);
		items[0] = tags.read(RECORD, ItemStack.CODEC, LegacyData.ops()).orElse(ItemStack.EMPTY);
	}

	@Override
	public void initGui() {
		super.initGui();
		itemIDField = addField(width / 2 - 25, addY + 100, 50, "Item ID", itemID);
	}

	/** The id only counts while the slot is empty. */
	@Override
	protected void update() {
		itemID = itemIDField.getText();
		ItemStack typed = LegacyData.item(itemID, 0);
		formatError = !itemID.isEmpty() && typed.isEmpty();
		ItemStack record = items[0].isEmpty() ? typed : items[0];
		tags.remove(RECORD);
		if (!record.isEmpty()) {
			tags.store(RECORD, ItemStack.CODEC, LegacyData.ops(), record);
		}

		state = state.setValue(JukeboxBlock.HAS_RECORD, !record.isEmpty());
	}

	@Override
	protected void storeItems() {
		// The record is not part of an inventory.
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		super.drawScreen(x, y, partial);
		drawSlot(0, addX + 150, addY + 50, x, y, true);
	}
}
