package ru.yanes.controllers;

/**
 * Position in panel pixels measured from the upper-left corner.
 *
 * @param x horizontal coordinate
 * @param y vertical coordinate
 * @param currentAngle ellipse parameter in radians for a tooth or space, or zero for a brush swatch
 */
public record EntityCenter(int x, int y, double currentAngle) {
	EntityCenter(int x, int y) {
		this(x, y, 0);
	}
}
