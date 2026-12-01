package com.olmgloves;

/**
 * The Great Olm's hands are scenery objects, not NPCs (the claw NPCs are invisible hitboxes).
 * Each object's model is the hand merged with a rock or crystal, hand first, so the hand's face
 * and vertex numbers are the same as in its own cache model.
 *
 * Worked out from the cache models with olm-gloves-tools:
 * - Glove faces (GloveFaces): skin faces more than 120 units from every nail (bare fingertips)
 *   and within 400 units of the centre of the three finger nails (glove stops at the wrist).
 * - Text anchors (TextAnchors): bottom-left, bottom-right and top-left corners of the text on the
 *   back of the hand, each the average of six nearby glove vertices so it moves with the hand.
 */
enum Claw
{
	/** "Crystalline structure" objects 29886/29887: hand model 32516 (618 faces, 315 vertices) + crystal 32517 (595, 461). */
	CRYSTAL_CLAW(1213, 776,
		"0-112,119-169,176-179,243-264,266-268,271-274,290-298,302-315,317,370-383,389-390,394-395,403,512-514,541-542,553",
		new int[][]{
			{2, 14, 23, 46, 47, 48},
			{10, 52, 55, 61, 63, 75},
			{15, 16, 21, 22, 49, 50}},
		new int[]{32516, 32517}, 7350, new int[]{7351, 7352},
		29886, 29887),

	/** "Large rock" objects 29883/29884: hand model 32526 (1816 faces incl. green rings, 1125 vertices) + rock 32525 (727, 591). */
	ROCK_CLAW(2543, 1716,
		"1004-1164,1201-1213,1215-1220,1241-1267,1287-1294,1345-1349,1420-1425,1496-1505,1508-1518,1525-1526",
		new int[][]{
			{671, 680, 707, 708, 709, 818},
			{684, 726, 727, 732, 733, 745},
			{697, 698, 704, 705, 706, 754}},
		new int[]{32526, 32525}, 7354, new int[]{7355, 7356, 7357, 7358, 7359, 7360, 7361, 7362,
			7363, 7364, 7365, 7366, 7367, 7368, 7369, 7370, 7469},
		29883, 29884);

	private final int expectedFaces;
	private final int expectedVertices;
	private final FaceRanges gloveFaces;
	private final int[][] textAnchors;
	private final int[] testModels;
	private final int riseAnimation;
	private final int[] attackAnimations;
	private final int[] objectIds;

	/*
	 * Animations come from the claw skeletons in the cache (olm-gloves-tools/ClawAnimations):
	 * crystal claw 7349 rest pose (hand inside the crystal), 7350 rise (150 client ticks), 7351-7352 attacks;
	 * rock claw 7353 rest pose, 7354 rise (150), 7355-7370 and 7469 attacks (60 each).
	 */
	Claw(int expectedFaces, int expectedVertices, String gloveFaces, int[][] textAnchors,
		int[] testModels, int riseAnimation, int[] attackAnimations, int... objectIds)
	{
		this.expectedFaces = expectedFaces;
		this.expectedVertices = expectedVertices;
		this.gloveFaces = FaceRanges.parse(gloveFaces);
		this.textAnchors = textAnchors;
		this.testModels = testModels;
		this.riseAnimation = riseAnimation;
		this.attackAnimations = attackAnimations;
		this.objectIds = objectIds;
	}

	/** Cache models making up this claw's object (hand first), for spawning a test copy. */
	int[] getTestModels()
	{
		return testModels;
	}

	/** The animation where the hand reaches out of its rock or crystal. */
	int getRiseAnimation()
	{
		return riseAnimation;
	}

	/** The claw's attack animations, played in turn by the test copy after it has risen. */
	int[] getAttackAnimations()
	{
		return attackAnimations;
	}

	int getExpectedFaces()
	{
		return expectedFaces;
	}

	int getExpectedVertices()
	{
		return expectedVertices;
	}

	FaceRanges getGloveFaces()
	{
		return gloveFaces;
	}

	/** Vertex groups for the text's bottom-left, bottom-right and top-left corners. */
	int[][] getTextAnchors()
	{
		return textAnchors;
	}

	static Claw forObject(int objectId)
	{
		for (Claw claw : values())
		{
			for (int id : claw.objectIds)
			{
				if (id == objectId)
				{
					return claw;
				}
			}
		}
		return null;
	}
}
