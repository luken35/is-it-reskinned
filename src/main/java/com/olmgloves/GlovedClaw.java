package com.olmgloves;

import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.Model;
import net.runelite.api.Renderable;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/**
 * A claw being gloved: either the real scenery object at Olm, or a test copy spawned next to
 * the player (a client-side RuneLiteObject only you can see).
 */
final class GlovedClaw
{
	private final Claw claw;
	private final GameObject object;
	private final RuneLiteObject testObject;

	/** Test claws only: the animation playing, client ticks left on it, and which attack is next. */
	private int testAnimation = -1;
	private int testTicksLeft;
	private int attackIndex = -1;

	private GlovedClaw(Claw claw, GameObject object, RuneLiteObject testObject)
	{
		this.claw = claw;
		this.object = object;
		this.testObject = testObject;
	}

	static GlovedClaw real(Claw claw, GameObject object)
	{
		return new GlovedClaw(claw, object, null);
	}

	static GlovedClaw test(Claw claw, RuneLiteObject testObject)
	{
		return new GlovedClaw(claw, null, testObject);
	}

	Claw getClaw()
	{
		return claw;
	}

	RuneLiteObject getTestObject()
	{
		return testObject;
	}

	void startTestAnimation(int animationId, int ticks)
	{
		testAnimation = animationId;
		testTicksLeft = ticks;
	}

	/** Counts down one client tick and returns the ticks left on the current animation. */
	int tickTestAnimation()
	{
		return --testTicksLeft;
	}

	/** Moves on to the next attack, wrapping round, and returns its index. */
	int nextAttackIndex(int attackCount)
	{
		attackIndex = (attackIndex + 1) % attackCount;
		return attackIndex;
	}

	/** The model for this frame, already animated. */
	Model model()
	{
		if (object == null)
		{
			return testObject.getModel();
		}

		Renderable renderable = object.getRenderable();
		if (renderable == null)
		{
			return null;
		}
		if (renderable instanceof Model)
		{
			return (Model) renderable;
		}
		return renderable.getModel();
	}

	int x()
	{
		return object != null ? object.getX() : testObject.getLocation().getX();
	}

	int y()
	{
		return object != null ? object.getY() : testObject.getLocation().getY();
	}

	int z()
	{
		return object != null ? object.getZ() : testObject.getZ();
	}

	int orientation()
	{
		return object != null ? object.getModelOrientation() : testObject.getOrientation();
	}

	WorldView worldView(Client client)
	{
		return object != null ? object.getWorldView() : client.getTopLevelWorldView();
	}

	LocalPoint location()
	{
		return object != null ? object.getLocalLocation() : testObject.getLocation();
	}

	String label()
	{
		return claw + (object != null ? " obj " + object.getId() : " (test, anim " + testAnimation + ")");
	}
}
