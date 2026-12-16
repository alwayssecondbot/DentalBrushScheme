package ru.yanes.controllers;

import ru.yanes.models.Brush;
import ru.yanes.models.Mouth;

import static ru.yanes.config.DentalGeometryConstants.*;

import java.util.Optional;

/**
 * Computes tooth and space centers and hits in dental panel coordinates, and brush swatch
 * centers and hits in brush panel coordinates. Tooth and space results use the zero-based
 * indices accepted by {@link ru.yanes.models.Mouth#getTooth(int)} and {@link ru.yanes.models.Mouth#getSpace(int)}.
 */
public class DentalGeometry {


	/**
	 * Finds the first tooth hit by a click, searching the upper jaw before the lower jaw.
	 * The click radius includes its boundary.
	 *
	 * @param mouseX horizontal click coordinate in the panel
	 * @param mouseY vertical click coordinate in the panel
	 * @param width dental panel width in pixels
	 * @param height dental panel height in pixels
	 * @return the tooth index in {@link ru.yanes.models.Mouth} (0–15 on the upper jaw,
	 *         16–31 on the lower jaw), or an empty optional if the click misses both jaws
	 */
	public static Optional<Integer> checkAllTeethClick(int mouseX, int mouseY, int width, int height) {

		for (int i = 0; i < Mouth.TEETH_COUNT; ++i) {
			EntityCenter toothCenter = getToothCenter(width, height, i);

			if (getDistance(mouseX, mouseY, toothCenter.x(), toothCenter.y()) <= TOOTH_CLICK_RADIUS) {
				return Optional.of(i);
			}
		}

		return Optional.empty();
	}

	/**
	 * Locates the inner or outer part of an interdental space, searching the upper jaw first.
	 * Each side is tested within an inclusive radius of its rotated triangle centroid,
	 * regardless of brush selection or space availability.
	 *
	 * @param mouseX horizontal click coordinate in the panel
	 * @param mouseY vertical click coordinate in the panel
	 * @param width dental panel width in pixels
	 * @param height dental panel height in pixels
	 * @return the space index (0–14 on the upper jaw, 15–29 on the lower jaw) and the side hit,
	 *         or an empty optional if the click misses every space
	 */
	public static Optional<SpaceHit> checkAllSpacesHit(int mouseX, int mouseY, int width, int height) {
		for (int i = 0; i < Mouth.SPACES_COUNT; ++i) {

			EntityCenter spaceCenter = getSpaceCenter(width, height, i);

			double sin = Math.sin(spaceCenter.currentAngle() + Math.PI / 2);
			double cos = Math.cos(spaceCenter.currentAngle() + Math.PI / 2);

			int outerX = (int) Math.round(spaceCenter.x() - OUTER_SPACE_CENTER_Y * sin);
			int outerY = (int) Math.round(spaceCenter.y() + OUTER_SPACE_CENTER_Y * cos);

			int innerX = (int) Math.round(spaceCenter.x() - INNER_SPACE_CENTER_Y * sin);
			int innerY = (int) Math.round(spaceCenter.y() + INNER_SPACE_CENTER_Y * cos);

			if (getDistance(mouseX, mouseY, outerX, outerY) <= SPACE_CLICK_RADIUS) {
				return Optional.of(new SpaceHit(i, false));
			} else if (getDistance(mouseX, mouseY, innerX, innerY) <= SPACE_CLICK_RADIUS) {
				return Optional.of(new SpaceHit(i, true));
			}
		}

		return Optional.empty();
	}

	/**
	 * Checks whether the click hits one of the brush swatches.
	 * <p>
	 * Brushes are drawn as circles with the {@code BRUSH_DIAMETER} diameter, arranged vertically
	 * along the horizontal center of the panel at equal intervals. The method only finds the clicked brush;
	 * it does not change the selection — see {@link ru.yanes.state.BrushSelection#toggleSelection(Brush)}.
	 *
	 * @param mouseX x-coordinate of the click;
	 * @param mouseY y-coordinate of the click;
	 * @param width width of the brush panel;
	 * @param height height of the brush panel.
	 * @return {@code Optional.of(brush)} with the clicked brush if a swatch was hit, otherwise {@code Optional.empty()}.
	 */
	public static Optional<Brush> checkBrushClick(int mouseX, int mouseY, int width, int height) {

		for (Brush brush : Brush.values()) {

			EntityCenter entityCenter = getBrushCircleCenter(width, height, brush);

			//If x,y of mouse in brush
			if (getDistance(entityCenter.x(), entityCenter.y(), mouseX, mouseY) <= (double) BRUSH_DIAMETER / 2) {
				return Optional.of(brush);
			}

		}

		return Optional.empty();
	}

	/**
	 * Calculates the center of the circle (swatch) of the given brush on the brush panel.
	 * <p>
	 * The circles are arranged in one column along the horizontal center of the panel
	 * ({@code x = width / 2}) at equal vertical intervals of {@code height / (brushCount + 1)},
	 * in the order of the {@link Brush} constants: the first brush is at the top, the last one is at the bottom.
	 * <p>
	 * This is the single source of the swatch positions: it is used both for drawing the brushes
	 * and for hit-testing in {@link #checkBrushClick(int, int, int, int)}, so a click is always
	 * checked against the same position where the circle is drawn.
	 * <p>
	 * The interval is calculated with integer division, so for a panel lower than
	 * {@code brushCount + 1} pixels all the centers have {@code y = 0}.
	 *
	 * @param width width of the brush panel;
	 * @param height height of the brush panel;
	 * @param brush the brush whose circle center is calculated; must not be {@code null}.
	 * @return the {@link EntityCenter} with the coordinates of the circle center inside the panel.
	 * @throws NullPointerException if {@code brush} is {@code null}.
	 */
	public static EntityCenter getBrushCircleCenter(int width, int height, Brush brush) {
		int x = width / 2;
		int y = height / (Brush.values().length + 1) * (brush.ordinal() + 1);
		return new EntityCenter(x, y);
	}


	/**
	 * Locates the point on the jaw ellipse at the indexed tooth.
	 *
	 * @param width dental panel width in pixels
	 * @param height dental panel height in pixels
	 * @param index zero-based tooth index in drawing order, upper jaw first
	 * @return the panel coordinates and jaw arc angle in radians
	 * @throws IndexOutOfBoundsException if the index is outside the tooth array
	 */
	public static EntityCenter getToothCenter(int width, int height, int index) {
		if (index < Mouth.TEETH_COUNT && index >= 0) {
			return getJawEntityCenter(width, height, index);
		} else throw(new IndexOutOfBoundsException(index));
	}

	/**
	 * Locates the point on the jaw ellipse halfway in angle between two neighboring teeth.
	 *
	 * @param width dental panel width in pixels
	 * @param height dental panel height in pixels
	 * @param index zero-based space index in drawing order, upper jaw first
	 * @return the panel coordinates and jaw arc angle in radians
	 * @throws IndexOutOfBoundsException if the index is outside the space array
	 */
	public static EntityCenter getSpaceCenter(int width, int height, int index) {
		if (index < Mouth.SPACES_COUNT && index >= 0) {
			return getJawEntityCenter(width, height,
					index < Mouth.SPACES_PER_JAW ? index + 0.5 : index + 1.5);
		} else throw(new IndexOutOfBoundsException(index));
	}

	private static EntityCenter getJawEntityCenter(int width, int height, double index) {
		double currentAngle;
		int centerX = width / 2;
		int centerY;

		if (index >= 0 && index < Mouth.TEETH_PER_JAW) {
			double angleStep = getAngleStep(UPPER_JAW_START_ANGLE, UPPER_JAW_END_ANGLE);

			currentAngle = UPPER_JAW_START_ANGLE + angleStep * index;
			centerY = height / 2 - JAW_VERTICAL_OFFSET;
		} else {
			double angleStep = getAngleStep(LOWER_JAW_START_ANGLE, LOWER_JAW_END_ANGLE);

			currentAngle = LOWER_JAW_START_ANGLE +  angleStep * (index % Mouth.TEETH_PER_JAW);
			centerY = height / 2 + JAW_VERTICAL_OFFSET;
		}



		int x = getX(centerX, currentAngle);
		int y = getY(centerY, currentAngle);

		return new EntityCenter(x, y, currentAngle);
	}

	private static double getAngleStep(double startAngle, double endAngle) {
		return (endAngle - startAngle) / (Mouth.TEETH_PER_JAW - 1);
	}

	private static int getX(int center, double angle) {
		return (int) (center + (JAW_RADIUS_X * Math.cos(angle)));
	}

	private static int getY(int center, double angle) {
		return (int) (center + (JAW_RADIUS_Y * Math.sin(angle)));
	}

	/**
	 * Calculates the Euclidean distance between two points.
	 *
	 * @param x1 is the x-coordinate of the first point;
	 * @param y1 is the y-coordinate of the first point;
	 * @param x2 is the x-coordinate of the second point;
	 * @param y2 is the y-coordinate of the second point.
	 * @return the distance between the points.
	 */
	private static double getDistance(int x1, int y1, int x2, int y2) {
		return Math.sqrt(Math.pow(x1 - x2, 2) + Math.pow(y1 - y2, 2));
	}
}
