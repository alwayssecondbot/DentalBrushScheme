package ru.yanes.controllers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.yanes.models.Brush;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static ru.yanes.config.DentalGeometryConstants.*;

/**
 * Checks tooth, space and palette hit boundaries and the placement of brush swatches.
 *
 * @see DentalGeometry
 */
class DentalGeometryTests {

	/** Large enough panel so that brush swatches (BRUSH_DIAMETER = 70) don't overlap: */
	/** spacing = height / (brushCount + 1) = 800 / 8 = 100. */
	private static final int WIDTH = 400;
	private static final int HEIGHT = 800;

	/** X-coordinate of the panel center used in dental hit tests. */
	private static final int CENTER_X = 0;
	/** Y-coordinate of the panel center used in dental hit tests. */
	private static final int CENTER_Y = 0;
	private static final int SHIFT_X = 600;
	private static final int SHIFT_Y = 500;

	// ---- helpers that mirror DentalGeometry's private formulas ----

	/**
	 * Angle between two adjacent teeth on the given jaw.
	 *
	 * @param isUpperJaw {@code true} for the upper jaw, {@code false} for the lower jaw.
	 * @return the angle step in radians.
	 */
	private static double angleStep(boolean isUpperJaw) {
		double startAngle = isUpperJaw ? UPPER_JAW_START_ANGLE : LOWER_JAW_START_ANGLE;
		double endAngle = isUpperJaw ? UPPER_JAW_END_ANGLE : LOWER_JAW_END_ANGLE;
		return (endAngle - startAngle) / 15;
	}

	/**
	 * Start angle of the arc of the given jaw.
	 *
	 * @param isUpperJaw {@code true} for the upper jaw, {@code false} for the lower jaw.
	 * @return the start angle in radians.
	 */
	private static double startAngle(boolean isUpperJaw) {
		return isUpperJaw ? UPPER_JAW_START_ANGLE : LOWER_JAW_START_ANGLE;
	}

	private static int jawCenterY(boolean isUpperJaw) {
		return isUpperJaw ? CENTER_Y - JAW_VERTICAL_OFFSET : CENTER_Y + JAW_VERTICAL_OFFSET;
	}

	/** Pixel of tooth #i (0-15) on the given jaw, as computed by {@code checkAllTeethClick}. */
	private static int[] toothPixel(boolean isUpperJaw, int i) {
		double angle = startAngle(isUpperJaw) + angleStep(isUpperJaw) * i;
		int x = (int) (CENTER_X + JAW_RADIUS_X * Math.cos(angle));
		int y = (int) (jawCenterY(isUpperJaw) + JAW_RADIUS_Y * Math.sin(angle));
		return new int[]{x, y};
	}

	/** Mid-angle between tooth i and tooth i+1, as computed by {@code checkAllSpacesHit}. */
	private static double spaceMidAngle(boolean isUpperJaw, int i) {
		double currentAngle = startAngle(isUpperJaw) + angleStep(isUpperJaw) * i;
		return currentAngle + angleStep(isUpperJaw) / 2;
	}

	/**
	 * Pixel of the center of a space triangle, rotated the same way as in {@code checkAllSpacesHit}.
	 *
	 * @param isUpperJaw {@code true} for the upper jaw, {@code false} for the lower jaw;
	 * @param i index of the space on the jaw (0-14);
	 * @param localOffset local y-coordinate of the triangle center ({@code LOCAL_OUTER_Y} or {@code LOCAL_INNER_Y}).
	 * @return the pixel as {@code [x, y]}.
	 */
	private static int[] spacePixel(boolean isUpperJaw, int i, double localOffset) {
		double midAngle = spaceMidAngle(isUpperJaw, i);
		int midX = (int) (CENTER_X + JAW_RADIUS_X * Math.cos(midAngle));
		int midY = (int) (jawCenterY(isUpperJaw) + JAW_RADIUS_Y * Math.sin(midAngle));
		int x = (int) Math.round(midX - localOffset * Math.sin(midAngle + Math.PI / 2));
		int y = (int) Math.round(midY + localOffset * Math.cos(midAngle + Math.PI / 2));
		return new int[]{x, y};
	}

	/** Pixel of the center of the outer triangle of space #i (0-14) on the given jaw. */
	private static int[] outerSpacePixel(boolean isUpperJaw, int i) {
		return spacePixel(isUpperJaw, i, OUTER_SPACE_CENTER_Y);
	}

	/** Pixel of the center of the inner triangle of space #i (0-14) on the given jaw. */
	private static int[] innerSpacePixel(boolean isUpperJaw, int i) {
		return spacePixel(isUpperJaw, i, INNER_SPACE_CENTER_Y);
	}

	// ============================================================
	// checkAllTeethClick
	// ============================================================

	@Nested
	@DisplayName("checkAllTeethClick()")
	class CheckAllTeethClick {

		@ParameterizedTest(name = "Moving the panel preserves tooth index {1}")
		@CsvSource({"true, 4", "false, 20"})
		void translatedClickHitsSameTooth(boolean upperJaw, int expectedIndex) {
			int[] point = toothPixel(upperJaw, 4);
			assertEquals(Optional.of(expectedIndex), DentalGeometry.checkAllTeethClick(
					point[0] + SHIFT_X, point[1] + SHIFT_Y, CENTER_X + SHIFT_X, CENTER_Y + SHIFT_Y));
		}

		@Test
		@DisplayName("Click at the exact tooth center on the upper jaw returns its index")
		void hitsFirstUpperTooth() {
			int[] p = toothPixel(true, 0);
			assertEquals(Optional.of(0),
					DentalGeometry.checkAllTeethClick(p[0], p[1], CENTER_X, CENTER_Y));
		}

		@Test
		@DisplayName("Click at the last upper-jaw tooth (index 15) returns position 15")
		void hitsLastUpperTooth() {
			int[] p = toothPixel(true, 15);
			assertEquals(Optional.of(15),
					DentalGeometry.checkAllTeethClick(p[0], p[1], CENTER_X, CENTER_Y));
		}

		@Test
		@DisplayName("Lower jaw positions are offset by 16")
		void lowerJawPositionsAreOffset() {
			int[] first = toothPixel(false, 0);
			int[] last = toothPixel(false, 15);

			assertEquals(Optional.of(16),
					DentalGeometry.checkAllTeethClick(first[0], first[1], CENTER_X, CENTER_Y));
			assertEquals(Optional.of(31),
					DentalGeometry.checkAllTeethClick(last[0], last[1], CENTER_X, CENTER_Y));
		}

		@Test
		@DisplayName("A click exactly TOOTH_CLICK_RADIUS away from the center still counts as a hit")
		void boundaryDistanceIsAHit() {
			int[] p = toothPixel(true, 7);
			assertEquals(Optional.of(7),
					DentalGeometry.checkAllTeethClick(p[0] + TOOTH_CLICK_RADIUS, p[1], CENTER_X, CENTER_Y));
		}

		@Test
		@DisplayName("A click just past TOOTH_CLICK_RADIUS is a miss")
		void justPastBoundaryIsAMiss() {
			int[] p = toothPixel(true, 7);
			assertEquals(Optional.empty(),
					DentalGeometry.checkAllTeethClick(p[0] + TOOTH_CLICK_RADIUS + 1, p[1], CENTER_X, CENTER_Y));
		}

		@Test
		@DisplayName("A click far from any tooth returns empty")
		void farClickIsAMiss() {
			assertEquals(Optional.empty(),
					DentalGeometry.checkAllTeethClick(100_000, 100_000, CENTER_X, CENTER_Y));
		}
	}

	// ============================================================
	// checkAllSpacesHit
	// ============================================================

	@Nested
	@DisplayName("checkAllSpacesHit()")
	class CheckAllSpacesHit {

		@Test
		@DisplayName("Clicking the outer zone of the first upper space returns SpaceHit(0, isInner=false)")
		void hitsOuterZoneOfFirstUpperSpace() {
			int[] p = outerSpacePixel(true, 0);
			assertEquals(Optional.of(new SpaceHit(0, false)),
					DentalGeometry.checkAllSpacesHit(p[0], p[1], CENTER_X, CENTER_Y));
		}

		@Test
		@DisplayName("Clicking the inner zone of the first upper space returns SpaceHit(0, isInner=true)")
		void hitsInnerZoneOfFirstUpperSpace() {
			int[] p = innerSpacePixel(true, 0);
			assertEquals(Optional.of(new SpaceHit(0, true)),
					DentalGeometry.checkAllSpacesHit(p[0], p[1], CENTER_X, CENTER_Y));
		}

		@Test
		@DisplayName("Last upper space (index 14) resolves to position 14")
		void lastUpperSpaceResolvesCorrectly() {
			int[] p = outerSpacePixel(true, 14);
			assertEquals(Optional.of(new SpaceHit(14, false)),
					DentalGeometry.checkAllSpacesHit(p[0], p[1], CENTER_X, CENTER_Y));
		}

		@Test
		@DisplayName("Lower-jaw space positions are shifted (position = 15 + i)")
		void lowerJawSpacePositionsAreShifted() {
			int[] first = outerSpacePixel(false, 0);
			int[] last = outerSpacePixel(false, 14);

			assertEquals(Optional.of(new SpaceHit(15, false)),
					DentalGeometry.checkAllSpacesHit(first[0], first[1], CENTER_X, CENTER_Y));
			assertEquals(Optional.of(new SpaceHit(29, false)),
					DentalGeometry.checkAllSpacesHit(last[0], last[1], CENTER_X, CENTER_Y));
		}

		@Test
		@DisplayName("A click exactly SPACE_CLICK_RADIUS away from the outer zone still counts as a hit")
		void boundaryDistanceIsAHit() {
			int[] p = outerSpacePixel(true, 5);
			assertEquals(Optional.of(new SpaceHit(5, false)),
					DentalGeometry.checkAllSpacesHit(p[0] + SPACE_CLICK_RADIUS, p[1], CENTER_X, CENTER_Y));
		}

		@Test
		@DisplayName("A click just past SPACE_CLICK_RADIUS is a miss")
		void justPastBoundaryIsAMiss() {
			int[] p = outerSpacePixel(true, 5);
			assertEquals(Optional.empty(),
					DentalGeometry.checkAllSpacesHit(p[0] + SPACE_CLICK_RADIUS + 1, p[1], CENTER_X, CENTER_Y));
		}

		@ParameterizedTest(name = "Moving the panel preserves the inner side of space {1}")
		@CsvSource({"true, 4", "false, 19"})
		void translatedClickHitsSameSpaceSide(boolean upperJaw, int expectedIndex) {
			int[] point = innerSpacePixel(upperJaw, 4);
			assertEquals(Optional.of(new SpaceHit(expectedIndex, true)), DentalGeometry.checkAllSpacesHit(
					point[0] + SHIFT_X, point[1] + SHIFT_Y, CENTER_X + SHIFT_X, CENTER_Y + SHIFT_Y));
		}

		@Test
		@DisplayName("A click far from any space returns empty")
		void farClickIsAMiss() {
			assertEquals(Optional.empty(),
					DentalGeometry.checkAllSpacesHit(100_000, 100_000, CENTER_X, CENTER_Y));
		}
	}

	// ============================================================
	// checkBrushClick
	// ============================================================

	@Nested
	@DisplayName("checkBrushClick()")
	class CheckBrushClick {

		@Test
		@DisplayName("A click exactly BRUSH_DIAMETER/2 away from a swatch center still counts as a hit")
		void boundaryDistanceIsAHit() {
			Brush brush = Brush.L;
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush);
			assertEquals(Optional.of(brush),
					DentalGeometry.checkBrushClick(entityCenter.x(), entityCenter.y() + BRUSH_DIAMETER / 2, WIDTH, HEIGHT));
		}

		@Test
		@DisplayName("A click just past BRUSH_DIAMETER/2 is a miss")
		void justPastBoundaryIsAMiss() {
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, Brush.L);
			assertEquals(Optional.empty(),
					DentalGeometry.checkBrushClick(entityCenter.x(), entityCenter.y() + BRUSH_DIAMETER / 2 + 1, WIDTH, HEIGHT));
		}

		@Test
		@DisplayName("A click far from every swatch returns empty")
		void farClickIsAMiss() {
			assertEquals(Optional.empty(),
					DentalGeometry.checkBrushClick(100_000, 100_000, WIDTH, HEIGHT));
		}
	}

	@Nested
	@DisplayName("getToothRectangleCenter()")
	class GetToothRectangleCenter {

		@ParameterizedTest(name = "Tooth {0} on a {1} x {2} panel")
		@CsvSource({
				" 0, 1200, 1000, 254, 392, 1.05",
				" 7, 1200, 1000, 567,  31, 1.47",
				"15, 1200, 1000, 945, 392, 1.95",
				"16, 1200, 1000, 254, 607, 0.95",
				"24, 1200, 1000, 632, 968, 0.47",
				"31, 1200, 1000, 945, 607, 0.05",
				" 7, 1400, 1100, 667,  81, 1.47"
		})
		void matchesDrawnTooth(int index, int width, int height, int x, int y, double angleInPi) {
			EntityCenter center = DentalGeometry.getToothRectangleCenter(width, height, index).orElseThrow();
			assertAll(
					() -> assertEquals(x, center.x()),
					() -> assertEquals(y, center.y()),
					() -> assertEquals(angleInPi * Math.PI, center.currentAngle(), 1e-12)
			);
		}

		@ParameterizedTest
		@ValueSource(ints = {-1, 32})
		void indexOutsideBothJawsReturnsEmpty(int index) {
			assertTrue(DentalGeometry.getToothRectangleCenter(WIDTH, HEIGHT, index).isEmpty());
		}
	}

	@Nested
	@DisplayName("getBrushCircleCenter()")
	class GetBrushCircleCenter {

		@ParameterizedTest(name = "{0} x {1}, {2} has center ({3}, {4})")
		@CsvSource({
				"301, 407, M,   150, 200",
				"300,   7, XXL, 150,   0",
				"300,   8, XXL, 150,   7",
				"  0,   0, XXS,   0,   0"
		})
		void usesWholePixelSpacing(int width, int height, Brush brush, int expectedX, int expectedY) {
			assertEquals(new EntityCenter(expectedX, expectedY),
					DentalGeometry.getBrushCircleCenter(width, height, brush));
		}

		@Test
		void rejectsNullBrush() {
			assertThrows(NullPointerException.class,
					() -> DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, null));
		}

		@Test
		@DisplayName("Anchor points of first and last circles")
		void firstAndLastCircles() {
			EntityCenter firstCircleExpected = new EntityCenter(200, 100);
			EntityCenter firstCircleActual = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, Brush.values()[0]);

			Brush lastBrush = Brush.values()[Brush.values().length - 1];
			EntityCenter lastCircleExpected = new EntityCenter(200, 700);
			EntityCenter lastCircleActual = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, lastBrush);

			assertAll(
					() -> assertEquals(firstCircleExpected, firstCircleActual),
					() -> assertEquals(lastCircleExpected, lastCircleActual)
			);
		}

		@ParameterizedTest(name = "Brush {0} circle has the same x as other")
		@EnumSource(Brush.class)
		void eachCircleHasTheSameX(Brush brush) {
			assertEquals(WIDTH / 2, DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush).x());
		}

		@Test
		@DisplayName("Y scale with bigger brush")
		void yScaleWithBrush() {
			List<Integer> list = Arrays.stream(Brush.values()).map(brush -> DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush).y())
					.toList();

			assertThat(list).isSorted().doesNotHaveDuplicates();

		}

		@Test
		@DisplayName("Distance between brushes is equal 100")
		void distanceBetweenBrushes() {
			List<Integer> list = Arrays.stream(Brush.values()).map(brush -> DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush).y())
					.toList();
			List<Integer> gaps = IntStream.range(0, list.size() - 1).map(i -> list.get(i + 1) - list.get(i)).boxed().toList();

			assertThat(gaps).hasSize(list.size() - 1).allSatisfy(gap -> assertThat(gap).isEqualTo(100));
		}

		@ParameterizedTest(name = "Brush {0} circle inside panel")
		@EnumSource(Brush.class)
		void brushInsidePanel(Brush brush) {
			int y = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush).y();
			assertAll(
					() -> assertTrue(() -> y - BRUSH_DIAMETER / 2 >= 0),
					() -> assertTrue(() -> y + BRUSH_DIAMETER / 2 <= HEIGHT)
			);
		}

		@Test
		@DisplayName("Brush circles don't cover each other")
		void brushCirclesDontCoverEachOther() {
			List<Integer> list = Arrays.stream(Brush.values()).map(brush -> DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush).y())
					.toList();

			List<Integer> gaps = IntStream.range(0, list.size() - 1).map(i -> list.get(i + 1) - list.get(i)).boxed().toList();

			assertThat(gaps).hasSize(list.size() - 1).allSatisfy(gap -> assertThat(gap).isGreaterThanOrEqualTo(BRUSH_DIAMETER));
		}

		@ParameterizedTest(name = "Brush {0} returns when it's clicked")
		@EnumSource(Brush.class)
		void brushReturnsWhenItIsClicked(Brush brush) {
			EntityCenter brushExpected = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush);
			assertEquals(Optional.of(brush), DentalGeometry.checkBrushClick(brushExpected.x(), brushExpected.y(), WIDTH, HEIGHT));
		}
	}
}
