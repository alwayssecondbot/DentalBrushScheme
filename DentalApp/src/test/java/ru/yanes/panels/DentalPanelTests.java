package ru.yanes.panels;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import ru.yanes.config.DentalGeometryConstants;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.yanes.models.Space;
import ru.yanes.config.UITheme;
import ru.yanes.controllers.DentalGeometry;
import ru.yanes.controllers.EntityCenter;
import ru.yanes.models.Brush;
import ru.yanes.models.Mouth;
import ru.yanes.models.Tooth;
import ru.yanes.state.BrushSelection;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.util.Arrays;

import static ru.yanes.config.DentalGeometryConstants.*;
import static org.junit.jupiter.api.Assertions.*;

/** Exercises the dental scheme through Swing painting, mouse presses and single-page printing. */
public class DentalPanelTests {

	private BrushSelection brushSelection;

	private Mouth mouth;

	private DentalPanel dentalPanel;
	/** Width of the panel under test, in pixels. */
	private static final int WIDTH = 1000;
	/** Includes both jaw offsets and the outer triangles beyond the jaw ellipses. */
	private static final int HEIGHT = 1100;
	/** Distinct marker and background colors expose missing outlines and hardcoded colors. */
	private static final UITheme THEME = UITheme.DEFAULT.toBuilder()
			.backgroundColor(new Color(226, 238, 241))
			.spaceOutlineColor(new Color(86, 23, 137))
			.build();

	@BeforeEach
	void setUp() {
		brushSelection = new BrushSelection();
		Brush selected = brushSelection.getSelectedBrush();
		if (selected != null) brushSelection.toggleSelection(selected);
		mouth = new Mouth();
		dentalPanel = createPanel(brushSelection, mouth, THEME);
	}

	/**
	 * Creates a dental panel with the given selection and theme and sets its real size to {@link #WIDTH} × {@link #HEIGHT}.
	 *
	 * @param selection shared selection state for the panel;
	 * @param mouth teeth and spaces shared with the test
	 * @param theme theme of the panel.
	 * @return a panel ready for clicks and rendering.
	 */
	private static DentalPanel createPanel(BrushSelection selection, Mouth mouth, UITheme theme) {
		DentalPanel panel = new DentalPanel(selection, mouth, theme);
		panel.setSize(WIDTH, HEIGHT);
		panel.doLayout();
		return panel;
	}

	/**
	 * Simulates a single left mouse press on the panel at the given point.
	 *
	 * @param x x-coordinate of the click inside the panel;
	 * @param y y-coordinate of the click inside the panel.
	 */
	private void click(int x, int y) {
		dentalPanel.dispatchEvent(new MouseEvent(
				dentalPanel,							// source - same panel
				MouseEvent.MOUSE_PRESSED,				// event type - listen mousePressed
				System.currentTimeMillis(),				// time
				0,										// modificators - none
				x, y,									// coordinates inside panel
				1,										// number of clicks
				false, MouseEvent.BUTTON1
		));
	}

	/**
	 * Paints the given panel into a new image of the size {@link #WIDTH} × {@link #HEIGHT}.
	 *
	 * @param panel the panel to paint.
	 * @return the image with the painted panel.
	 */
	private BufferedImage getRender(DentalPanel panel) {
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

	@Nested
	@DisplayName("Rendering")
	class DentalPanelRenderingTests {

		@Nested
		@DisplayName("Teeth rendering")
		class TeethRenderingTests {
			@Test
			@DisplayName("Only wisdom teeth start with the unavailable color")
			void eachToothHasRightColor() {
				BufferedImage image = getRender(dentalPanel);

				for (int i = 0; i < Mouth.TEETH_COUNT; ++i) {
					EntityCenter toothCenter = DentalGeometry.getToothCenter(WIDTH, HEIGHT, i);

					Color toothColor = getColorInPoint(toothCenter.x(), toothCenter.y(), image);

					if (mouth.getTooth(i).getPosition() % 10 == 8) {
						assertEquals(THEME.unavailableToothColor(), toothColor);
					} else {
						assertEquals(THEME.toothColor(), toothColor);
					}
				}
			}

			@Test
			@DisplayName("Background is visible between neighboring teeth")
			void eachPairOfTeethHasSpaceBetweenThem() {
				BufferedImage image = getRender(dentalPanel);

				for (int i = 0; i < Mouth.TEETH_COUNT; ++i) {
					if ((i + 1) % Mouth.TEETH_PER_JAW == 0) continue;

					EntityCenter toothCenter1 = DentalGeometry.getToothCenter(WIDTH, HEIGHT, i);
					EntityCenter toothCenter2 = DentalGeometry.getToothCenter(WIDTH, HEIGHT, i + 1);

					int averageX = (toothCenter1.x() + toothCenter2.x()) / 2;
					int averageY = (toothCenter1.y() + toothCenter2.y()) / 2;

					Color gapColor = getColorInPoint(averageX, averageY, image);

					assertEquals(THEME.backgroundColor(), gapColor);
				}
			}

			@Test
			@DisplayName("The tooth outline uses the theme color")
			void aToothHasOutlineWithDefiniteColor() {
				BufferedImage image = getRender(dentalPanel);
				EntityCenter toothCenter = DentalGeometry.getToothCenter(WIDTH, HEIGHT, 0);

				Color outlineColor = getColorInPoint(toothCenter.x() - (DentalGeometryConstants.TOOTH_HEIGHT / 2) -
								Math.round(DentalGeometryConstants.TOOTH_OUTLINE_THICKNESS / 2),
						toothCenter.y(), image);

				assertEquals(THEME.toothOutlineColor(), outlineColor);
			}

			@Test
			@DisplayName("Tooth fill follows availability")
			void unavailableToothHasUnavailableColor() {
				int availableIndex = 0;
				Tooth availableTooth = mouth.getTooth(availableIndex);
				EntityCenter availableToothCenter = DentalGeometry.getToothCenter(WIDTH, HEIGHT, availableIndex);
				availableTooth.setAvailable(true);

				int unavailableIndex = 1;
				Tooth unavailableTooth = mouth.getTooth(unavailableIndex);
				EntityCenter unavailableToothCenter = DentalGeometry.getToothCenter(WIDTH, HEIGHT,unavailableIndex);
				unavailableTooth.setAvailable(false);

				BufferedImage image = getRender(dentalPanel);


				Color availableColor = getColorInPoint(availableToothCenter.x(), availableToothCenter.y(), image);
				Color unavailableColor = getColorInPoint(unavailableToothCenter.x(), unavailableToothCenter.y(), image);

				assertAll(
						() -> assertNotEquals(availableColor, unavailableColor),
						() -> assertEquals(THEME.toothColor(), availableColor),
						() -> assertEquals(THEME.unavailableToothColor(), unavailableColor)
				);
			}
		}


		@Nested
		class SpaceRenderingTests {
			@Test
			@DisplayName("Empty markers appear on selection and disappear on deselection")
			void emptyMarkersAppearAndDisappearWithSelection() {
				assertAllMarkersVisible(false);
				brushSelection.toggleSelection(Brush.M);
				assertAllMarkersVisible(true);
				brushSelection.toggleSelection(Brush.M);
				assertAllMarkersVisible(false);
			}

			private void assertAllMarkersVisible(boolean expected) {
				BufferedImage image = getRender(dentalPanel);
				for (int i = 0; i < Mouth.SPACES_COUNT; i++) {
					for (boolean inner : new boolean[]{false, true}) {
						assertEquals(expected, hasOutline(image, i, inner),
								"Outline at space " + i + ", inner=" + inner);
					}
				}
			}

			@Test
			@DisplayName("Unavailable markers appear only while a brush is selected")
			void unavailableMarkersAreOnlyVisibleWithSelection() {
				disableNeighbors();
				assertSides(THEME.backgroundColor(), THEME.backgroundColor());
				brushSelection.toggleSelection(Brush.M);
				assertSides(THEME.unavailableSpaceColor(), THEME.unavailableSpaceColor());
			}
		}
	}

	/** Converts local triangle coordinates to image pixels using the jaw rotation. */
	private Point spacePoint(int index, double x, double y) {
		EntityCenter center = DentalGeometry.getSpaceCenter(WIDTH, HEIGHT, index);
		double angle = center.currentAngle() + Math.PI / 2;
		return new Point((int) Math.round(center.x() + x * Math.cos(angle) - y * Math.sin(angle)),
				(int) Math.round(center.y() + x * Math.sin(angle) + y * Math.cos(angle)));
	}

	private Point marker(int index, boolean inner) {
		return spacePoint(index, 0, inner ? INNER_SPACE_CENTER_Y : OUTER_SPACE_CENTER_Y);
	}

	/** Samples the first dash, allowing one pixel for rasterization after rotation. */
	private boolean hasOutline(BufferedImage image, int index, boolean inner) {
		int[] ys = inner ? innerSpaceTriangleY() : outerSpaceTriangleY();
		double dx = SPACE_WIDTH;
		double dy = ys[1] - ys[0];
		double fraction = 9.5 / Math.hypot(dx, dy);
		Point p = spacePoint(index, dx * fraction, ys[0] + dy * fraction);
		for (int x = p.x - 1; x <= p.x + 1; x++) {
			for (int y = p.y - 1; y <= p.y + 1; y++) {
				if (image.getRGB(x, y) == THEME.spaceOutlineColor().getRGB()) return true;
			}
		}
		return false;
	}

	private void clickMarker(int index, boolean inner) {
		Point p = marker(index, inner);
		click(p.x, p.y);
	}

	private void disableNeighbors() {
		Space space = mouth.getSpace(0);
		space.getLeftTooth().setAvailable(false);
		space.getRightTooth().setAvailable(false);
	}

	private void assertSides(Color outer, Color inner) {
		BufferedImage image = getRender(dentalPanel);
		assertMarkerColor(image, 0, false, outer);
		assertMarkerColor(image, 0, true, inner);
	}

	private void assertMarkerColor(BufferedImage image, int index, boolean inner, Color expected) {
		Point p = marker(index, inner);
		assertEquals(expected, getColorInPoint(p.x, p.y, image), "Space " + index + ", inner=" + inner);
	}

	@Nested
	class ClickHandlingTests {
		@ParameterizedTest
		@ValueSource(booleans = {false, true})
		@DisplayName("Two clicks restore each tooth with or without a selected brush")
		void everyToothTogglesTwice(boolean selectBrush) {
			if (selectBrush) brushSelection.toggleSelection(Brush.M);
			for (int i = 0; i < Mouth.TEETH_COUNT; i++) {
				Tooth tooth = mouth.getTooth(i);
				EntityCenter center = DentalGeometry.getToothCenter(WIDTH, HEIGHT, i);
				boolean initial = tooth.isAvailable();
				for (boolean expected : new boolean[]{!initial, initial}) {
					click(center.x(), center.y());
					assertEquals(expected, tooth.isAvailable(), "Tooth " + tooth.getPosition());
					assertEquals(expected ? THEME.toothColor() : THEME.unavailableToothColor(),
							getColorInPoint(center.x(), center.y(), getRender(dentalPanel)));
				}
			}
		}

		@ParameterizedTest
		@ValueSource(booleans = {false, true})
		@DisplayName("Spaces between unavailable teeth ignore clicks")
		void unavailableSpaceIgnoresPress(boolean selectBrush) {
			disableNeighbors();
			if (selectBrush) brushSelection.toggleSelection(Brush.M);
			clickMarker(0, false);
			clickMarker(0, true);
			assertNull(mouth.getSpace(0).getOuterBrush());
			assertNull(mouth.getSpace(0).getInnerBrush());
			Color expected = selectBrush ? THEME.unavailableSpaceColor() : THEME.backgroundColor();
			assertSides(expected, expected);
		}

		@ParameterizedTest
		@ValueSource(booleans = {false, true})
		@DisplayName("Without a selected brush, clicks preserve space contents")
		void clicksWithoutSelectionPreserveSpace(boolean occupied) {
			Brush expected = occupied ? Brush.M : null;
			if (occupied) mouth.getSpace(0).setOuterBrush(expected);
			clickMarker(0, false);
			clickMarker(0, true);
			assertEquals(expected, mouth.getSpace(0).getOuterBrush());
			assertNull(mouth.getSpace(0).getInnerBrush());
			assertSides(occupied ? Brush.M.getColor() : THEME.backgroundColor(), THEME.backgroundColor());
		}

		@ParameterizedTest
		@ValueSource(booleans = {false, true})
		@DisplayName("Every space keeps the brush on the chosen side after deselection")
		void everySpaceAcceptsBrushOnSelectedSide(boolean inner) {
			brushSelection.toggleSelection(Brush.M);
			for (int i = 0; i < Mouth.SPACES_COUNT; i++) clickMarker(i, inner);
			brushSelection.toggleSelection(Brush.M);
			BufferedImage image = getRender(dentalPanel);
			for (int i = 0; i < Mouth.SPACES_COUNT; i++) {
				Space space = mouth.getSpace(i);
				assertEquals(Brush.M, inner ? space.getInnerBrush() : space.getOuterBrush());
				assertMarkerColor(image, i, inner, Brush.M.getColor());
				assertMarkerColor(image, i, !inner, THEME.backgroundColor());
				assertFalse(hasOutline(image, i, !inner));
			}
		}

		@ParameterizedTest
		@EnumSource(Brush.class)
		@DisplayName("A second click removes the applied brush")
		void everyBrushCanBeAppliedAndRemoved(Brush brush) {
			brushSelection.toggleSelection(brush);
			clickMarker(0, true);
			assertSides(THEME.backgroundColor(), brush.getColor());
			clickMarker(0, true);
			assertNull(mouth.getSpace(0).getInnerBrush());
			BufferedImage image = getRender(dentalPanel);
			assertTrue(hasOutline(image, 0, true));
			assertTrue(hasOutline(image, 0, false));
		}

		@ParameterizedTest
		@ValueSource(booleans = {false, true})
		@DisplayName("Only the occupied side accepts a replacement brush")
		void oppositeSideIgnoresClickAndOccupiedSideAllowsReplacement(boolean inner) {
			brushSelection.toggleSelection(Brush.S);
			clickMarker(0, inner);
			brushSelection.toggleSelection(Brush.L);
			clickMarker(0, !inner);
			Space space = mouth.getSpace(0);
			assertEquals(Brush.S, inner ? space.getInnerBrush() : space.getOuterBrush());
			assertNull(inner ? space.getOuterBrush() : space.getInnerBrush());
			assertMarkerColor(getRender(dentalPanel), 0, inner, Brush.S.getColor());
			clickMarker(0, inner);
			assertMarkerColor(getRender(dentalPanel), 0, inner, Brush.L.getColor());
		}
	}

	private CommentTextArea commentField() {
		return Arrays.stream(dentalPanel.getComponents())
				.filter(c -> "commentTextArea".equals(c.getName()))
				.map(CommentTextArea.class::cast).findFirst().orElseThrow();
	}

	@Test
	@DisplayName("Editing teeth and spaces preserves the comment")
	void editingTheSchemePreservesTheComment() {
		CommentTextArea field = commentField();
		assertTrue(field.isEditable());
		field.setText("Upper jaw\nLower jaw");
		EntityCenter center = DentalGeometry.getToothCenter(WIDTH, HEIGHT, 0);
		click(center.x(), center.y());
		brushSelection.toggleSelection(Brush.S);
		clickMarker(0, true);
		assertEquals("Upper jaw\nLower jaw", field.getText());
	}

	@Test
	@DisplayName("Comment edits respect character and line limits")
	void commentFieldEnforcesConfiguredLimitsDuringEditing() {
		CommentTextArea field = commentField();
		int rows = ru.yanes.config.UIConstants.COMMENT_AREA_ROW_LIMIT;
		int columns = ru.yanes.config.UIConstants.COMMENT_AREA_COLUMN_LIMIT;
		String full = "a".repeat(rows * columns);
		field.setText(full);
		field.append("b");
		assertEquals(full, field.getText());
		field.replaceRange("bc", 0, 1);
		assertEquals(full, field.getText());
		field.replaceRange("b", 0, 1);
		assertEquals("b" + full.substring(1), field.getText());
		String lastLine = "x\n".repeat(rows - 1) + "x";
		field.setText(lastLine);
		field.append("\nx");
		assertEquals(lastLine, field.getText());
	}

	@Test
	@DisplayName("The scheme and comment print on one page")
	void firstPrintedPageContainsSchemeAndComment() throws PrinterException {
		Paper paper = new Paper();
		paper.setSize(WIDTH, HEIGHT);
		paper.setImageableArea(0, 0, WIDTH, HEIGHT);
		PageFormat format = new PageFormat();
		format.setPaper(paper);
		CommentTextArea field = commentField();
		field.setText("Upper jaw");
		BufferedImage page = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = page.createGraphics();
		try {
			assertEquals(Printable.PAGE_EXISTS, dentalPanel.print(graphics, format, 0));
			assertEquals(Printable.NO_SUCH_PAGE, dentalPanel.print(graphics, format, 1));
		} finally {
			graphics.dispose();
		}
		EntityCenter tooth = DentalGeometry.getToothCenter(WIDTH, HEIGHT, 1);
		assertEquals(THEME.toothColor(), getColorInPoint(tooth.x(), tooth.y(), page));
		BufferedImage withText = getRender(dentalPanel);
		field.setText("");
		BufferedImage empty = getRender(dentalPanel);
		int textPixels = 0;
		for (int y = field.getY(); y < field.getY() + field.getHeight(); y++) {
			for (int x = field.getX(); x < field.getX() + field.getWidth(); x++) {
				if (withText.getRGB(x, y) != empty.getRGB(x, y)) {
					assertEquals(withText.getRGB(x, y), page.getRGB(x, y));
					textPixels++;
				}
			}
		}
		assertTrue(textPixels > 0, "Comment text must contribute pixels to the printed page");
	}
}
