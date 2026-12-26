package person.mister.auw.tileEntity;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import person.mister.auw.GuiButton;
import person.mister.auw.GuiNamedTextField;
import person.mister.auw.LegacyData;

public class GuiFullyEditSign extends GuiEditTileEntity {
	private static final int LINES = 4;
	private static final String FRONT_TEXT = "front_text";
	private static final String[] DIRECTIONS = {
		"South", "South-Southwest", "Southwest", "West-Southwest", "West", "West-Northwest", "Northwest", "North-Northwest",
		"North", "North-Northeast", "Northeast", "East-Northeast", "East", "East-Southeast", "Southeast", "South-Southeast"
	};
	private static final String[] DIRECTIONS_WALL = {"?", "?", "?", "North", "South", "West", "East", "?"};
	private final GuiNamedTextField[] lineFields = new GuiNamedTextField[LINES];
	private SignText text;
	private boolean onFloor;
	private GuiButton wallSign;
	private GuiButton direction;
	private int dirWall;
	private int dirFloor;

	public GuiFullyEditSign(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 0);
		text = tags.read(FRONT_TEXT, SignText.CODEC, LegacyData.ops()).orElse(SignText.EMPTY);
		onFloor = state.hasProperty(BlockStateProperties.ROTATION_16);
		dirFloor = Mth.floor((mc.player.getYRot() + 180.0F) * 16.0F / 360.0F + 0.5) & 15;
		if (onFloor) {
			dirFloor = state.getValue(BlockStateProperties.ROTATION_16);
		} else {
			dirWall = state.getValue(BlockStateProperties.HORIZONTAL_FACING).get3DDataValue();
		}
	}

	@Override
	protected void placeOn(Direction side) {
		onFloor = side == Direction.UP;
		dirFloor = Mth.floor((mc.player.getYRot() + 180.0F) * 16.0F / 360.0F + 0.5) & 15;
		dirWall = side.get3DDataValue();
	}

	@Override
	public void initGui() {
		super.initGui();
		for (int i = 0; i < LINES; i++) {
			lineFields[i] = addField(width / 2 - 50, addY + 30 + 25 * i, 100, "Line " + (i + 1), text.getMessages(false).get(i).getString());
		}

		wallSign = new GuiButton(2, width / 2 - 60, addY + 130, 120, 20, "");
		direction = new GuiButton(3, width / 2 - 60, addY + 155, 120, 20, "");
		buttonList.add(wallSign);
		buttonList.add(direction);
		colorButton(addX + 220, addY + 25);
		updateButtons();
	}

	private void updateButtons() {
		wallSign.displayString = onFloor ? "Floor" : "Wall";
		direction.displayString = onFloor
			? DIRECTIONS[dirFloor] + " (" + dirFloor + ")"
			: DIRECTIONS_WALL[dirWall] + " (" + dirWall + ")";
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		super.actionPerformed(button);
		if (button.id == 2) {
			onFloor = !onFloor;
		} else if (button.id == 3 && onFloor) {
			dirFloor = (dirFloor + 1) % DIRECTIONS.length;
		} else if (button.id == 3) {
			dirWall = (dirWall + 1) % DIRECTIONS_WALL.length;
		}

		updateButtons();
	}

	/** The standing or the hanging sign of the same wood for the floor or the wall. */
	private BlockState block() {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		String path = id.getPath().replace("wall_", "");
		if (!onFloor) {
			path = path.replaceFirst("(hanging_)?sign$", "wall_$0");
		}

		return BuiltInRegistries.BLOCK.getValue(id.withPath(path)).withPropertiesOf(state);
	}

	@Override
	protected void update() {
		SignText.Mutable changed = text.asMutable();
		for (int i = 0; i < LINES; i++) {
			// Lines that were not changed keep their formatting.
			if (!lineFields[i].getText().equals(text.getMessages(false).get(i).getString())) {
				changed.setLine(i, Component.literal(lineFields[i].getText()));
			}
		}

		text = changed.asImmutable();
		tags.store(FRONT_TEXT, SignText.CODEC, LegacyData.ops(), text);
		state = block();
		if (onFloor) {
			state = state.setValue(BlockStateProperties.ROTATION_16, dirFloor);
		} else {
			// 1.7.10 drew signs with the metadata of no wall like the ones that face south.
			Direction side = dirWall >= 2 && dirWall <= 5 ? Direction.from3DDataValue(dirWall) : Direction.SOUTH;
			state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, side);
		}
	}

	@Override
	protected int debugColor() {
		return 444071799;
	}
}
