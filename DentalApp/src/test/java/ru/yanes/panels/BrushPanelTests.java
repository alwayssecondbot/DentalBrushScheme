package ru.yanes.panels;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import ru.yanes.config.UITheme;
import ru.yanes.controllers.DentalGeometry;
import ru.yanes.controllers.EntityCenter;
import ru.yanes.models.Brush;
import ru.yanes.state.BrushSelection;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;
import static ru.yanes.config.DentalGeometryConstants.*;

/**
 * Exercises palette mouse events and verifies rendered selection and theme colors.
 *
 * @see BrushPanel
 */
class BrushPanelTests {
	/** Shared selection state passed to the panel; the panel subscribes to it on creation. Created before each test. */
	private BrushSelection brushSelection;
	/** The panel under test with {@link #THEME}, created before each test with the size {@link #WIDTH} × {@link #HEIGHT}. */
	private BrushPanel brushPanel;
	/** Width of the panel under test, in pixels. */
	private static final int WIDTH = 400;
	/**
	 * Height of the panel under test, in pixels. It is large enough so that brush circles
	 * ({@code BRUSH_DIAMETER = 70}) don't overlap: spacing = {@code HEIGHT / (brushCount + 1) = 100}.
	 */
	private static final int HEIGHT = 800;
	/** Theme of the panel in most tests: the default look of the application. */
	private static final UITheme THEME = UITheme.DEFAULT;
	/**
	 * A theme with unusual colors that differ from {@link UITheme#DEFAULT} and from all brush colors.
	 * Used to check that the panel takes its colors from the theme and not from hardcoded values.
	 */
	private static final UITheme CONTRAST_THEME = UITheme.DEFAULT.toBuilder()
			.backgroundColor(new Color(255, 255, 0))
			.selectionShadowColor(new Color(0, 255, 255))
			.build();

	/**
	 * Creates a new selection and a new panel with {@link #THEME}, and sets the real size of the panel.
	 */
	@BeforeEach
	void setUp() {
		brushSelection = new BrushSelection();
		brushPanel = createPanel(brushSelection, THEME);
	}

	/**
	 * Creates a brush panel with the given selection and theme and sets its real size to {@link #WIDTH} × {@link #HEIGHT}.
	 *
	 * @param selection shared selection state for the panel;
	 * @param theme theme of the panel.
	 * @return a panel ready for clicks and rendering.
	 */
	private static BrushPanel createPanel(BrushSelection selection, UITheme theme) {
		BrushPanel panel = new BrushPanel(selection, theme);
		panel.setSize(WIDTH, HEIGHT);
		return panel;
	}

	/**
	 * Simulates a single left mouse press on the panel at the given point.
	 *
	 * @param x x-coordinate of the click inside the panel;
	 * @param y y-coordinate of the click inside the panel.
	 */
	private void click(int x, int y) {
		brushPanel.dispatchEvent(new MouseEvent(
				brushPanel,								// source - same panel
				MouseEvent.MOUSE_PRESSED,				// event type - listen mousePressed
				System.currentTimeMillis(),				// time
				0,										// modificators - none
				x, y,									// coordinates inside panel
				1,										// number of clicks
				false									// not context menu call
		));
	}

	/**
	 * Paints the given panel into a new image of the size {@link #WIDTH} × {@link #HEIGHT}.
	 *
	 * @param panel the panel to paint.
	 * @return the image with the painted panel.
	 */
	private BufferedImage getRender(BrushPanel panel) {
		BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		panel.paint(g);

		g.dispose();
		return image;
	}

	/**
	 * Reads the color of a single pixel of the image.
	 *
	 * @param x x-coordinate of the pixel;
	 * @param y y-coordinate of the pixel;
	 * @param image the image to read from.
	 * @return the color of the pixel.
	 */
	private Color getColorInPoint(int x, int y, BufferedImage image) {
		return new Color(image.getRGB(x, y));
	}

	/**
	 * Y-coordinate of a point inside the visible part of the selection shadow ring, below the brush circle.
	 * <p>
	 * The shadow is shifted to the right and down, so its visible part is the widest below the circle.
	 *
	 * @param y y-coordinate of the brush circle center.
	 * @return y-coordinate of the point on the shadow ring.
	 */
	private static int getSelectedOutlineStrokeY(int y) {
		return y + (BRUSH_DIAMETER / 2) + (int) Math.ceil(SELECTION_SHADOW_THICKNESS / 2);
	}

	@Nested
	@DisplayName("Click handling")
	class BrushPanelClickHandlingTests {
		@ParameterizedTest(name = "Click on the center of {0} brush's circle")
		@EnumSource(Brush.class)
		@DisplayName("Clicking a swatch selects its brush")
		void clickOnEachBrushCircle(Brush brush) {
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush);
			click(entityCenter.x(), entityCenter.y());
			assertEquals(brush, brushSelection.getSelectedBrush());
		}

		@Test
		@DisplayName("Clicking a swatch twice clears the selection")
		void clickOnBrushTwiceUnsetIt() {
			Brush brush = Brush.values()[3];
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush);

			click(entityCenter.x(), entityCenter.y());
			Brush selectedBrush = brushSelection.getSelectedBrush();
			click(entityCenter.x(), entityCenter.y());

			assertAll(
					() -> assertEquals(brush, selectedBrush),
					() -> assertNull(brushSelection.getSelectedBrush())
			);
		}

		@Test
		@DisplayName("Clicking a second swatch selects its brush")
		void twoClickOnDifferentBrushes() {
			Brush brush1 = Brush.values()[2];
			EntityCenter entityCenter1 = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush1);
			click(entityCenter1.x(), entityCenter1.y());
			Brush firstBrush = brushSelection.getSelectedBrush();

			Brush brush2 = Brush.values()[3];
			EntityCenter entityCenter2 = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush2);
			click(entityCenter2.x(), entityCenter2.y());

			assertAll(
					() -> assertEquals(brush1, firstBrush),
					() -> assertEquals(brush2, brushSelection.getSelectedBrush())
			);
		}

		@Test
		@DisplayName("Clicking between swatches leaves the selection empty")
		void clickBetweenBrushesDoNothing() {
			EntityCenter entityCenter1 = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, Brush.values()[0]);
			EntityCenter entityCenter2 = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, Brush.values()[1]);

			click(entityCenter1.x(), (entityCenter1.y() + entityCenter2.y()) / 2);
			assertNull(brushSelection.getSelectedBrush());
		}

		@Test
		@DisplayName("Clicking the swatch edge selects its brush")
		void clickOnBrushEdgeSetsIt() {
			Brush brush = Brush.values()[2];
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush);

			click(entityCenter.x(), entityCenter.y() + (BRUSH_DIAMETER) / 2);
			assertEquals(brush, brushSelection.getSelectedBrush());
		}

		@Test
		@DisplayName("A click one pixel below the swatch misses")
		void clickOnOnePixelDownEdgeDoNothing() {
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, Brush.L);

			click(entityCenter.x(), entityCenter.y() + (BRUSH_DIAMETER) / 2 + 1);
			assertNull(brushSelection.getSelectedBrush());
		}
	}

	@Nested
	@DisplayName("Rendering")
	class BrushPanelRenderingTests {

		@Test
		@DisplayName("The palette renders with an empty selection")
		void paintingPanelDoesntThrowException() {
			assertDoesNotThrow(() -> getRender(brushPanel));
		}

		@ParameterizedTest(name = "Brush {0} has correct own color")
		@EnumSource(Brush.class)
		@DisplayName("Each swatch uses its brush color")
		void brushHasCorrectOwnColor(Brush brush) {
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush);

			BufferedImage image = getRender(brushPanel);
			assertEquals(brush.getColor(), getColorInPoint(
					entityCenter.x(),
					entityCenter.y() + (BRUSH_DIAMETER / 2) - (int) Math.ceil(BRUSH_OUTLINE_THICKNESS * 2), image));
		}

		@Test
		@DisplayName("Background has the theme background color")
		void backgroundHasReceivedColor() {
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, Brush.values()[0]);

			BufferedImage image = getRender(brushPanel);
			assertEquals(THEME.backgroundColor(), getColorInPoint(entityCenter.x() - BRUSH_DIAMETER, entityCenter.y() - BRUSH_DIAMETER, image));
		}

		@ParameterizedTest(name = "Brush {0} doesn't have the selection shadow when nothing is selected")
		@EnumSource(Brush.class)
		@DisplayName("An empty selection shows no selection shadow")
		void brushDoesntHaveOutline(Brush brush) {
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush);

			BufferedImage image = getRender(brushPanel);
			assertNotEquals(THEME.selectionShadowColor(), getColorInPoint(entityCenter.x(), getSelectedOutlineStrokeY(entityCenter.y()), image));
		}

		@ParameterizedTest(name = "Selected brush {0} has the selection shadow")
		@EnumSource(Brush.class)
		@DisplayName("The selected swatch has a shadow")
		void brushHasOutline(Brush brush) {
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush);
			brushSelection.toggleSelection(brush);

			BufferedImage image = getRender(brushPanel);
			assertEquals(THEME.selectionShadowColor(), getColorInPoint(entityCenter.x(), getSelectedOutlineStrokeY(entityCenter.y()), image));
		}

		@ParameterizedTest(name = "Selected brush {0} has the selection shadow but others don't")
		@EnumSource(Brush.class)
		@DisplayName("Only the selected swatch has a shadow")
		void onlySelectedBrushHasOutlineStroke(Brush brush) {
			brushSelection.toggleSelection(brush);

			BufferedImage image = getRender(brushPanel);

			for (Brush b : Brush.values()) {
				EntityCenter bCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, b);
				if (Objects.equals(b, brush)) {
					assertEquals(THEME.selectionShadowColor(), getColorInPoint(bCenter.x(), getSelectedOutlineStrokeY(bCenter.y()), image));
				} else {
					assertNotEquals(THEME.selectionShadowColor(), getColorInPoint(bCenter.x(), getSelectedOutlineStrokeY(bCenter.y()), image));
				}
			}
		}
	}

	@Nested
	@DisplayName("Rendering with a contrast theme")
	class BrushPanelContrastThemeTests {

		@Test
		@DisplayName("Contrast theme colors differ from the defaults")
		void contrastThemeDiffersFromDefault() {
			assertAll(
					() -> assertNotEquals(UITheme.DEFAULT.backgroundColor(), CONTRAST_THEME.backgroundColor()),
					() -> assertNotEquals(UITheme.DEFAULT.selectionShadowColor(), CONTRAST_THEME.selectionShadowColor())
			);
		}

		@Test
		@DisplayName("Background is painted with the background color of the panel's theme")
		void backgroundUsesThemeColor() {
			BrushPanel panel = createPanel(new BrushSelection(), CONTRAST_THEME);
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, Brush.values()[0]);

			BufferedImage image = getRender(panel);
			assertEquals(CONTRAST_THEME.backgroundColor(),
					getColorInPoint(entityCenter.x() - BRUSH_DIAMETER, entityCenter.y() - BRUSH_DIAMETER, image));
		}

		@ParameterizedTest(name = "Selection shadow of {0} is painted with the shadow color of the panel's theme")
		@EnumSource(Brush.class)
		@DisplayName("The selection shadow uses the theme color")
		void selectionShadowUsesThemeColor(Brush brush) {
			BrushSelection selection = new BrushSelection();
			BrushPanel panel = createPanel(selection, CONTRAST_THEME);
			EntityCenter entityCenter = DentalGeometry.getBrushCircleCenter(WIDTH, HEIGHT, brush);
			selection.toggleSelection(brush);

			BufferedImage image = getRender(panel);
			assertEquals(CONTRAST_THEME.selectionShadowColor(),
					getColorInPoint(entityCenter.x(), getSelectedOutlineStrokeY(entityCenter.y()), image));
		}
	}
}
