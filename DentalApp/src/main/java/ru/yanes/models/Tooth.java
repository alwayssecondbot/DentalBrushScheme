package ru.yanes.models;

import lombok.Data;

/**
 * A tooth identified by its FDI number. Availability can be toggled and contributes to the
 * availability of adjacent spaces. Wisdom teeth (18, 28, 38 and 48) start unavailable.
 */
@Data
public class Tooth {
	/** Tooth position number according to the FDI system (from 11 to 48). This field is immutable. */
	private final int position;
	/** Tooth availability flag. If {@code true}, the tooth is available for interaction. */
	private boolean available;

	/**
	 * Creates a tooth with the specified position. Accessibility is set automatically:
	 * wisdom teeth (positions 18, 28, 38, 48) are created inaccessible, all others are created accessible.
	 *
	 * @param position is the tooth position number according to FDI.
	 */
	Tooth(int position) {
		this.position = position;
		this.available = switch (this.position) {
			case 48, 28, 38, 18 -> false;
			default -> true;
		};
	}
}
