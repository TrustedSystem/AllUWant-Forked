package person.mister.auw.tileEntity;

import static person.mister.auw.Draw.*;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import person.mister.auw.EntityData;
import person.mister.auw.GuiButton;
import person.mister.auw.GuiNamedTextField;
import person.mister.auw.GuiPickEntity;
import person.mister.auw.GuiScrollBox;
import person.mister.auw.LegacyData;

/** Edits spawner blocks and, because they store the same tags, spawner minecarts. */
public class GuiEditSpawner extends GuiEditTileEntity {
	private static final String POTENTIALS = "SpawnPotentials";
	private static final String SPAWN_DATA = "SpawnData";
	private static final String ENTITY = "entity";
	private static final int NEW_WEIGHT = 20;
	private static final String[] LABELS = {
		"Current Spawn Delay", "Min Spawn Delay", "Max Spawn Delay", "Spawn Count", "Max Nearby Entities", "Max Player Distance", "Spawn Range"
	};
	private static final String[] TAGS = {
		"Delay", "MinSpawnDelay", "MaxSpawnDelay", "SpawnCount", "MaxNearbyEntities", "RequiredPlayerRange", "SpawnRange"
	};
	private static final int[] DEFAULTS = {20, 200, 800, 4, 6, 16, 4};

	/** One entity the spawner can create. The data can also hold special spawn rules, they are kept. */
	private static class Potential {
		final CompoundTag data;
		int weight;
		boolean includePos;

		Potential(CompoundTag data, int weight, boolean includePos) {
			this.data = data;
			this.weight = weight;
			this.includePos = includePos;
		}

		CompoundTag entity() {
			return data.getCompoundOrEmpty(ENTITY);
		}

		CompoundTag toSave() {
			CompoundTag saved = data.copy();
			CompoundTag rider = saved.getCompoundOrEmpty(ENTITY);
			Tag pos = rider.get(Entity.TAG_POS);
			for (CompoundTag current = rider; current != null; current = current.getCompound(EntityData.RIDING).orElse(null)) {
				// The game does not spawn an entity whose UUID already exists in the world.
				current.remove(Entity.TAG_UUID);
				current.remove(Entity.TAG_POS);
			}

			CompoundTag entity = EntityData.toPassengers(rider);
			if (includePos && pos != null) {
				entity.put(Entity.TAG_POS, pos);
			}

			saved.put(ENTITY, entity);
			return saved;
		}
	}

	private final List<Potential> entities = new ArrayList<>();
	private final GuiNamedTextField[] fields = new GuiNamedTextField[LABELS.length];
	private final String[] values = new String[LABELS.length];
	private GuiScrollBox entityBox;
	private int selected;
	private GuiNamedTextField weight;
	private GuiButton posDataButton;

	public GuiEditSpawner(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 0);
		for (int i = 0; i < TAGS.length; i++) {
			values[i] = "" + tags.getIntOr(TAGS[i], DEFAULTS[i]);
		}

		ListTag potentials = tags.getListOrEmpty(POTENTIALS);
		potentials.compoundStream().forEach(potential -> addPotential(potential.getCompoundOrEmpty("data"), potential.getIntOr("weight", 1)));
		if (entities.isEmpty()) {
			addPotential(tags.getCompoundOrEmpty(SPAWN_DATA), 1);
		}
	}

	private void addPotential(CompoundTag saved, int weight) {
		CompoundTag entity = saved.getCompoundOrEmpty(ENTITY);
		if (entity.getStringOr(Entity.TAG_ID, "").isEmpty()) {
			return;
		}

		CompoundTag data = saved.copy();
		boolean includePos = entity.contains(Entity.TAG_POS);
		Tag pos = entity.get(Entity.TAG_POS);
		CompoundTag rider = EntityData.fromPassengers(entity);
		if (includePos) {
			rider.put(Entity.TAG_POS, pos);
		} else {
			rider.store(Entity.TAG_POS, Vec3.CODEC, Vec3.atBottomCenterOf(this.pos));
		}

		data.put(ENTITY, rider);
		entities.add(new Potential(data, weight, includePos));
	}

	@Override
	public void initGui() {
		super.initGui();
		selected = Math.clamp(selected, 0, Math.max(0, entities.size() - 1));
		entityBox = new GuiScrollBox(addX + 5, height - addY - 155, 100, 150, entities.size(), 75, 30) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				Potential potential = entities.get(index);
				String type = LegacyData.name(potential.entity().getStringOr(Entity.TAG_ID, ""));
				drawString(fit(type, 72), xPosition + xOffset + 5, yPosition + yOffset + 3, -1);
				drawString("Weight: " + potential.weight, xPosition + xOffset + 5, yPosition + yOffset + 15, -1);
			}

			@Override
			public void moveElement(int from, int to) {
				entities.add(to, entities.remove(from));
				selectEntity();
			}
		};
		entityBox.selected = selected;
		for (int i = 0; i < LABELS.length; i++) {
			fields[i] = addField(addX + 230, addY + 70 + 25 * i, 75, LABELS[i], values[i]);
		}

		buttonList.add(new GuiButton(2, addX + 2, height - addY - 180, 55, 20, "Add Entity"));
		buttonList.add(new GuiButton(3, addX + 59, height - addY - 180, 55, 20, "Remove"));
		buttonList.add(new GuiButton(4, addX + 2, height - addY - 205, 30, 20, "Edit"));
		weight = addField(addX + 34, height - addY - 195, 70, "Weight", "");
		posDataButton = new GuiButton(5, addX + 2, height - addY - 230, 110, 20, "Include Position: no");
		buttonList.add(posDataButton);
		selectEntity();
		formatError = false;
		update();
	}

	private Potential selectedEntity() {
		return entityBox.selected >= 0 && entityBox.selected < entities.size() ? entities.get(entityBox.selected) : null;
	}

	/** Shows the values of the selected entity. */
	private void selectEntity() {
		selected = entityBox.selected;
		Potential entity = selectedEntity();
		if (entity != null) {
			weight.setText("" + entity.weight);
			posDataButton.displayString = "Include Position:" + (entity.includePos ? " yes" : " no");
		}

		getButtonFromId(3).enabled = entity != null;
		getButtonFromId(4).enabled = entity != null;
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		super.actionPerformed(button);
		Potential current = selectedEntity();
		if (button.id == 2) {
			show(new GuiPickEntity(this, null, entity -> {
				CompoundTag data = new CompoundTag();
				data.put(ENTITY, entity);
				entities.add(new Potential(data, NEW_WEIGHT, false));
			}));
		} else if (button.id == 3) {
			entities.remove(current);
			entityBox.remove();
			selectEntity();
		} else if (button.id == 4) {
			show(new GuiPickEntity(this, current.entity().copy(), entity -> current.data.put(ENTITY, entity)));
		} else if (button.id == 5 && current != null) {
			current.includePos = !current.includePos;
			selectEntity();
		}
	}

	@Override
	protected void update() {
		Potential current = selectedEntity();
		if (current == null) {
			formatError = true;
			return;
		}

		int newWeight = parse(weight, Integer::parseInt, current.weight);
		if (newWeight < 1) {
			formatError = true;
		} else {
			current.weight = newWeight;
		}

		int[] numbers = new int[fields.length];
		for (int i = 0; i < fields.length; i++) {
			values[i] = fields[i].getText();
			numbers[i] = parse(fields[i], Short::parseShort, (short)DEFAULTS[i]);
			tags.putShort(TAGS[i], (short)numbers[i]);
		}

		// Min must be less than max.
		formatError |= numbers[1] >= numbers[2];
		ListTag potentials = new ListTag();
		for (Potential entity : entities) {
			CompoundTag potential = new CompoundTag();
			potential.put("data", entity.toSave());
			potential.putInt("weight", entity.weight);
			potentials.add(potential);
		}

		tags.put(POTENTIALS, potentials);
		tags.put(SPAWN_DATA, entities.getFirst().toSave());
	}

	@Override
	protected boolean canSave() {
		return !formatError;
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		int before = entityBox.selected;
		entityBox.mouseClick(x, y);
		if (entityBox.selected != before) {
			selectEntity();
		}

		super.mouseClicked(x, y, button);
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		boolean wrong = formatError;
		formatError = false;
		super.drawScreen(x, y, partial);
		formatError = wrong;
		entityBox.draw(x, y);
		entityBox.update(x, y);
		if (formatError) {
			drawString("One of the numbers is formatted wrong.", addX + 75, addY + 5, 16711680);
		}
	}
}
