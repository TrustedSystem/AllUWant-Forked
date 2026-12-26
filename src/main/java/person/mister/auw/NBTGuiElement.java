package person.mister.auw;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

/** A text field or a button with several names that shows one value of an entity. */
class NBTGuiElement {
	private final GuiNamedTextField textField;
	private final GuiButton button;
	private final String[] buttonNames;
	/** Index of the name, -1 for a value that has none. */
	private int buttonIndex;
	private final Predicate<Entity> applies;
	private final Object initialValue;
	private final Function<CompoundTag, String> reader;
	private final BiConsumer<CompoundTag, String> writer;
	/** The value the data has, null if it was not written yet. */
	private String stored;

	private NBTGuiElement(
		GuiNamedTextField textField,
		GuiButton button,
		String[] buttonNames,
		Object initialValue,
		Predicate<Entity> applies,
		Function<CompoundTag, String> reader,
		BiConsumer<CompoundTag, String> writer
	) {
		this.textField = textField;
		this.button = button;
		this.buttonNames = buttonNames;
		this.initialValue = initialValue;
		this.applies = applies;
		this.reader = reader;
		this.writer = writer;
		reset();
	}

	/** The reader and the writer can use other tags than the ones 1.7.10 had. The writer throws for a wrong text. */
	NBTGuiElement(GuiNamedTextField field, Object initialValue, Predicate<Entity> applies, Function<CompoundTag, String> reader, BiConsumer<CompoundTag, String> writer) {
		this(field, null, null, initialValue, applies, reader, writer);
	}

	/** The type of the initial value is the type of the tag. */
	NBTGuiElement(GuiNamedTextField field, Object initialValue, Predicate<Entity> applies, String tag) {
		this(field, initialValue, applies, tags -> read(tags, tag, initialValue), (tags, text) -> write(tags, tag, initialValue, text));
	}

	NBTGuiElement(GuiButton button, String[] names, int initialIndex, Predicate<Entity> applies, Function<CompoundTag, Integer> reader, BiConsumer<CompoundTag, Integer> writer) {
		this(null, button, names, initialIndex, applies, tags -> reader.apply(tags).toString(), (tags, index) -> writer.accept(tags, Integer.parseInt(index)));
	}

	private static String read(CompoundTag tags, String tag, Object initialValue) {
		if (!tags.contains(tag)) {
			return initialValue.toString();
		}

		return switch (initialValue) {
			case Float _, Double _ -> BaseMod.round(tags.getDoubleOr(tag, 0.0), 2);
			case String _ -> tags.getStringOr(tag, "");
			default -> "" + tags.getLongOr(tag, 0L);
		};
	}

	private static void write(CompoundTag tags, String tag, Object initialValue, String text) {
		switch (initialValue) {
			case Byte _ -> tags.putByte(tag, Byte.parseByte(text));
			case Short _ -> tags.putShort(tag, Short.parseShort(text));
			case Integer _ -> tags.putInt(tag, Integer.parseInt(text));
			case Float _ -> tags.putFloat(tag, Float.parseFloat(text));
			case Double _ -> tags.putDouble(tag, Double.parseDouble(text));
			default -> tags.putString(tag, text);
		}
	}

	String value() {
		return textField != null ? textField.getText() : "" + buttonIndex;
	}

	private void show(String value) {
		if (textField != null) {
			textField.setText(value);
			return;
		}

		buttonIndex = Integer.parseInt(value);
		button.displayString = buttonIndex >= 0 && buttonIndex < buttonNames.length ? buttonNames[buttonIndex] : "Other";
	}

	/** Shows the initial value and forgets what the data has. */
	void reset() {
		show(initialValue.toString());
		stored = null;
	}

	/** The next {@link #addToTags} writes the value, for data that does not have it yet. */
	void forgetStored() {
		stored = null;
	}

	void setFromNBT(CompoundTag tags, Entity entity) {
		if (applies.test(entity)) {
			show(reader.apply(tags));
			stored = value();
		}
	}

	/** Writes the value if it was changed, so that a value which is rounded here stays exact. */
	void addToTags(CompoundTag tags, Entity entity) {
		if (applies.test(entity) && !value().equals(stored) && buttonIndex != -1) {
			writer.accept(tags, value());
		}
	}

	/** Call when the data written by {@link #addToTags} is used. */
	void setStored(Entity entity) {
		if (applies.test(entity)) {
			stored = value();
		}
	}

	void actionPerformed(GuiButton pressed) {
		if (pressed == button) {
			show("" + (buttonIndex + 1) % buttonNames.length);
		}
	}
}
