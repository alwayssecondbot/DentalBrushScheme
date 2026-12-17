package ru.yanes.models;

import java.util.Objects;
import lombok.Data;

/**
 * Connects two adjacent teeth and holds one interdental brush on either the inner or outer side.
 * Brushes can be assigned or cleared while at least one adjacent tooth is available.
 * Assigning the current brush to the same side clears it.
 */
@Data
public class Space {
	/** Left tooth, limiting the gap (unchangeable). */
	private final Tooth leftTooth;
	/** Right tooth that limits the gap (unchangeable). */
	private final Tooth rightTooth;
	/** The position of the space in the general order (index in the {@link Mouth#spaces} array). */
	private final int position;
	/** The internal brush set in the span. May be {@code null} if not set. */
	private Brush innerBrush = null;
	/** The outer brush installed in the gap. May be {@code null} if not installed. */
	private Brush outerBrush = null;


	/**
	 * Checks whether the inner part of the gap is empty (no inner brush installed).
	 *
	 * @return {@code true} if {@link #innerBrush} is {@code null}, otherwise {@code false}.
	 */
	public boolean isInnerEmpty() {
		return Objects.isNull(this.innerBrush);
	}

	/**
	 * Checks whether the outer part of the gap is free (no outer brush is installed).
	 *
	 * @return {@code true} if {@link #outerBrush} is {@code null}, otherwise {@code false}.
	 */
	public boolean isOuterEmpty() {
		return Objects.isNull(this.outerBrush);
	}

	/**
	 * Checks if a space is accessible. A space is considered accessible if at least one
	 * of its teeth ({@link #leftTooth} or {@link #rightTooth}) is accessible.
	 *
	 * @return {@code true} if the space is accessible for toothbrush placement, otherwise {@code false}.
	 */
	public boolean isAvailable() {
		return this.leftTooth.isAvailable() || this.rightTooth.isAvailable();
	}

	/**
	 * Sets the inner brush for the gap.
	 * <p>
	 * Setting is only possible if the gap is available ({@link #isAvailable()} returns {@code true})
	 * and the outer brush is not installed ({@link #isOuterEmpty()} returns {@code true}).
	 * If the same brush is passed that is already set as the inner brush, it is removed
	 * (the value becomes {@code null}).
	 *
	 * @param brush the brush to set; if {@code null}, the inner brush is removed.
	 * @throws IllegalStateException if the gap is unavailable or the outer brush is already installed.
	 */
	public void setInnerBrush(Brush brush) {
		if (this.isAvailable() && this.isOuterEmpty()) {
			if (Objects.equals(this.innerBrush, brush)) {
				this.innerBrush = null;
			} else {
				this.innerBrush = brush;
			}
		} else {
			throw new IllegalStateException("Space is not available");
		}
	}

	/**
	 * Sets the outer brush for the gap.
	 * <p>
	 * Can only be set if the gap is available ({@link #isAvailable()} returns {@code true})
	 * and the inner brush is not set ({@link #isInnerEmpty()} returns {@code true}).
	 * If the same brush is passed that is already set as the outer brush, it is removed
	 * (the value becomes {@code null}).
	 *
	 * @param brush the brush to set; if {@code null}, the outer brush is removed.
	 * @throws IllegalStateException if the gap is unavailable or the inner brush is already set.
	 */
	public void setOuterBrush(Brush brush) {
		if (this.isAvailable() && this.isInnerEmpty()) {
			if (Objects.equals(this.outerBrush, brush)) {
				this.outerBrush = null;
			} else {
				this.outerBrush = brush;
			}
		} else {
			throw new IllegalStateException("Space is not available");
		}
	}

	/**
	 * Removes the inner brush from the span (sets {@link #innerBrush} to {@code null}).
	 *
	 * @throws IllegalStateException if the span is unavailable ({@link #isAvailable()} returns {@code false})
	 */
	public void emptyInnerBrush() {
		if (this.isAvailable()) {
			this.innerBrush = null;
		} else {
			throw new IllegalStateException("Space is not available");
		}
	}

	/**
	 * Removes the outer brush from the span (sets {@link #outerBrush} to {@code null}).
	 *
	 * @throws IllegalStateException if the span is unavailable ({@link #isAvailable()} returns {@code false})
	 */
	public void emptyOuterBrush() {
		if (this.isAvailable()) {
			this.outerBrush = null;
		} else {
			throw new IllegalStateException("Space is not available");
		}
	}
}