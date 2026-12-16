package ru.yanes.panels;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import ru.yanes.config.UITheme;
import ru.yanes.models.Mouth;
import ru.yanes.state.BrushSelection;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

public class DentalPanelTests {

	private BrushSelection brushSelection;

	private Mouth mouth;

	private DentalPanel dentalPanel;
	/** Width of the panel under test, in pixels. */
	private static final int WIDTH = 1000;
	/**
	 * Height of the panel under test, in pixels. It is large enough so that brush circles
	 * ({@code BRUSH_DIAMETER = 70}) don't overlap: spacing = {@code HEIGHT / (brushCount + 1) = 100}.
	 */
	private static final int HEIGHT = 1000;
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

	@BeforeEach
	void setUp() throws Exception {
		brushSelection = new BrushSelection();
		mouth = new Mouth();
		dentalPanel = createPanel(brushSelection, mouth, THEME);
	}

	/**
	 * Creates a brush panel with the given selection and theme and sets its real size to {@link #WIDTH} × {@link #HEIGHT}.
	 *
	 * @param selection shared selection state for the panel;
	 * @param theme theme of the panel.
	 * @return a panel ready for clicks and rendering.
	 */
	private static DentalPanel createPanel(BrushSelection selection, Mouth mouth, UITheme theme) {
		DentalPanel panel = new DentalPanel(selection, mouth, theme);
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
		dentalPanel.dispatchEvent(new MouseEvent(
				dentalPanel,							// source - same panel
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
	private BufferedImage getRender(DentalPanel panel) {
		BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = image.createGraphics();
		panel.paint(g);

		g.dispose();
		return image;
	}

//	@Nested
//	@DisplayName("Rendering")
//	class RenderingTests {
//
//		@Test
//		@DisplayName("Each tooth has right color")
//		void eachToothHasRightColor() {
//			BufferedImage image = getRender(dentalPanel);
//
//			Map<Integer, Color> colorMap = new HashMap<Integer, Color>();
//
//			assertThat();
//		}
//	}
}
