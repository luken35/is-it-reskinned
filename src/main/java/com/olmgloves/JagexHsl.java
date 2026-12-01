package com.olmgloves;

import java.awt.Color;

/**
 * The game packs face colours as 16-bit HSL: hue (6 bits) | saturation (3 bits) | lightness (7 bits).
 */
final class JagexHsl
{
	private JagexHsl()
	{
	}

	/**
	 * Returns {hue 0-63, saturation 0-7, lightness 0-127} for an RGB colour.
	 */
	static int[] fromColor(Color colour)
	{
		float r = colour.getRed() / 255f;
		float g = colour.getGreen() / 255f;
		float b = colour.getBlue() / 255f;

		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float l = (max + min) / 2f;
		float h = 0f;
		float s = 0f;

		if (max != min)
		{
			float d = max - min;
			s = l > 0.5f ? d / (2f - max - min) : d / (max + min);
			if (max == r)
			{
				h = (g - b) / d + (g < b ? 6f : 0f);
			}
			else if (max == g)
			{
				h = (b - r) / d + 2f;
			}
			else
			{
				h = (r - g) / d + 4f;
			}
			h /= 6f;
		}

		int hue = Math.min(63, (int) (h * 64f));
		int sat = Math.min(7, (int) (s * 8f));
		int light = Math.min(127, (int) (l * 127f));
		return new int[]{hue, sat, light};
	}

	/**
	 * Average lightness of the claw's bare skin before lighting (its face colours are 90 to 117).
	 * A face lit exactly this bright gets the glove colour's own lightness.
	 */
	private static final int SKIN_LIGHTNESS = 105;

	/**
	 * Recolours an already-lit face colour. The glove colour's lightness is scaled by how much
	 * brighter or darker the lighting made this face, so the glove keeps its shading but matches
	 * the colour picked rather than the pale skin underneath.
	 */
	static int recolour(int litColour, int[] target)
	{
		int shading = litColour & 0x7F;
		int light = Math.max(2, Math.min(127, target[2] * shading / SKIN_LIGHTNESS));
		return (target[0] << 10) | (target[1] << 7) | light;
	}
}
