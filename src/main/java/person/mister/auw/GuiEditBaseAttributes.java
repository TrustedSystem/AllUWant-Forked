package person.mister.auw;

import static person.mister.auw.Draw.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public class GuiEditBaseAttributes extends GuiWithTextBoxes {
	private final Screen parent;
	private final Consumer<List<AttributeInstance.Packed>> save;
	private final List<AttributeInstance> attributes = new ArrayList<>();
	private int addX;
	private int addY;
	private int formatError = 0;
	private int selected = 0;
	private GuiNamedTextField base;
	private GuiNamedTextField modName;
	private GuiNamedTextField modValue;
	private int modOperation;
	private GuiScrollBox attributeBox;
	private List<AttributeModifier> modifiers = new ArrayList<>();
	private GuiScrollBox modifierBox;

	/** @param entity a copy of the edited entity that is not in the world, its attributes are changed */
	public GuiEditBaseAttributes(LivingEntity entity, Screen parent, Consumer<List<AttributeInstance.Packed>> save) {
		this.parent = parent;
		this.save = save;
		AttributeMap map = entity.getAttributes();
		BuiltInRegistries.ATTRIBUTE.listElements().filter(map::hasAttribute).forEach(attribute -> attributes.add(map.getInstance(attribute)));
	}

	@Override
	public void initGui() {
		super.initGui();
		addX = width / 2 - 160;
		addY = height / 2 - 120;
		buttonList.add(new GuiButton(0, width / 2 - 50, height - addY - 20, 100, 20, "Done"));
		attributeBox = new GuiScrollBox(addX + 5, addY + 5, 140, 210, attributes.size(), 115, 35) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				AttributeInstance attribute = attributes.get(index);
				int left = xPosition + xOffset + 2;
				drawString(fit(GuiChooseAttributes.attributeName(attribute.getAttribute()), 118), left, yPosition + yOffset + 3, 16777215);
				String text = "Base: " + BaseMod.round(attribute.getBaseValue(), 3) + ", " + attribute.getModifiers().size() + " Modifiers";
				drawString(text, left, yPosition + yOffset + 13, 16777215);
				drawString("Total: " + BaseMod.round(attribute.getValue(), 3), left, yPosition + yOffset + 23, 16777215);
			}

			@Override
			public void moveElement(int from, int to) {
			}
		};
		attributeBox.selected = 0;
		modifierBox = new GuiScrollBox(addX + 150, addY + 5, 100, 210, modifiers.size(), 75, 25) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				AttributeModifier modifier = modifiers.get(index);
				String name = GuiChooseAttributes.modifierName(modifier.id());
				drawString(fit(name, 78), xPosition + xOffset + 2, yPosition + yOffset + 2, 16777215);
				String str = "";
				if (modifier.amount() != 0.0) {
					boolean plus = modifier.amount() > 0.0;
					boolean percent = modifier.operation().id() != 0;
					double shown = Math.abs(percent ? modifier.amount() * 100.0 : modifier.amount());
					str = (plus ? ChatFormatting.BLUE + "+" : ChatFormatting.RED + "-") + BaseMod.round(shown, 3) + (percent ? "%" : "");
				}

				drawString(str, xPosition + 12, yPosition + yOffset + 12, 16777215);
			}

			@Override
			public void moveElement(int from, int to) {
				modifiers.add(to, modifiers.remove(from));
			}
		};
		modifierBox.selected = 0;
		buttonList.add(new GuiButton(1, addX + 253, addY + 50, 23, 20, "Add"));
		buttonList.add(new GuiButton(2, addX + 278, addY + 50, 40, 20, "Remove"));
		buttonList.add(new GuiButton(3, addX + 253, addY + 72, 66, 20, "Edit"));
		modName = new GuiNamedTextField(addX + 253, addY + 106, 66, 10, "Name");
		modValue = new GuiNamedTextField(addX + 253, addY + 130, 66, 10, "Amount");
		modName.setText("My Modifier");
		modValue.setText("0");
		textFields.add(modName);
		textFields.add(modValue);
		modOperation = 0;
		buttonList.add(new GuiButton(4, addX + 253, addY + 142, 66, 20, "Operation: 0"));
		base = new GuiNamedTextField(addX + 253, addY + 15, 66, 10, "Base:");
		textFields.add(base);
		selected = -1;
		update();
	}

	private void updateButtons() {
		getButtonFromId(2).enabled = getButtonFromId(3).enabled = !modifiers.isEmpty();
	}

	/** Shows a newly selected attribute, or puts what was entered into the selected one. */
	private void update() {
		if (attributeBox.selected != selected) {
			selected = attributeBox.selected;
			AttributeInstance attribute = attributes.get(selected);
			modifiers = new ArrayList<>(attribute.getModifiers());
			modifierBox.numElements = modifiers.size();
			modifierBox.selected = modifiers.isEmpty() ? -1 : 0;
			updateButtons();
			getButtonFromId(3).displayString = "Edit";
			base.setText(BaseMod.round(attribute.getBaseValue(), 3));
			return;
		}

		AttributeInstance attribute = attributes.get(selected);
		attribute.removeModifiers();
		modifiers.forEach(attribute::addPermanentModifier);
		try {
			attribute.setBaseValue(GuiChooseAttributes.parseAmount(base.getText(), 0));
			formatError = 0;
		} catch (NumberFormatException e) {
			formatError = 1;
		}
	}

	private AttributeModifier getModifier(Identifier id) {
		double amount = GuiChooseAttributes.parseAmount(modValue.getText(), modOperation);
		return new AttributeModifier(id, amount, AttributeModifier.Operation.values()[modOperation]);
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		super.actionPerformed(button);
		if (button.id == 0) {
			update();
			save.accept(attributes.stream().map(AttributeInstance::pack).toList());
			show(parent);
		} else if (button.id == 1) {
			try {
				modifiers.add(getModifier(GuiChooseAttributes.modifierId(modName.getText(), UUID.randomUUID())));
				modifierBox.add();
				updateButtons();
				formatError = 0;
			} catch (NumberFormatException e) {
				formatError = 1;
			}
		} else if (button.id == 2) {
			modifiers.remove(modifierBox.selected);
			modifierBox.remove();
			updateButtons();
		} else if (button.id == 3) {
			AttributeModifier modifier = modifiers.get(modifierBox.selected);
			String name = GuiChooseAttributes.modifierName(modifier.id());
			if (button.displayString.equals("Edit")) {
				modName.setText(name);
				modOperation = modifier.operation().id();
				modValue.setText("" + (modOperation == 0 ? modifier.amount() : modifier.amount() * 100.0));
				getButtonFromId(4).displayString = "Operation: " + modOperation;
				button.displayString = "Done";
			} else {
				try {
					boolean renamed = !modName.getText().equals(name);
					Identifier id = renamed ? GuiChooseAttributes.modifierId(modName.getText(), UUID.randomUUID()) : modifier.id();
					modifiers.set(modifierBox.selected, getModifier(id));
					formatError = 0;
				} catch (NumberFormatException e) {
					formatError = 1;
				}

				button.displayString = "Edit";
			}
		} else if (button.id == 4) {
			modOperation = (modOperation + 1) % 3;
			button.displayString = "Operation: " + modOperation;
		}
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		attributeBox.draw(x, y);
		attributeBox.update(x, y);
		modifierBox.draw(x, y);
		modifierBox.update(x, y);
		if (formatError > 0) {
			drawCenteredString("One of the numbers formatted wrong", width / 2, height - 25, 16711680);
		}

		drawString("Modifiers:", addX + 263, addY + 40, 16777215);
		super.drawScreen(x, y, partial);
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		super.mouseClicked(x, y, button);
		attributeBox.mouseClick(x, y);
		modifierBox.mouseClick(x, y);
		update();
	}

	@Override
	protected void keyTyped(char character, int key) {
		super.keyTyped(character, key);
		update();
	}
}
