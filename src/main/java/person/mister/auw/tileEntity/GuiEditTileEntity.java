package person.mister.auw.tileEntity;

import static person.mister.auw.Draw.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import person.mister.auw.BaseMod;
import person.mister.auw.GuiButton;
import person.mister.auw.GuiModifySlot;
import person.mister.auw.GuiNamedTextField;
import person.mister.auw.GuiWithTextBoxes;
import person.mister.auw.LegacyData;
import person.mister.auw.packets.Packets;

/** Edits the data of one tile entity. Values that have no field are kept. */
public abstract class GuiEditTileEntity extends GuiWithTextBoxes {
	private static final String ITEMS = "Items";
	protected final Screen parent;
	protected final BlockPos pos;
	protected BlockState state;
	protected final CompoundTag tags;
	/** Contents of the slots, empty for tile entities without an inventory. */
	protected final ItemStack[] items;
	protected int addX;
	protected int addY;
	protected boolean formatError;
	private GuiNamedTextField nameField;
	private String originalName;
	private BiConsumer<BlockState, CompoundTag> save;

	protected GuiEditTileEntity(Screen parent, BlockPos pos, BlockState state, CompoundTag tags, int slots) {
		this.parent = parent;
		this.pos = pos;
		this.state = state;
		this.tags = tags.copy();
		this.items = new ItemStack[slots];
		this.save = (edited, data) -> Packets.send(new Packets.PacketTileE(pos, edited, data));
		Arrays.fill(items, ItemStack.EMPTY);
		tags.getListOrEmpty(ITEMS).stream()
			.flatMap(tag -> ItemStackWithSlot.CODEC.parse(LegacyData.ops(), tag).result().stream())
			.filter(item -> item.isValidInContainer(slots))
			.forEach(item -> items[item.slot()] = item.stack());
	}

	/** The editor for the block, null if there is none. */
	public static GuiEditTileEntity forBlock(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		Block block = state.getBlock();
		if (block instanceof NoteBlock) {
			return new GuiEditNote(parent, pos, state, tags);
		} else if (block instanceof FlowerPotBlock) {
			return new GuiEditFlowerPot(parent, pos, state, tags);
		} else if (block instanceof MovingPistonBlock) {
			return new GuiEditPiston(parent, pos, state, tags);
		}

		return switch (newTileEntity(pos, state)) {
			case ChestBlockEntity _, BarrelBlockEntity _, ShulkerBoxBlockEntity _ -> new GuiEditContainer(parent, pos, state, tags, 27, 9, 80);
			case DispenserBlockEntity _ -> new GuiEditContainer(parent, pos, state, tags, 9, 3, 130);
			case HopperBlockEntity _ -> new GuiEditHopper(parent, pos, state, tags);
			case AbstractFurnaceBlockEntity _ -> new GuiEditFurnace(parent, pos, state, tags);
			case BrewingStandBlockEntity _ -> new GuiEditBrewing(parent, pos, state, tags);
			case CommandBlockEntity _ -> new GuiEditCommand(parent, pos, state, tags);
			case EnchantingTableBlockEntity _ -> new GuiEditEnchantmentTable(parent, pos, state, tags);
			case ComparatorBlockEntity _ -> new GuiEditComparator(parent, pos, state, tags);
			case BeaconBlockEntity _ -> new GuiEditBeacon(parent, pos, state, tags);
			case JukeboxBlockEntity _ -> new GuiEditRecordPlayer(parent, pos, state, tags);
			case SkullBlockEntity _ -> new GuiEditSkull(parent, pos, state, tags);
			case SignBlockEntity _ -> new GuiFullyEditSign(parent, pos, state, tags);
			case SpawnerBlockEntity _ -> new GuiEditSpawner(parent, pos, state, tags);
			case null, default -> null;
		};
	}

	/** The editor for a new block on the side of the block the player looks at. */
	public static GuiEditTileEntity forNewBlock(Screen parent, BlockHitResult hit, Block block) {
		BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
		BlockState state = block.defaultBlockState();
		GuiEditTileEntity editor = forBlock(parent, pos, state, defaultTags(pos, state));
		editor.placeOn(hit.getDirection());
		return editor;
	}

	/** The data of a tile entity that was just placed. */
	public static CompoundTag defaultTags(BlockPos pos, BlockState state) {
		BlockEntity tileEntity = newTileEntity(pos, state);
		return tileEntity == null
			? new CompoundTag()
			: tileEntity.saveWithFullMetadata(Minecraft.getInstance().level.registryAccess());
	}

	/** Turns a new block to the side it is placed on. */
	protected void placeOn(Direction side) {
	}

	/** Whether the block had a tile entity in 1.7.10 but keeps everything in its state now. */
	public static boolean isStateOnly(BlockState state) {
		return state.getBlock() instanceof NoteBlock || state.getBlock() instanceof FlowerPotBlock;
	}

	private static BlockEntity newTileEntity(BlockPos pos, BlockState state) {
		return state.getBlock() instanceof EntityBlock block ? block.newBlockEntity(pos, state) : null;
	}

	/** Replaces what happens on save, normally the block is placed in the world. */
	public GuiEditTileEntity onSave(BiConsumer<BlockState, CompoundTag> save) {
		this.save = save;
		return this;
	}

	@Override
	public void initGui() {
		super.initGui();
		addX = width / 2 - 160;
		addY = height / 2 - 120;
		buttonList.add(new GuiButton(0, width / 2 - 52, height - addY - 22, 50, 20, "Save"));
		buttonList.add(new GuiButton(1, width / 2 + 2, height - addY - 22, 50, 20, "Cancel"));
	}

	protected GuiNamedTextField addField(int x, int y, int fieldWidth, String label, Object value) {
		GuiNamedTextField field = new GuiNamedTextField(x, y, fieldWidth, 10, label);
		field.setText(value.toString());
		textFields.add(field);
		return field;
	}

	protected void addNameField() {
		originalName = name();
		nameField = addField(width / 2 - 50, addY + 30, 100, "Custom Name", originalName);
		colorButton(addX + 220, addY + 25);
	}

	protected String name() {
		return tags.read("CustomName", ComponentSerialization.CODEC, LegacyData.ops()).map(Component::getString).orElse("");
	}

	/** Stores the fields in the tags. */
	protected void update() {
		if (nameField == null || nameField.getText().equals(originalName)) {
			// A name that was not changed keeps its formatting.
			return;
		}

		originalName = nameField.getText();
		if (originalName.isEmpty()) {
			tags.remove("CustomName");
		} else {
			tags.store("CustomName", ComponentSerialization.CODEC, LegacyData.ops(), Component.literal(originalName));
		}
	}

	/** Reads a number, a wrong one shows the error text and counts as the given value. */
	protected <T extends Number> T parse(GuiNamedTextField field, Function<String, T> parser, T wrong) {
		try {
			return parser.apply(field.getText());
		} catch (NumberFormatException e) {
			formatError = true;
			return wrong;
		}
	}

	private void readFields() {
		formatError = false;
		update();
	}

	protected void storeItems() {
		if (items.length == 0) {
			return;
		}

		List<ItemStackWithSlot> filled = new ArrayList<>();
		for (int i = 0; i < items.length; i++) {
			if (!items[i].isEmpty()) {
				filled.add(new ItemStackWithSlot(i, items[i]));
			}
		}

		tags.store(ITEMS, ItemStackWithSlot.CODEC.listOf(), LegacyData.ops(), filled);
		if (!filled.isEmpty()) {
			// The game would replace the items with the loot of a chest nobody opened yet.
			tags.remove("LootTable");
			tags.remove("LootTableSeed");
		}
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		super.actionPerformed(button);
		if (button.id == 0) {
			readFields();
			if (canSave()) {
				storeItems();
				save.accept(state, tags);
				show(parent);
			}
		} else if (button.id == 1) {
			show(parent);
		}
	}

	protected boolean canSave() {
		return true;
	}

	@Override
	protected void keyTyped(char key, int keyCode) {
		super.keyTyped(key, keyCode);
		readFields();
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		readFields();
	}

	protected int debugColor() {
		return -2005401788;
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		if (BaseMod.debugMode) {
			drawRect(addX, addY, width - addX, height - addY, debugColor());
		}

		super.drawScreen(x, y, partial);
		if (formatError) {
			drawString("One of the numbers is formatted wrong", addX, addY, 16711680);
		}
	}

	protected void drawSlot(int index, int left, int top, int x, int y, boolean slot) {
		if (drawEditableStack(items[index], left, top, x, y, slot)) {
			show(new GuiModifySlot(this, items[index], stack -> items[index] = stack));
		}
	}
}
