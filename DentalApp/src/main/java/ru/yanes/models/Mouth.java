package ru.yanes.models;

import lombok.Getter;

import java.util.Arrays;

/**
 * Stores 16 teeth and 15 intervening spaces per jaw in drawing order, upper jaw first.
 * Tooth indices 0 through 15 correspond to FDI 28 through 21 followed by 11 through 18.
 * Indices 16 through 31 correspond to 48 through 41 followed by 31 through 38.
 * Space index 15 connects the first two lower teeth.
 */
public class Mouth {
	/** An array of all teeth. The order corresponds to the order of drawing on the diagram (see the class description). */
	@Getter
	private final Tooth[] teeth;
	/**
	 * An array of all spaces between teeth. The length is 2 less than the number of teeth:
	 * indices 0–14 are the upper jaw, indices 15–29 are the lower jaw.
	 */
	@Getter
	private final Space[] spaces;
	/** FDI numbers in the order used to draw and index the teeth. */
	private static final int[] TEETH_POSITION = new int[] {28, 27, 26, 25, 24, 23, 22, 21, 11, 12, 13, 14, 15, 16, 17, 18, 48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38};
	/** Total number of indexed teeth across both jaws. */
	public static final int TEETH_COUNT = TEETH_POSITION.length;
	/** Number of tooth centers on each jaw arc. */
	public static final int TEETH_PER_JAW = TEETH_COUNT / 2;
	/** Total number of spaces between neighbors on the same jaw. */
	public static final int SPACES_COUNT = TEETH_COUNT - 2;
	/** Number of spaces between consecutive teeth on each jaw. */
	public static final int SPACES_PER_JAW = SPACES_COUNT / 2;


	/**
	 * Creates a mouth model, initializing 32 teeth with fixed FDI positions
	 * and 30 spaces between them. Wisdom teeth (18, 28, 38, 48) are created inaccessible.
	 * <p>
	 * Tooth positions are specified in traversal order: upper jaw (28–18), then lower jaw (48–38).
	 * Spaces are created for each pair of adjacent teeth, except for the pair "18–48" (the transition between the jaws).
	 */
	public Mouth() {
		this.teeth = new Tooth[TEETH_COUNT];

		for(int i = 0; i < TEETH_COUNT; ++i) {
			this.teeth[i] = new Tooth(TEETH_POSITION[i]);
		}

		// Number of spaces for each jaw lesser by 1 (for 2 jaws by 2)
		this.spaces = new Space[SPACES_COUNT];


		for(int i = 0; i < SPACES_COUNT; ++i) {
			//As we don't have spaces between 38 and 28 teeth we skip this pare
			if (i >= SPACES_PER_JAW) {
				this.spaces[i] = new Space(this.teeth[i + 1], this.teeth[i + 2], i);
			} else {
				this.spaces[i] = new Space(this.teeth[i], this.teeth[i + 1], i);
			}
		}
	}

	/**
	 * Returns a tooth by its index in the {@link #teeth} array.
	 *
	 * @param pos the tooth index (from 0 to {@code teeth.length - 1}), not the FDI number.
	 * @return the tooth with the specified index.
	 * @throws IllegalArgumentException if {@code pos} is out of range.
	 */
	public Tooth getTooth(int pos) {
		if (pos >= 0 && pos < this.teeth.length) {
			return this.teeth[pos];
		} else {
			throw new IllegalArgumentException("Invalid position: " + pos);
		}
	}

	/**
	 * Returns a space by its index in the {@link #spaces} array.
	 *
	 * @param pos the space index (from 0 to {@code spaces.length - 1}).
	 * @return the space with the specified index.
	 * @throws IllegalArgumentException if {@code pos} is out of range.
	 */
	public Space getSpace(int pos) {
		if (pos >= 0 && pos < this.spaces.length) {
			return this.spaces[pos];
		} else {
			throw new IllegalArgumentException("Invalid position: " + pos);
		}
	}

	/**
	 * Makes every tooth available, including wisdom teeth, and removes all assigned brushes.
	 */
	public void resetAll() {
		Arrays.stream(this.teeth).forEach((tooth) -> tooth.setAvailable(true));
		Arrays.stream(this.spaces).forEach((space) -> {
			space.emptyInnerBrush();
			space.emptyOuterBrush();
		});
	}

	public int[] getTeethPosition() {
		return Arrays.copyOf(TEETH_POSITION, TEETH_POSITION.length);
	}
}
