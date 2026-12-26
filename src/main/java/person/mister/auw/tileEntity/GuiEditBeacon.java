package person.mister.auw.tileEntity;

import static person.mister.auw.Draw.*;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.block.state.BlockState;
import person.mister.auw.GuiNamedTextField;
import person.mister.auw.GuiScrollBox;

/** The effects have the numbers of 1.7.10, which are one higher than the ones in the registry. */
public class GuiEditBeacon extends GuiEditTileEntity {
	private static final String PRIMARY = "primary_effect";
	private static final String SECONDARY = "secondary_effect";
	private GuiNamedTextField primField;
	private GuiNamedTextField secField;
	private GuiNamedTextField levelsField;
	private GuiScrollBox primaryPotion;
	private GuiScrollBox secondaryPotion;

	public GuiEditBeacon(Screen parent, BlockPos pos, BlockState state, CompoundTag tags) {
		super(parent, pos, state, tags, 0);
	}

	private static MobEffect effect(int number) {
		return BuiltInRegistries.MOB_EFFECT.byId(number - 1);
	}

	private int number(String tag) {
		return tags.read(tag, BuiltInRegistries.MOB_EFFECT.holderByNameCodec())
			.map(holder -> BuiltInRegistries.MOB_EFFECT.getId(holder.value()) + 1)
			.orElse(0);
	}

	private GuiScrollBox effectBox(int x, String tag) {
		GuiScrollBox box = new GuiScrollBox(x, addY, 100, 217, BuiltInRegistries.MOB_EFFECT.size() + 1, 75, 9) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				String text = index == 0 ? "None" : effect(index).getDisplayName().getString();
				drawString(fit(text, 84), xPosition + xOffset + 2, yPosition + yOffset + 1, 16777215);
			}

			@Override
			public void moveElement(int from, int to) {
			}
		};
		box.selected = number(tag);
		return box;
	}

	@Override
	public void initGui() {
		super.initGui();
		primaryPotion = effectBox(addX, PRIMARY);
		secondaryPotion = effectBox(addX + 110, SECONDARY);
		primField = addField(addX + 215, addY + 15, 100, "Primary Effect", primaryPotion.selected);
		secField = addField(addX + 215, addY + 40, 100, "Secondary Effect", secondaryPotion.selected);
		levelsField = addField(addX + 215, addY + 80, 100, "Levels*", tags.getIntOr("Levels", 0));
	}

	private void updateEffect(GuiScrollBox box, GuiNamedTextField field, String tag) {
		int number = parse(field, Integer::parseInt, box.selected);
		if (number < 0 || number >= box.numElements) {
			formatError = true;
			return;
		}

		box.selected = number;
		Holder<MobEffect> effect = number == 0 ? null : BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect(number));
		tags.remove(tag);
		tags.storeNullable(tag, BuiltInRegistries.MOB_EFFECT.holderByNameCodec(), effect);
	}

	@Override
	protected void update() {
		updateEffect(primaryPotion, primField, PRIMARY);
		updateEffect(secondaryPotion, secField, SECONDARY);
		tags.putInt("Levels", parse(levelsField, Integer::parseInt, tags.getIntOr("Levels", 0)));
	}

	private static void click(GuiScrollBox box, GuiNamedTextField field, int x, int y) {
		int before = box.selected;
		box.mouseClick(x, y);
		if (box.selected != before) {
			field.setText("" + box.selected);
		}
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		click(primaryPotion, primField, x, y);
		click(secondaryPotion, secField, x, y);
		super.mouseClicked(x, y, button);
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		primaryPotion.draw(x, y);
		secondaryPotion.draw(x, y);
		primaryPotion.update(x, y);
		secondaryPotion.update(x, y);
		super.drawScreen(x, y, partial);
	}
}
