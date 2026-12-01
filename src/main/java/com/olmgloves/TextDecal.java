package com.olmgloves;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Draws text as a flat "decal" stretched between three screen points, so it follows a surface
 * as it moves and turns. Shared with the preview tool.
 */
public final class TextDecal
{
	private TextDecal()
	{
	}

	/**
	 * Renders the text, one line per "|" or word wrap point, onto a transparent image with an outline.
	 */
	public static BufferedImage makeImage(String text, Color fill, Color outline)
	{
		String[] lines = text.trim().toUpperCase().split("\\s*\\|\\s*");
		Font font = new Font(Font.SANS_SERIF, Font.BOLD, 64);

		BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D pg = probe.createGraphics();
		FontMetrics fm = pg.getFontMetrics(font);
		int width = 1;
		for (String line : lines)
		{
			width = Math.max(width, fm.stringWidth(line));
		}
		pg.dispose();

		int pad = 10;
		int lineHeight = fm.getAscent();
		int gap = lineHeight / 5;
		int height = lines.length * lineHeight + (lines.length - 1) * gap;
		BufferedImage img = new BufferedImage(width + pad * 2, height + pad * 2, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		for (int i = 0; i < lines.length; i++)
		{
			int x = pad + (width - fm.stringWidth(lines[i])) / 2;
			int y = pad + lineHeight * (i + 1) + gap * i - fm.getDescent() / 2;
			GlyphVector gv = font.createGlyphVector(g.getFontRenderContext(), lines[i]);
			Shape shape = gv.getOutline(x, y);
			g.setColor(outline);
			g.setStroke(new BasicStroke(8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(shape);
			g.setColor(fill);
			g.fill(shape);
		}
		g.dispose();
		return img;
	}

	/**
	 * Centres an image on a transparent canvas with the given width/height ratio, so it keeps its
	 * own shape when stretched over a decal area of that ratio. The source image is not changed.
	 */
	public static BufferedImage fitToAspect(BufferedImage img, double aspect)
	{
		int w = img.getWidth();
		int h = img.getHeight();
		int canvasW = Math.max(w, (int) Math.round(h * aspect));
		int canvasH = Math.max(h, (int) Math.round(w / aspect));
		BufferedImage canvas = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = canvas.createGraphics();
		g.drawImage(img, (canvasW - w) / 2, (canvasH - h) / 2, null);
		g.dispose();
		return canvas;
	}

	/**
	 * Draws the image so its bottom-left corner lands on (ox, oy), bottom-right on (ux, uy) and
	 * top-left on (vx, vy). If those points are mirrored (we are looking at the other side of the
	 * surface) the image is flipped so the text still reads left to right.
	 *
	 * @param minArea skip drawing when the decal is this small on screen (surface seen edge-on)
	 */
	public static void draw(Graphics2D g, BufferedImage img,
		double ox, double oy, double ux, double uy, double vx, double vy, double minArea)
	{
		draw(g, img, ox, oy, ux, uy, vx, vy, minArea, 1.0);
	}

	/**
	 * As above, with the decal area grown (or shrunk) around its centre by {@code scale}.
	 */
	public static void draw(Graphics2D g, BufferedImage img,
		double ox, double oy, double ux, double uy, double vx, double vy, double minArea, double scale)
	{
		if (scale != 1.0)
		{
			// Centre of the parallelogram is halfway between bottom-right and top-left
			double cx = (ux + vx) / 2, cy = (uy + vy) / 2;
			ox = cx + (ox - cx) * scale;
			oy = cy + (oy - cy) * scale;
			ux = cx + (ux - cx) * scale;
			uy = cy + (uy - cy) * scale;
			vx = cx + (vx - cx) * scale;
			vy = cy + (vy - cy) * scale;
		}

		double ax = ux - ox, ay = uy - oy; // along the bottom edge
		double bx = ox - vx, by = oy - vy; // top-left down to bottom-left
		double cross = ax * by - ay * bx;
		if (Math.abs(cross) < minArea)
		{
			return;
		}

		if (cross < 0)
		{
			// Seen from behind: swap left and right so the text isn't mirrored
			double nox = ux, noy = uy;
			double nux = ox, nuy = oy;
			double nvx = vx + ax, nvy = vy + ay;
			ox = nox;
			oy = noy;
			ux = nux;
			uy = nuy;
			vx = nvx;
			vy = nvy;
			ax = ux - ox;
			ay = uy - oy;
			bx = ox - vx;
			by = oy - vy;
		}

		// Text "up" is the bottom-left -> top-left direction. If that points down the screen,
		// turn the decal 180 degrees so it stays upright (with a little slack to stop flicker).
		double upX = vx - ox, upY = vy - oy;
		if (upY > 0.25 * Math.sqrt(upX * upX + upY * upY))
		{
			double nox = vx + ax, noy = vy + ay; // old top-right
			double nux = vx, nuy = vy;           // old top-left
			double nvx = ux, nvy = uy;           // old bottom-right
			ox = nox;
			oy = noy;
			ux = nux;
			uy = nuy;
			vx = nvx;
			vy = nvy;
			ax = ux - ox;
			ay = uy - oy;
			bx = ox - vx;
			by = oy - vy;
		}

		double w = img.getWidth();
		double h = img.getHeight();
		AffineTransform t = new AffineTransform(ax / w, ay / w, bx / h, by / h, vx, vy);

		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g2.setComposite(AlphaComposite.SrcOver);
		g2.drawImage(img, t, null);
		g2.dispose();
	}
}
