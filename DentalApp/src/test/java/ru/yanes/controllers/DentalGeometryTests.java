package ru.yanes.controllers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.yanes.models.Brush;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static ru.yanes.config.DentalGeometryConstants.*;

/** Verifies jaw layout, panel-relative coordinates and the inclusive boundaries of click targets. */
class DentalGeometryTests {
	private static final int WIDTH = 1200;
	private static final int HEIGHT = 1000;

	@ParameterizedTest
	@CsvSource({
			"0, 254, 392, 1.05", "7, 567, 31, 1.47", "15, 945, 392, 1.95",
			"16, 254, 607, 0.95", "24, 632, 968, 0.47", "31, 945, 607, 0.05"
	})
	@DisplayName("Each tooth lies on its jaw arc")
	void locatesToothOnItsJaw(int index, int x, int y, double angleInPi) {
		assertCenter(DentalGeometry.getToothCenter(WIDTH, HEIGHT, index), x, y, angleInPi);
		assertEquals(Optional.of(index), DentalGeometry.checkAllTeethClick(x, y, WIDTH, HEIGHT));
	}

	@ParameterizedTest
	@CsvSource({
			"0, 260, 353, 1.08", "14, 939, 353, 1.92",
			"15, 260, 646, 0.92", "29, 939, 646, 0.08"
	})
	@DisplayName("Each space lies between neighboring teeth")
	void locatesSpaceBetweenNeighborsOnSameJaw(int index, int x, int y, double angleInPi) {
		assertCenter(DentalGeometry.getSpaceCenter(WIDTH, HEIGHT, index), x, y, angleInPi);
	}

	private static void assertCenter(EntityCenter center, int x, int y, double angleInPi) {
		assertAll(
				() -> assertEquals(x, center.x()),
				() -> assertEquals(y, center.y()),
				() -> assertEquals(angleInPi * Math.PI, center.currentAngle(), 1e-12)
		);
	}

	@Test
	@DisplayName("Resizing moves centers and click targets together")
	void resizingTranslatesCentersAndClickTargets() {
		int width = WIDTH + 201;
		int height = HEIGHT + 101;
		assertCenter(DentalGeometry.getToothCenter(width, height, 7), 667, 81, 1.47);
		assertCenter(DentalGeometry.getSpaceCenter(width, height, 15), 360, 696, 0.92);
		assertEquals(Optional.of(7), DentalGeometry.checkAllTeethClick(667, 81, width, height));
		assertEquals(Optional.of(new SpaceHit(15, true)), DentalGeometry.checkAllSpacesHit(395, 687, width, height));
	}

	@ParameterizedTest
	@ValueSource(ints = {-1, 32})
	@DisplayName("Invalid tooth indices are rejected")
	void rejectsInvalidToothIndex(int index) {
		assertThrows(IndexOutOfBoundsException.class, () -> DentalGeometry.getToothCenter(WIDTH, HEIGHT, index));
	}

	@ParameterizedTest
	@ValueSource(ints = {-1, 30})
	@DisplayName("Invalid space indices are rejected")
	void rejectsInvalidSpaceIndex(int index) {
		assertThrows(IndexOutOfBoundsException.class, () -> DentalGeometry.getSpaceCenter(WIDTH, HEIGHT, index));
	}

	@Test
	@DisplayName("Tooth clicks include the radius boundary")
	void toothHitIncludesRadiusBoundary() {
		int edgeX = 254 - TOOTH_CLICK_RADIUS;
		assertEquals(Optional.of(0), DentalGeometry.checkAllTeethClick(edgeX, 392, WIDTH, HEIGHT));
		assertTrue(DentalGeometry.checkAllTeethClick(edgeX - 1, 392, WIDTH, HEIGHT).isEmpty());
	}

	@ParameterizedTest
	@CsvSource({
			"0, false, 225, 344", "0, true, 295, 362",
			"14, true, 904, 362", "15, false, 225, 655",
			"29, true, 904, 637", "29, false, 974, 655"
	})
	@DisplayName("Clicks identify the space and its side")
	void identifiesSideOfSpace(int index, boolean inner, int x, int y) {
		assertEquals(Optional.of(new SpaceHit(index, inner)), DentalGeometry.checkAllSpacesHit(x, y, WIDTH, HEIGHT));
	}

	@Test
	@DisplayName("Space clicks include the radius around the triangle center")
	void spaceHitIncludesRadiusAroundTriangleCentroid() {
		int edgeX = 225 - SPACE_CLICK_RADIUS;
		assertEquals(Optional.of(new SpaceHit(0, false)), DentalGeometry.checkAllSpacesHit(edgeX, 344, WIDTH, HEIGHT));
		assertTrue(DentalGeometry.checkAllSpacesHit(edgeX - 1, 344, WIDTH, HEIGHT).isEmpty());
	}

	@ParameterizedTest
	@CsvSource({"XXS, 100", "XS, 200", "S, 300", "M, 400", "L, 500", "XL, 600", "XXL, 700"})
	@DisplayName("Each swatch center selects its brush")
	void locatesAndHitsEachBrush(Brush brush, int y) {
		assertEquals(new EntityCenter(200, y, 0), DentalGeometry.getBrushCircleCenter(401, 807, brush));
		assertEquals(Optional.of(brush), DentalGeometry.checkBrushClick(200, y, 401, 807));
	}

	@ParameterizedTest
	@EnumSource(Brush.class)
	@DisplayName("Very short panels collapse swatch spacing")
	void tinyPanelCollapsesBrushSpacing(Brush brush) {
		assertEquals(new EntityCenter(0, 0, 0), DentalGeometry.getBrushCircleCenter(1, 7, brush));
	}

	@Test
	@DisplayName("Swatch clicks include the circle edge")
	void brushHitIncludesCircleBoundary() {
		int edgeX = 200 + BRUSH_DIAMETER / 2;
		assertEquals(Optional.of(Brush.M), DentalGeometry.checkBrushClick(edgeX, 400, 400, 800));
		assertTrue(DentalGeometry.checkBrushClick(edgeX + 1, 400, 400, 800).isEmpty());
	}

	@Test
	@DisplayName("Swatch lookup rejects a null brush")
	void rejectsNullBrush() {
		assertThrows(NullPointerException.class, () -> DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, null));
	}
}
