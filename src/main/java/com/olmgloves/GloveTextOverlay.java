package com.olmgloves;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.util.ImageUtil;

/**
 * Draws the glove decal (skull logo or text) on the back of each claw, following the hand as it
 * animates. It is drawn over the scene, so it can show through anything passing in front of the hand.
 */
class GloveTextOverlay extends Overlay
{
	/** Below this on-screen size the hand is side-on to the camera, so the decal is hidden. */
	private static final double MIN_AREA = 120;

	/** Width / height of the decal area set by the anchors (see TextAnchors in the tools project). */
	private static final double DECAL_ASPECT = 1 / 0.62;

	/** The logo is limited by the area's height, so it is drawn larger to fill the back of the hand. */
	private static final double LOGO_SCALE = 1.4;

	private final Client client;
	private final OlmGlovesPlugin plugin;
	private final OlmGlovesConfig config;

	private final BufferedImage logo;

	private BufferedImage textImage;
	private String imageText;
	private Color imageColour;

	@Inject
	GloveTextOverlay(Client client, OlmGlovesPlugin plugin, OlmGlovesConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		this.logo = TextDecal.fitToAspect(ImageUtil.loadImageResource(OlmGlovesPlugin.class, "logo.png"), DECAL_ASPECT);
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		BufferedImage decal = currentDecal();
		if (decal == null)
		{
			return null;
		}

		int[] x2d = new int[3];
		int[] y2d = new int[3];

		synchronized (plugin.getTextCorners())
		{
			for (Map.Entry<GlovedClaw, float[]> entry : plugin.getTextCorners().entrySet())
			{
				GlovedClaw claw = entry.getKey();
				float[] c = entry.getValue();

				// Model space: x, y (vertical, down is positive), z. Perspective wants x, z, then height.
				float[] xs = {c[0], c[3], c[6]};
				float[] zs = {c[2], c[5], c[8]};
				float[] heights = {c[1], c[4], c[7]};

				Perspective.modelToCanvas(client, claw.worldView(client), 3,
					claw.x(), claw.y(), claw.z(), claw.orientation(),
					xs, zs, heights, x2d, y2d);

				if (x2d[0] == Integer.MIN_VALUE || x2d[1] == Integer.MIN_VALUE || x2d[2] == Integer.MIN_VALUE)
				{
					// A corner is behind the camera
					continue;
				}

				TextDecal.draw(graphics, decal, x2d[0], y2d[0], x2d[1], y2d[1], x2d[2], y2d[2], MIN_AREA,
					decal == logo ? LOGO_SCALE : 1.0);
			}
		}

		return null;
	}

	private BufferedImage currentDecal()
	{
		switch (config.decal())
		{
			case LOGO:
				return logo;
			case TEXT:
				String text = config.gloveText();
				if (text == null || text.trim().isEmpty())
				{
					return null;
				}
				Color colour = config.textColour();
				if (textImage == null || !text.equals(imageText) || !colour.equals(imageColour))
				{
					textImage = TextDecal.makeImage(text, colour, Color.BLACK);
					imageText = text;
					imageColour = colour;
				}
				return textImage;
			default:
				return null;
		}
	}
}
