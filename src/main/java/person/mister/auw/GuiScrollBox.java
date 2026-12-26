package person.mister.auw;

import static person.mister.auw.Draw.*;

/** Scrolling list or grid whose elements can be selected and dragged to another place. */
public abstract class GuiScrollBox {
	protected int xWidth;
	protected int yHeight;
	public int xPosition;
	public int yPosition;
	public double scroll;
	public int numElements;
	public int elementWidth;
	public int elementHeight;
	public int elementsPerLine;
	public int selected = -1;
	public boolean scrolling;
	public int dragged = -1;
	public int dragYOffset;
	public int dragXOffset;
	public int dragDelay;

	public GuiScrollBox(int xPosition, int yPosition, int width, int height, int numElements, int elementWidth, int elementHeight) {
		this.xWidth = width;
		this.yHeight = height;
		this.xPosition = xPosition;
		this.yPosition = yPosition;
		this.numElements = numElements;
		this.elementWidth = elementWidth;
		this.elementHeight = elementHeight;
		this.elementsPerLine = Math.max(1, (width - 20) / elementWidth);
	}

	/** Pixels the content is moved up at the lowest scroll position. */
	private int scrollRange() {
		return elementHeight * (numElements / elementsPerLine);
	}

	private double scrollStep() {
		return yHeight / ((double)scrollRange() + yHeight);
	}

	private boolean canDropAt(int x, int y) {
		return dragged > -1
			&& dragDelay == 0
			&& dragged < numElements
			&& x >= xPosition
			&& y >= yPosition
			&& x < xPosition + xWidth - 25
			&& y < yPosition + yHeight;
	}

	private int elementAt(int x, int y) {
		return (y - yPosition + (int)(scroll * scrollRange())) / elementHeight * elementsPerLine + (x - xPosition) / elementWidth;
	}

	private boolean isInView(int index) {
		int top = index / elementsPerLine * elementHeight;
		return top <= scroll * scrollRange() + yHeight - elementHeight && top >= scroll * scrollRange();
	}

	private void drawFrame(int left, int top, int color) {
		drawRect(left, top - 2, left + elementWidth + 5, top + elementHeight + 2, 0xFF000000 | color);
		drawRect(left + 1, top - 1, left + elementWidth + 4, top + elementHeight + 1, 0xFF000000);
	}

	public void draw(int x, int y) {
		drawGradientRect(xPosition, yPosition, xPosition + xWidth, yPosition + yHeight, -1072689136, -804253680);
		drawSprite("widget/button", xPosition + xWidth - 20, yPosition + (int)(scroll * (yHeight - 20)), 20, 20);
		if (canDropAt(x, y) && elementAt(x, y) < numElements) {
			int scrollOffset = (int)(scroll * scrollRange());
			int yOffset = y - yPosition - (y - yPosition + scrollOffset) % elementHeight;
			int xOffset = x - xPosition - (x - xPosition) % elementWidth;
			drawFrame(xPosition + xOffset, yPosition + yOffset, 0xFF0000);
		}

		for (int i = 0; i < numElements; i++) {
			if (i != selected && isInView(i)) {
				drawElement(i, i % elementsPerLine * elementWidth, (int)(-scroll * scrollRange()) + i / elementsPerLine * elementHeight);
			}
		}

		if (!isMouseDown() && x > xPosition && x < xPosition + xWidth && y > yPosition && y < yPosition + yHeight) {
			scroll = Math.clamp(scroll - scrollStep() * wheel * 0.1, 0.0, 1.0);
			wheel = 0;
		}

		if (selected != -1 && numElements != 0 && isInView(selected)) {
			int yOffset = (int)(-scroll * scrollRange()) + selected / elementsPerLine * elementHeight;
			int xOffset = selected % elementsPerLine * elementWidth;
			drawFrame(xPosition + xOffset, yPosition + yOffset, 0x808080);
			drawElement(selected, xOffset, yOffset);
		}

		if (dragged > -1 && dragDelay == 0) {
			if (dragged < numElements) {
				drawElement(dragged, x - xPosition + dragXOffset, y - yPosition + dragYOffset);
			} else {
				dragged = -1;
			}
		}
	}

	public void update(int x, int y) {
		if (dragDelay > 0) {
			dragDelay++;
		}

		if (dragDelay > 10) {
			dragDelay = 0;
		}

		if (!isMouseDown()) {
			if (canDropAt(x, y)) {
				int target = elementAt(x, y);
				if (target < numElements) {
					moveElement(dragged, target);
				}
			}

			dragged = -1;
		}

		if (dragged != -1 && dragDelay == 0) {
			if (y < yPosition) {
				scroll -= scrollStep() * 0.05;
			}

			if (y > yPosition + yHeight) {
				scroll += scrollStep() * 0.05;
			}
		}

		if (scrolling && isMouseDown()) {
			scroll = (float)(y - (yPosition + 10)) / (yHeight - 20);
		} else {
			scrolling = false;
		}

		scroll = Math.clamp(scroll, 0.0, 1.0);
	}

	public void mouseClick(int x, int y) {
		if (x >= xPosition && y >= yPosition && x < xPosition + xWidth - 20 && y < yPosition + yHeight) {
			int clicked = Math.min(elementAt(x, y), numElements - 1);
			dragged = clicked;
			dragDelay = 1;
			dragYOffset = -(y - yPosition + (int)(scroll * scrollRange())) % elementHeight;
			dragXOffset = -(x - xPosition) % elementWidth;
			boolean changed = clicked != selected;
			selected = clicked;
			if (changed) {
				selectElement();
			}

			selected = clicked;
		}

		scrolling = x >= xPosition + xWidth - 20 && y >= yPosition && x < xPosition + xWidth && y < yPosition + yHeight && isMouseDown();
	}

	public void selectElement() {
	}

	public abstract void drawElement(int index, int xOffset, int yOffset);

	public abstract void moveElement(int from, int to);

	public void add() {
		numElements++;
		if (selected == -1) {
			selected = 0;
		}
	}

	public void remove() {
		numElements--;
		if (selected >= numElements) {
			selected = numElements - 1;
		}
	}
}
