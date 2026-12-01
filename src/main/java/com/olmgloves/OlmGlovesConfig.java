package com.olmgloves;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(OlmGlovesConfig.GROUP)
public interface OlmGlovesConfig extends Config
{
	String GROUP = "olmgloves";

	@ConfigItem(
		keyName = "gloveColour",
		name = "Glove colour",
		description = "Colour of the gloves. The claw's own shading is kept, so it still looks 3D.",
		position = 1
	)
	default Color gloveColour()
	{
		return new Color(90, 55, 30);
	}

	enum Decal
	{
		LOGO,
		TEXT,
		NONE
	}

	@ConfigItem(
		keyName = "decal",
		name = "Glove decal",
		description = "What to show on the back of each glove: the skull logo, your own text, or nothing.",
		position = 2
	)
	default Decal decal()
	{
		return Decal.LOGO;
	}

	@ConfigItem(
		keyName = "gloveText",
		name = "Glove text",
		description = "Text on the gloves when Glove decal is set to Text. Use | for a new line.",
		position = 3
	)
	default String gloveText()
	{
		return "IS IT|RARE";
	}

	@ConfigItem(
		keyName = "textColour",
		name = "Text colour",
		description = "Colour of the glove text. It always gets a black outline.",
		position = 4
	)
	default Color textColour()
	{
		return new Color(255, 215, 0);
	}

	@ConfigItem(
		keyName = "testClaws",
		name = "Test claws",
		description = "Spawn both Olm claws next to you, with gloves, so you can see them without a raid. "
			+ "Only you can see them. Turn off and on again to move them to where you are standing.",
		position = 5
	)
	default boolean testClaws()
	{
		return false;
	}

	@ConfigItem(
		keyName = "debugInfo",
		name = "Debug info",
		description = "Show the object id and model face count above each claw, and whether the gloves fit.",
		position = 6
	)
	default boolean debugInfo()
	{
		return false;
	}
}
