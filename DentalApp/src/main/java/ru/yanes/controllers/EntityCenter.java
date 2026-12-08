package ru.yanes.controllers;

/**
 * Center of a brush swatch in pixels relative to the upper-left corner of the brush panel.
 * Painting and hit testing both use {@link DentalGeometry#getBrushCircleCenter(int, int, ru.yanes.models.Brush)}.
 *
 * @param x x-coordinate of the circle center;
 * @param y y-coordinate of the circle center.
 */
public record EntityCenter(int x, int y, double currentAngle) {
	EntityCenter(int x, int y) {
		this(x, y, 0);
	}
}
