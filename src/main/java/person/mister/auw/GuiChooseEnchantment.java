package person.mister.auw;

import static person.mister.auw.Draw.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class GuiChooseEnchantment extends GuiWithTextBoxes {
	private static final int MAX_LEVEL = 255;
	private final Screen parent;
	private final BiConsumer<ItemEnchantments, Boolean> save;
	private final List<Holder<Enchantment>> possibleEnchants = new ArrayList<>();
	private final List<Enchant> enchants = new ArrayList<>();
	private GuiScrollBox enchantListBox;
	private GuiScrollBox enchantsChosenBox;
	private GuiNamedTextField level;
	private boolean formatError;
	private boolean glowie;

	private record Enchant(Holder<Enchantment> enchantment, int level) {
	}

	/** @param save gets the enchantments and if the item has to glow */
	public GuiChooseEnchantment(ItemEnchantments enchantments, boolean glow, Screen parent, BiConsumer<ItemEnchantments, Boolean> save) {
		this.parent = parent;
		this.save = save;
		this.glowie = glow;
		mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(possibleEnchants::add);
		enchantments.entrySet().forEach(entry -> enchants.add(new Enchant(entry.getKey(), entry.getIntValue())));
	}

	private static String name(Holder<Enchantment> enchantment) {
		return enchantment.value().description().getString();
	}

	@Override
	public void initGui() {
		super.initGui();
		int addX = width / 2 - 160;
		int addY = height / 2 - 120;
		buttonList.add(new GuiButton(7200, width / 2 - 50, height - addY - 20, 100, 20, "Done"));
		enchantListBox = new GuiScrollBox(addX, addY, 135, 220, possibleEnchants.size(), 110, 10) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				drawString(name(possibleEnchants.get(index)), xPosition + xOffset + 2, yPosition + yOffset + 1, 16777215);
			}

			@Override
			public void moveElement(int from, int to) {
			}
		};
		enchantListBox.selected = 0;
		enchantsChosenBox = new GuiScrollBox(addX + 140, addY, 100, 220, enchants.size(), 75, 20) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				String str = name(enchants.get(index).enchantment) + " " + enchants.get(index).level;
				if (str.length() > 10) {
					int i = str.indexOf(' ', 5);
					drawString(str.substring(0, i), xPosition + xOffset + 2, yPosition + yOffset + 2, 16777215);
					drawString(str.substring(i + 1), xPosition + xOffset + 2, yPosition + yOffset + 10, 16777215);
				} else {
					drawString(str, xPosition + xOffset + 2, yPosition + yOffset + 2, 16777215);
				}
			}

			@Override
			public void moveElement(int from, int to) {
				enchants.add(to, enchants.remove(from));
			}
		};
		enchantsChosenBox.selected = 0;
		level = new GuiNamedTextField(width - addX - 75, addY + 70, 70, 10, "Enchant Level");
		level.setText("1");
		textFields.add(level);
		buttonList.add(new GuiButton(7201, width - addX - 75, addY, 70, 20, "Add Enchant"));
		buttonList.add(new GuiButton(7202, width - addX - 75, addY + 30, 70, 20, "Remove"));
		buttonList.add(new GuiButton(7203, width - addX - 77, addY + 90, 74, 20, ""));
		updateButtons();
	}

	private void updateButtons() {
		glowie |= !enchants.isEmpty();
		getButtonFromId(7202).enabled = !enchants.isEmpty();
		getButtonFromId(7203).enabled = enchants.isEmpty();
		getButtonFromId(7203).displayString = "Glow: " + (glowie ? "On" : "Off");
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id == 7200) {
			ItemEnchantments.Mutable chosen = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
			enchants.forEach(enchant -> chosen.set(enchant.enchantment, enchant.level));
			save.accept(chosen.toImmutable(), glowie);
			show(parent);
			return;
		} else if (button.id == 7201) {
			try {
				int chosenLevel = Integer.parseInt(level.getText());
				if (chosenLevel < 1 || chosenLevel > MAX_LEVEL) {
					throw new NumberFormatException("Items can't store level " + chosenLevel);
				}

				// An item has every enchantment only once now.
				Holder<Enchantment> chosen = possibleEnchants.get(enchantListBox.selected);
				if (enchants.removeIf(enchant -> enchant.enchantment.equals(chosen))) {
					enchantsChosenBox.remove();
				}

				enchants.add(new Enchant(chosen, chosenLevel));
				enchantsChosenBox.add();
				formatError = false;
			} catch (NumberFormatException e) {
				formatError = true;
			}
		} else if (button.id == 7202) {
			enchants.remove(enchantsChosenBox.selected);
			if (enchants.size() < enchantsChosenBox.selected + 1) {
				enchantsChosenBox.selected = 0;
			}

			if (enchants.isEmpty()) {
				glowie = false;
			}

			enchantsChosenBox.remove();
		} else if (button.id == 7203) {
			glowie = !glowie;
		}

		updateButtons();
		super.actionPerformed(button);
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		enchantListBox.draw(x, y);
		enchantsChosenBox.draw(x, y);
		enchantListBox.update(x, y);
		enchantsChosenBox.update(x, y);
		if (formatError) {
			drawCenteredString("One of the numbers is formated wrong.", width / 2, height - 30, 16755370);
		}

		super.drawScreen(x, y, partial);
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		enchantListBox.mouseClick(x, y);
		enchantsChosenBox.mouseClick(x, y);
	}
}
