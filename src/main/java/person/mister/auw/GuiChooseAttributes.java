package person.mister.auw;

import static person.mister.auw.Draw.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public class GuiChooseAttributes extends GuiWithTextBoxes {
	private static final int UUID_LENGTH = 36;
	private final Screen parent;
	private final Consumer<ItemAttributeModifiers> save;
	private final List<Holder<Attribute>> attributeTypes = new ArrayList<>();
	private final List<ItemAttributeModifiers.Entry> attributes;
	private int formatError = 0;
	private GuiScrollBox attributeListBox;
	private GuiScrollBox attributeChosenBox;
	private GuiNamedTextField name;
	private GuiNamedTextField amount;
	private int operation = 0;
	private GuiNamedTextField uuidMost;
	private GuiNamedTextField uuidLeast;

	public GuiChooseAttributes(ItemAttributeModifiers attributes, Screen parent, Consumer<ItemAttributeModifiers> save) {
		this.attributes = new ArrayList<>(attributes.modifiers());
		this.parent = parent;
		this.save = save;
		BuiltInRegistries.ATTRIBUTE.listElements().forEach(attributeTypes::add);
	}

	static String attributeName(Holder<Attribute> attribute) {
		return Component.translatable(attribute.value().getDescriptionId()).getString();
	}

	/** Modifiers have an id instead of a name and an UUID now, so it is made of both: name/uuid. */
	static Identifier modifierId(String name, UUID uuid) {
		String path = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.:/-]", "_");
		Identifier id = name.isBlank() ? null : Identifier.tryParse(uuid == null ? path : path + "/" + uuid);
		if (id == null) {
			throw new NumberFormatException("Must have a name!");
		}

		return id;
	}

	private static UUID modifierUuid(Identifier id) {
		String path = id.getPath();
		int start = path.length() - UUID_LENGTH;
		try {
			return start > 0 && path.charAt(start - 1) == '/' ? UUID.fromString(path.substring(start)) : null;
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	static String modifierName(Identifier id) {
		String name = id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) ? id.getPath() : id.toString();
		return modifierUuid(id) == null ? name : name.substring(0, name.length() - UUID_LENGTH - 1);
	}

	/** Operations 1 and 2 are entered in percent. */
	static double parseAmount(String text, int operation) {
		double amount = Double.parseDouble(text);
		if (!Double.isFinite(amount)) {
			throw new NumberFormatException(text);
		}

		return operation == 0 ? amount : amount / 100.0;
	}

	@Override
	public void initGui() {
		super.initGui();
		int addX = width / 2 - 160;
		int addY = height / 2 - 120;
		buttonList.add(new GuiButton(0, width / 2 - 50, height - addY - 20, 100, 20, "Done"));
		attributeListBox = new GuiScrollBox(addX + 5, addY + 5, 120, 200, attributeTypes.size(), 95, 20) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				drawString(fit(attributeName(attributeTypes.get(index)), 98), xPosition + xOffset + 2, yPosition + yOffset + 2, 16777215);
			}

			@Override
			public void moveElement(int from, int to) {
			}
		};
		attributeListBox.selected = 0;
		attributeChosenBox = new GuiScrollBox(addX + 128, addY + 5, 130, 200, attributes.size(), 103, 25) {
			@Override
			public void drawElement(int index, int xOffset, int yOffset) {
				ItemAttributeModifiers.Entry entry = attributes.get(index);
				AttributeModifier modifier = entry.modifier();
				drawString(fit(modifierName(modifier.id()), 106), xPosition + xOffset + 2, yPosition + yOffset + 2, 16777215);
				String str = "";
				if (modifier.amount() != 0.0) {
					boolean plus = modifier.amount() > 0.0;
					double shown = Math.abs(modifier.operation().id() == 0 ? modifier.amount() : modifier.amount() * 100.0);
					str = (plus ? ChatFormatting.BLUE : ChatFormatting.RED)
						+ Component.translatable(
							"attribute.modifier." + (plus ? "plus." : "take.") + modifier.operation().id(),
							ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(shown),
							attributeName(entry.attribute())
						).getString();
				}

				drawString(fit(str, 96), xPosition + 12, yPosition + yOffset + 12, 16777215);
			}

			@Override
			public void moveElement(int from, int to) {
				attributes.add(to, attributes.remove(from));
			}
		};
		attributeChosenBox.selected = 0;
		buttonList.add(new GuiButton(1, width - addX - 55, addY + 5, 50, 20, "Add"));
		buttonList.add(new GuiButton(2, width - addX - 55, addY + 30, 50, 20, "Remove"));
		name = new GuiNamedTextField(width - addX - 55, addY + 65, 50, 10, "Name");
		amount = new GuiNamedTextField(width - addX - 55, addY + 90, 50, 10, "Amount");
		amount.setText("0");
		name.setText("My Modifier");
		textFields.add(name);
		textFields.add(amount);
		buttonList.add(new GuiButton(3, width - addX - 61, addY + 105, 62, 20, "Operation: " + operation));
		uuidMost = new GuiNamedTextField(width - addX - 55, addY + 140, 50, 10, "UUID most");
		uuidLeast = new GuiNamedTextField(width - addX - 55, addY + 165, 50, 10, "UUID least");
		setUuid(UUID.randomUUID());
		textFields.add(uuidMost);
		textFields.add(uuidLeast);
		buttonList.add(new GuiButton(4, width - addX - 61, addY + 180, 62, 20, "Edit"));
		updateButtons();
	}

	private void updateButtons() {
		getButtonFromId(2).enabled = getButtonFromId(4).enabled = !attributes.isEmpty();
	}

	/** Vanilla modifiers have only a name, for them both fields stay empty. */
	private void setUuid(UUID uuid) {
		uuidMost.setText(uuid == null ? "" : "" + uuid.getMostSignificantBits());
		uuidLeast.setText(uuid == null ? "" : "" + uuid.getLeastSignificantBits());
	}

	/** Reads the fields, throws if one of them is wrong. */
	private ItemAttributeModifiers.Entry getAttribute(EquipmentSlotGroup slot) {
		UUID uuid = uuidMost.getText().isEmpty() && uuidLeast.getText().isEmpty()
			? null
			: new UUID(Long.parseLong(uuidMost.getText()), Long.parseLong(uuidLeast.getText()));
		AttributeModifier modifier = new AttributeModifier(
			modifierId(name.getText(), uuid), parseAmount(amount.getText(), operation), AttributeModifier.Operation.values()[operation]
		);
		return new ItemAttributeModifiers.Entry(attributeTypes.get(attributeListBox.selected), modifier, slot);
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id == 0) {
			save.accept(new ItemAttributeModifiers(List.copyOf(attributes)));
			show(parent);
		} else if (button.id == 1) {
			try {
				attributes.add(getAttribute(EquipmentSlotGroup.ANY));
				attributeChosenBox.add();
				setUuid(UUID.randomUUID());
				formatError = 0;
			} catch (NumberFormatException e) {
				formatError = 1;
			}

			updateButtons();
		} else if (button.id == 2) {
			attributes.remove(attributeChosenBox.selected);
			attributeChosenBox.remove();
			updateButtons();
		} else if (button.id == 3) {
			operation = (operation + 1) % 3;
			button.displayString = "Operation: " + operation;
		} else if (button.id == 4) {
			ItemAttributeModifiers.Entry entry = attributes.get(attributeChosenBox.selected);
			if (button.displayString.equals("Edit")) {
				AttributeModifier modifier = entry.modifier();
				name.setText(modifierName(modifier.id()));
				operation = modifier.operation().id();
				getButtonFromId(3).displayString = "Operation: " + operation;
				attributeListBox.selected = attributeTypes.indexOf(entry.attribute());
				amount.setText(BaseMod.round(operation == 0 ? modifier.amount() : modifier.amount() * 100.0, 3));
				setUuid(modifierUuid(modifier.id()));
				button.displayString = "Done";
			} else {
				try {
					attributes.set(attributeChosenBox.selected, getAttribute(entry.slot()));
					setUuid(UUID.randomUUID());
					formatError = 0;
					button.displayString = "Edit";
				} catch (NumberFormatException e) {
					formatError = 1;
				}
			}
		}
	}

	@Override
	public void drawScreen(int x, int y, float partial) {
		attributeListBox.draw(x, y);
		attributeListBox.update(x, y);
		attributeChosenBox.draw(x, y);
		attributeChosenBox.update(x, y);
		if (formatError > 0) {
			drawCenteredString("One of the numbers formatted wrong", width / 2, height - 25, 16711680);
		}

		super.drawScreen(x, y, partial);
	}

	@Override
	protected void mouseClicked(int x, int y, int button) {
		attributeListBox.mouseClick(x, y);
		attributeChosenBox.mouseClick(x, y);
		super.mouseClicked(x, y, button);
	}
}
