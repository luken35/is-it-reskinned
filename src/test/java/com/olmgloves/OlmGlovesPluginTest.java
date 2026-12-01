package com.olmgloves;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

/**
 * Starts a RuneLite dev client with the plugin loaded. Run with: gradlew run
 */
public class OlmGlovesPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(OlmGlovesPlugin.class);
		RuneLite.main(args);
	}
}
