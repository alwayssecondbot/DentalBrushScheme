package ru.yanes.controllers;

import ru.yanes.models.Brush;

import static ru.yanes.config.DentalGeometryConstants.*;

import java.util.Optional;

/**
 * Computes tooth and interdental space hits in dental panel coordinates and brush swatch
 * centers and hits in brush panel coordinates. Tooth and space results use the zero-based
 * indices accepted by {@link ru.yanes.models.Mouth#getTooth(int)} and {@link ru.yanes.models.Mouth#getSpace(int)}.
 */
public class DentalGeometry {


	/**
	 * Finds the first tooth hit by a click, searching the upper jaw before the lower jaw.
	 * Each jaw's arc center is offset vertically from the panel center.
	 *
	 * @param mouseX horizontal click coordinate in the panel
	 * @param mouseY vertical click coordinate in the panel
	 * @param centerX horizontal coordinate of the panel center
	 * @param centerY vertical coordinate of the panel center
	 * @return the tooth index in {@link ru.yanes.models.Mouth} (0–15 on the upper jaw,
	 *         16–31 on the lower jaw), or an empty optional if the click misses both jaws
	 */
	public static Optional<Integer> checkAllTeethClick(int mouseX, int mouseY, int centerX, int centerY) {
		Optional<Integer> result = checkOneJawTeethClick(mouseX, mouseY, centerX, centerY - JAW_VERTICAL_OFFSET, true);
		if (result.isPresent()) {
			return result;
		} else {
			return checkOneJawTeethClick(mouseX, mouseY, centerX, centerY + JAW_VERTICAL_OFFSET, false);
		}
	}

	/**
	 * Checks whether the click hits one of the teeth on the specified jaw.
	 * <p>
	 * Teeth are placed on an elliptical arc around the given center, 16 teeth per jaw.
	 * A click is a hit if its distance to the tooth center is not greater than {@code TOOTH_RADIUS}.
	 *
	 * @param mouseX x-coordinate of the click;
	 * @param mouseY y-coordinate of the click;
	 * @param centerX x-coordinate of the center of the jaw arc;
	 * @param centerY y-coordinate of the center of the jaw arc;
	 * @param isUpperJaw {@code true} for the upper jaw, {@code false} for the lower jaw.
	 * @return {@code Optional.of(index)} with the tooth index in the {@link ru.yanes.models.Mouth} teeth array
	 * (0–15 for the upper jaw, 16–31 for the lower jaw) if a tooth was hit, otherwise {@code Optional.empty()}.
	 */
	private static Optional<Integer> checkOneJawTeethClick(int mouseX, int mouseY,
	                              int centerX, int centerY, boolean isUpperJaw) {
		double startAngle = isUpperJaw ? UPPER_JAW_START_ANGLE : LOWER_JAW_START_ANGLE;
		double endAngle = isUpperJaw ? UPPER_JAW_END_ANGLE : LOWER_JAW_END_ANGLE;
		int startPosition = isUpperJaw ? 0 : 16;
		double angleStep = (endAngle - startAngle) / 15;

		// 1. Check if the user clicked any Tooth
		for (int i = 0; i < 16; i++) {
			double currentAngle = startAngle + angleStep * (double) i;
			int x = (int) (centerX + JAW_RADIUS_X * Math.cos(currentAngle));
			int y = (int) (centerY + JAW_RADIUS_Y * Math.sin(currentAngle));

			if (getDistance(mouseX, mouseY, x, y) <= TOOTH_CLICK_RADIUS) {
				return Optional.of(startPosition + i);
			}
		}

		return Optional.empty();
	}

	/**
	 * Locates the inner or outer part of an interdental space, searching the upper jaw first.
	 * The result depends only on geometry, regardless of brush selection or space availability.
	 *
	 * @param mouseX horizontal click coordinate in the panel
	 * @param mouseY vertical click coordinate in the panel
	 * @param centerX horizontal coordinate of the panel center
	 * @param centerY vertical coordinate of the panel center
	 * @return the space index (0–14 on the upper jaw, 15–29 on the lower jaw) and the side hit,
	 *         or an empty optional if the click misses every space
	 */
	public static Optional<SpaceHit> checkAllSpacesHit(int mouseX, int mouseY, int centerX, int centerY) {
		Optional<SpaceHit> result = checkOneJawSpacesClick(mouseX, mouseY, centerX, centerY - JAW_VERTICAL_OFFSET, true);
		if (result.isPresent()) {
			return result;
		} else {
			return checkOneJawSpacesClick(mouseX, mouseY, centerX, centerY + JAW_VERTICAL_OFFSET, false);
		}
	}

	/**
	 * Checks whether the click hits the inner or outer part of one of the spaces on the specified jaw.
	 * <p>
	 * Each space lies between two adjacent teeth and consists of two triangles: outer (further from the
	 * center of the jaw) and inner (closer to the center). A click is a hit if its distance to the center
	 * of a triangle is not greater than {@code SPACE_RADIUS}. The outer part is checked first.
	 * <p>
	 * The method checks geometry only: it does not check whether the space is available
	 * or whether a brush is selected — this is up to the caller.
	 *
	 * @param mouseX x-coordinate of the click;
	 * @param mouseY y-coordinate of the click;
	 * @param centerX x-coordinate of the center of the jaw arc;
	 * @param centerY y-coordinate of the center of the jaw arc;
	 * @param isUpperJaw {@code true} for the upper jaw, {@code false} for the lower jaw.
	 * @return {@code Optional.of(}{@link SpaceHit}{@code )} with the space index (0–14 for the upper jaw,
	 * 15–29 for the lower jaw) and the clicked part if a space was hit, otherwise {@code Optional.empty()}.
	 */
	private static Optional<SpaceHit> checkOneJawSpacesClick(int mouseX, int mouseY, int centerX, int centerY, boolean isUpperJaw) {
		double startAngle = isUpperJaw ? UPPER_JAW_START_ANGLE : LOWER_JAW_START_ANGLE;
		double endAngle = isUpperJaw ? UPPER_JAW_END_ANGLE : LOWER_JAW_END_ANGLE;
		int startPosition = isUpperJaw ? 0 : 16;
		double angleStep = (endAngle - startAngle) / 15;

		for (int i = 0; i < 15; i++) {
			double currentAngle = startAngle + angleStep * i;
			double midAngle = currentAngle + angleStep / 2;

			int midX = (int) (centerX + JAW_RADIUS_X * Math.cos(midAngle));
			int midY = (int) (centerY + JAW_RADIUS_Y * Math.sin(midAngle));

			int outerX = (int) Math.round(midX - OUTER_SPACE_CENTER_Y * Math.sin(midAngle + Math.PI / 2));
			int outerY = (int) Math.round(midY + OUTER_SPACE_CENTER_Y * Math.cos(midAngle + Math.PI / 2));

			int innerX = (int) Math.round(midX - INNER_SPACE_CENTER_Y * Math.sin(midAngle + Math.PI / 2));
			int innerY = (int) Math.round(midY + INNER_SPACE_CENTER_Y * Math.cos(midAngle + Math.PI / 2));

			int spacePosition = isUpperJaw ? (startPosition + i) : (startPosition + i - 1);

			if (getDistance(mouseX, mouseY, outerX, outerY) <= SPACE_CLICK_RADIUS) {
				return Optional.of(new SpaceHit(spacePosition, false));
			} else if (getDistance(mouseX, mouseY, innerX, innerY) <= SPACE_CLICK_RADIUS) {
				return Optional.of(new SpaceHit(spacePosition, true));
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

	public static Optional<EntityCenter> getJawEntityCenter(int width, int height, double toothIndex) {
		double currentAngle;
		int centerX = width / 2;
		int centerY;

		if (toothIndex >= 0 && toothIndex <= 15) {
			double angleStep = getAngleStep(UPPER_JAW_START_ANGLE, UPPER_JAW_END_ANGLE);

			currentAngle = UPPER_JAW_START_ANGLE + angleStep * toothIndex;
			centerY = height / 2 - JAW_VERTICAL_OFFSET;
		} else if (toothIndex >= 16 && toothIndex <= 31) {
			double angleStep = getAngleStep(LOWER_JAW_START_ANGLE, LOWER_JAW_END_ANGLE);

			currentAngle = LOWER_JAW_START_ANGLE +  angleStep * (toothIndex % 16);
			centerY = height / 2 + JAW_VERTICAL_OFFSET;
		} else {
			return Optional.empty();
		}

		int x = getX(centerX, currentAngle);
		int y = getY(centerY, currentAngle);

		return Optional.of(new EntityCenter(x, y, currentAngle));
	}

	public static double getAngleStep(double startAngle, double endAngle) {
		return (endAngle - startAngle) / 15;
	}

	public static int getX(int center, double angle) {
		return (int) (center + (JAW_RADIUS_X * Math.cos(angle)));
	}

	public static int getY(int center, double angle) {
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
