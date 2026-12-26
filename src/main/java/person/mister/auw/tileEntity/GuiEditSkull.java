package person.mister.auw.tileEntity;

import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiButton;
import person.mister.auw.GuiNamedTextField;
import person.mister.auw.LegacyData;

public class GuiEditSkull extends GuiEditTileEntity {
	private static final int PLAYER = 3;
	private static final int ON_FLOOR = 1;
	private static final int MAX_PLAYER_NAME = 16;
	/** The last two came after 1.7.10, without them editing such a head would turn it into another one. */
	private static final String[] TYPES = {"Skeleton", "Wither", "Zombie", "Player", "Creeper", "Skeleton 2", "Dragon", "Piglin"};
	private static final List<Block> FLOOR_BLOCKS = List.of(
		Blocks.SKELETON_SKULL, Blocks.WITHER_SKELETON_SKULL, Blocks.ZOMBIE_HEAD, Blocks.PLAYER_HEAD,
		Blocks.CREEPER_HEAD, Blocks.SKELETON_SKULL, Blocks.DRAGON_HEAD, Blocks.PIGLIN_HEAD
	);
	private static final List<Block> WALL_BLOCKS = List.of(
		Blocks.SKELETON_WALL_SKULL, Blocks.WITHER_SKELETON_WALL_SKULL, Blocks.ZOMBIE_WALL_HEAD, Blocks.PLAYER_WALL_HEAD,
		Blocks.CREEPER_WALL_HEAD, Blocks.SKELETON_WALL_SKULL, Blocks.DRAGON_WALL_HEAD, Blocks.PIGLIN_WALL_HEAD
	);
	private static final String[] DIRECTIONS = {
		"North", "North-Northeast", "Northeast", "East-Northeast", "East", "East-Southeast", "Southeast", "South-Southeast",
		"South", "South-Southwest", "Southwest", "West-Southwest", "West", "West-Northwest", "Northwest", "North-Northwest"
	};
	private String originalName;
	private String name;
	private GuiNamedTextField nameField;
	private GuiButton typeButton;
	private GuiButton rotButton;
	private GuiButton dataButton;
	private int type;
	private int rot;
	/** Side of the block it is attached to, 1 is the floor. */
	private int metadata;

	public GuiEditSkull(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 0);
		if (state.getBlock() instanceof WallSkullBlock) {
			metadata = state.getValue(WallSkullBlock.FACING).get3DDataValue();
			type = WALL_BLOCKS.indexOf(state.getBlock());
		} else {
			metadata = ON_FLOOR;
			rot = state.getValue(SkullBlock.ROTATION);
			type = FLOOR_BLOCKS.indexOf(state.getBlock());
		}

		originalName = tags.read("profile", ResolvableProfile.CODEC, LegacyData.ops()).flatMap(ResolvableProfile::name).orElse("");
		name = originalName;
	}

	@Override
	protected void placeOn(Direction side) {
		metadata = side.get3DDataValue();
		rot = metadata == ON_FLOOR ? Mth.floor(mc.player.getYRot() * 16.0F / 360.0F + 0.5) & 15 : 0;
	}

	@Override
	public void initGui() {
		super.initGui();
		nameField = addField(width / 2 - 60, addY + 30, 120, "Player Name", name);
		nameField.setMaxLength(MAX_PLAYER_NAME);
		typeButton = new GuiButton(2, width / 2 - 60, addY + 55, 120, 20, "");
		rotButton = new GuiButton(3, width / 2 - 60, addY + 80, 120, 20, "");
		dataButton = new GuiButton(4, width / 2 - 60, addY + 105, 120, 20, "");
		buttonList.add(typeButton);
		buttonList.add(rotButton);
		buttonList.add(dataButton);
		colorButton(addX + 225, addY + 25);
		updateButtons();
	}

	private void updateButtons() {
		nameField.setEnabled(type == PLAYER);
		typeButton.displayString = TYPES[type] + " (" + type + ")";
		rotButton.displayString = DIRECTIONS[rot] + " (" + rot + ")";
		dataButton.displayString = "Metadata*: " + metadata;
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		super.actionPerformed(button);
		switch (button.id) {
			case 2 -> type = (type + 1) % TYPES.length;
			case 3 -> rot = (rot + 1) % DIRECTIONS.length;
			case 4 -> metadata = (metadata + 1) % 8;
			default -> {
			}
		}

		updateButtons();
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		if (!nameField.getEnabled()) {
			nameField.setFocused(false);
		}
	}

	@Override
	protected void update() {
		name = nameField.getText();
		if (!name.equals(originalName)) {
			// A profile that was not changed keeps its skin.
			originalName = name;
			tags.remove("profile");
			if (!name.isEmpty()) {
				tags.store("profile", ResolvableProfile.CODEC, LegacyData.ops(), ResolvableProfile.createUnresolved(name));
			}
		}

		boolean powered = state.getValue(AbstractSkullBlock.POWERED);
		if (metadata == ON_FLOOR) {
			state = FLOOR_BLOCKS.get(type).defaultBlockState().setValue(SkullBlock.ROTATION, rot);
		} else {
			// 1.7.10 drew skulls with the metadata of no wall like the ones that face east.
			Direction side = metadata >= 2 && metadata <= 5 ? Direction.from3DDataValue(metadata) : Direction.EAST;
			state = WALL_BLOCKS.get(type).defaultBlockState().setValue(WallSkullBlock.FACING, side);
		}

		state = state.setValue(AbstractSkullBlock.POWERED, powered);
	}
}
