package com.olmgloves;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/**
 * Debug text above each claw: which claw, face count, and whether it matches the glove face list.
 */
class OlmGlovesOverlay extends Overlay
{
	private final Client client;
	private final OlmGlovesPlugin plugin;
	private final OlmGlovesConfig config;

	@Inject
	OlmGlovesOverlay(Client client, OlmGlovesPlugin plugin, OlmGlovesConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.debugInfo())
		{
			return null;
		}

		synchronized (plugin.getClaws())
		{
			for (GlovedClaw glovedClaw : plugin.getClaws().values())
			{
				Claw claw = glovedClaw.getClaw();
				Integer faces = plugin.getFaceCount(glovedClaw);
				boolean fits = faces != null && faces == claw.getExpectedFaces();
				String text = glovedClaw.label() + " faces " + faces
					+ (fits ? " (gloved)" : " (expected " + claw.getExpectedFaces() + ")");

				LocalPoint location = glovedClaw.location();
				if (location == null)
				{
					continue;
				}
				Point point = Perspective.getCanvasTextLocation(client, graphics, location, text, 300);
				if (point != null)
				{
					OverlayUtil.renderTextLocation(graphics, point, text, fits ? Color.GREEN : Color.RED);
				}
			}
		}

		return null;
	}
}
