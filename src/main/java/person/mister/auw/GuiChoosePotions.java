package person.mister.auw;

import static person.mister.auw.Draw.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public class GuiChoosePotions extends GuiWithTextBoxes {
	private static final int MAX_STRENGTH = 256;
	private final Screen parent;
	private final Consumer<List<MobEffectInstance>> save;
	private final List<Holder<MobEffect>> effects = new ArrayList<>();
	private final List<MobEffectInstance> potions;
	private GuiScrollBox potionListBox;
	private GuiScrollBox potionsChosenBox;
	private GuiNamedTextField amplifier;
	private GuiNamedTextField duration;
	private boolean formatError;
	private boolean ticks;
	private boolean ambient;

	public GuiChoosePotions(List<MobEffectInstance> potions, Screen parent, Consumer<List<MobEffectInstance>> save) {
		this.potions = new ArrayList<>(potions);
		this.parent = parent;
		this.save = save;
		BuiltInRegistries.MOB_EFFECT.listElements().forEach(effects::add);
	}

	@Override
	public void initGui() {
		super.initGui();
		int addX = width / 2 - 160;
		int addY = height / 2 - 120;
		buttonList.add(new GuiButton(7200, width / 2 - 50, height - addY - 20, 100, 20, "Save"));
		potionListBox = new GuiScrollBox(addX, addY + 30, 100, 210, effects.size(), 75, 9) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				String name = effects.get(index).value().getDisplayName().getString();
				drawString(fit(name, 84), xPosition + xOffset + 2, yPosition + yOffset + 1, 16777215);
			}

			@Override
			public void moveElement(int from, int to) {
			}
		};
		potionsChosenBox = new GuiScrollBox(addX + 105, addY + 30, 215, 185, potions.size(), 190, 12) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				MobEffectInstance potion = potions.get(index);
				String text = potion.getEffect().value().getDisplayName().getString() + " " + (potion.getAmplifier() + 1);
				if (ticks) {
					text += " For " + potion.getDuration() + " Ticks, Ambient: " + potion.isAmbient();
				} else {
					String time = potion.isInfiniteDuration() ? "∞" : StringUtil.formatTickDuration(potion.getDuration(), 20.0F);
					text += " " + time + " Ambient: " + potion.isAmbient();
				}

				drawString(text, xPosition + xOffset + 2, yPosition + yOffset + 2, 16777215);
			}

			@Override
			public void moveElement(int from, int to) {
				potions.add(to, potions.remove(from));
			}
		};
		potionListBox.selected = 0;
		potionsChosenBox.selected = 0;
		amplifier = new GuiNamedTextField(addX + 1, addY + 13, 50, 10, "Strength");
		duration = new GuiNamedTextField(addX + 56, addY + 13, 50, 10, "Duration");
		amplifier.setText("1");
		duration.setText("0:50");
		textFields.add(amplifier);
		textFields.add(duration);
		ambient = false;
		buttonList.add(new GuiButton(7205, addX + 108, addY + 5, 62, 20, "Ambient: No"));
		buttonList.add(new GuiButton(7201, addX + 220, addY + 5, 25, 20, "Add"));
		buttonList.add(new GuiButton(7202, addX + 247, addY + 5, 41, 20, "Remove"));
		buttonList.add(new GuiButton(7203, addX + 290, addY + 5, 30, 20, "Edit"));
		ticks = false;
		buttonList.add(new GuiButton(7204, addX + 182, addY + 5, 30, 20, "time"));
		updateButtons();
	}

	private void updateButtons() {
		getButtonFromId(7202).enabled = !potions.isEmpty();
		getButtonFromId(7203).enabled = !potions.isEmpty();
	}

	/** Reads the fields, throws if one of them is wrong. */
	private MobEffectInstance getPotion(boolean visible, boolean showIcon) {
		int strength = Integer.parseInt(amplifier.getText());
		if (strength < 1 || strength > MAX_STRENGTH) {
			throw new NumberFormatException("Potions can't store strength " + strength);
		}

		return new MobEffectInstance(effects.get(potionListBox.selected), parseTime(duration.getText()), strength - 1, ambient, visible, showIcon);
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id == 7200) {
			save.accept(potions);
			show(parent);
			return;
		} else if (button.id == 7201) {
			try {
				potions.add(getPotion(true, true));
				potionsChosenBox.add();
				formatError = false;
			} catch (ArithmeticException | NumberFormatException e) {
				formatError = true;
			}

			updateButtons();
		} else if (button.id == 7202) {
			potions.remove(potionsChosenBox.selected);
			potionsChosenBox.remove();
			updateButtons();
		} else if (button.id == 7203) {
			MobEffectInstance potion = potions.get(potionsChosenBox.selected);
			if (button.displayString.equals("Edit")) {
				amplifier.setText("" + (potion.getAmplifier() + 1));
				duration.setText(ticks ? "" + potion.getDuration() : formatTime(potion.getDuration()));
				potionListBox.selected = effects.indexOf(potion.getEffect());
				ambient = potion.isAmbient();
				getButtonFromId(7205).displayString = "Ambient: " + (ambient ? "Yes" : "No");
				button.displayString = "Done";
			} else {
				try {
					potions.set(potionsChosenBox.selected, getPotion(potion.isVisible(), potion.showIcon()));
					button.displayString = "Edit";
					formatError = false;
				} catch (ArithmeticException | NumberFormatException e) {
					formatError = true;
				}
			}
		} else if (button.id == 7204) {
			ticks = !ticks;
			button.displayString = ticks ? "ticks" : "time";
			try {
				int length = parseTime(duration.getText());
				duration.setText(ticks ? "" + length : formatTime(length));
			} catch (ArithmeticException | NumberFormatException e) {
				// The text stays as it is until it is used.
			}
		} else if (button.id == 7205) {
			ambient = !ambient;
			button.displayString = "Ambient: " + (ambient ? "Yes" : "No");
		}

		super.actionPerformed(button);
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		super.drawScreen(x, y, partial);
		potionsChosenBox.draw(x, y);
		potionListBox.draw(x, y);
		potionsChosenBox.update(x, y);
		potionListBox.update(x, y);
		if (formatError) {
			drawCenteredString("One of the numbers is formated wrong.", width / 2, height - 30, 16755370);
		}
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		potionsChosenBox.mouseClick(x, y);
		potionListBox.mouseClick(x, y);
		super.mouseClicked(x, y, button);
	}

	/** Infinite effects have a duration of -1, which stays readable for {@link #parseTime}. */
	private static String formatTime(int ticks) {
		return ticks < 0 ? "" + ticks : ticks / 1200 + ":" + ticks / 20 % 60;
	}

	private static int parseTime(String time) {
		if (time.indexOf(':') == -1) {
			return Integer.parseInt(time);
		}

		String[] parts = time.split(":", 2);
		int minutes = parts[0].isEmpty() ? 0 : Integer.parseInt(parts[0]);
		int seconds = parts[1].isEmpty() ? 0 : Integer.parseInt(parts[1]);
		return Math.addExact(Math.multiplyExact(minutes, 1200), Math.multiplyExact(seconds, 20));
	}
}
