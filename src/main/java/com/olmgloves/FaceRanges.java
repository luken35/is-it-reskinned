package com.olmgloves;

import java.util.BitSet;

/**
 * Parses a face selection like "0-120,140,200-260".
 */
final class FaceRanges
{
	private final BitSet faces;

	private FaceRanges(BitSet faces)
	{
		this.faces = faces;
	}

	static FaceRanges parse(String text)
	{
		BitSet set = new BitSet();
		for (String part : text.split(","))
		{
			String p = part.trim();
			if (p.isEmpty())
			{
				continue;
			}

			int dash = p.indexOf('-');
			if (dash > 0)
			{
				int from = Integer.parseInt(p.substring(0, dash).trim());
				int to = Integer.parseInt(p.substring(dash + 1).trim());
				set.set(from, to + 1);
			}
			else
			{
				set.set(Integer.parseInt(p));
			}
		}
		return new FaceRanges(set);
	}

	boolean contains(int face)
	{
		return faces.get(face);
	}

	int count()
	{
		return faces.cardinality();
	}
}
