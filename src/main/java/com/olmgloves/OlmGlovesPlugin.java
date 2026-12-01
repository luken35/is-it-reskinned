package com.olmgloves;

import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.Player;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@PluginDescriptor(
	name = "IS IT RESKINNED",
	description = "Gives the Great Olm's claws a pair of fingerless gloves",
	tags = {"olm", "cox", "chambers", "raids", "cosmetic", "gloves"}
)
public class OlmGlovesPlugin extends Plugin
{
	private static final Logger log = LoggerFactory.getLogger(OlmGlovesPlugin.class);

	/** How far either side of the player the test claws are spawned, in tiles. */
	private static final int TEST_OFFSET_TILES = 5;

	/** Animation lengths in client ticks (20ms), from the cache, plus a pause between them. */
	private static final int RISE_TICKS = 150;
	private static final int ATTACK_TICKS = 60;
	private static final int PAUSE_TICKS = 40;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private OlmGlovesConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private OlmGlovesOverlay overlay;

	@Inject
	private GloveTextOverlay textOverlay;

	/** Claws currently being gloved, keyed by the game object or test object behind them. */
	private final Map<Object, GlovedClaw> claws = Collections.synchronizedMap(new IdentityHashMap<>());

	/** Last face count seen per claw, for the debug overlay. */
	private final Map<GlovedClaw, Integer> faceCounts = Collections.synchronizedMap(new IdentityHashMap<>());

	/**
	 * Decal corner positions in model space for this frame, per claw: x, y, z for the
	 * bottom-left, bottom-right and top-left corners. Copied out straight away because the game
	 * reuses the animated model's vertex arrays for the next thing it animates.
	 */
	private final Map<GlovedClaw, float[]> textCorners = Collections.synchronizedMap(new IdentityHashMap<>());

	/**
	 * The model's original colours, keyed by the colour array itself (animation frames share
	 * these arrays), so we always recolour from the originals and can restore them on shutdown.
	 */
	private final Map<int[], OriginalColours> originals = new IdentityHashMap<>();

	private final List<RuneLiteObject> testObjects = new ArrayList<>();

	private int[] gloveHsl = JagexHsl.fromColor(java.awt.Color.BLACK);
	private boolean warnedMismatch;

	@Provides
	OlmGlovesConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(OlmGlovesConfig.class);
	}

	@Override
	protected void startUp()
	{
		gloveHsl = JagexHsl.fromColor(config.gloveColour());
		overlayManager.add(overlay);
		overlayManager.add(textOverlay);
		clientThread.invoke(() ->
		{
			rescan();
			if (config.testClaws())
			{
				spawnTestClaws();
			}
		});
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		overlayManager.remove(textOverlay);
		clientThread.invoke(() ->
		{
			despawnTestClaws();
			restoreAll();
			claws.clear();
			faceCounts.clear();
			textCorners.clear();
		});
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!OlmGlovesConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}

		gloveHsl = JagexHsl.fromColor(config.gloveColour());
		if ("testClaws".equals(event.getKey()))
		{
			clientThread.invoke(() ->
			{
				despawnTestClaws();
				if (config.testClaws())
				{
					spawnTestClaws();
				}
			});
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN || state == GameState.HOPPING)
		{
			despawnTestClaws();
		}
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		track(event.getGameObject());
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		forget(event.getGameObject());
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		synchronized (claws)
		{
			for (GlovedClaw glovedClaw : claws.values())
			{
				Model model = glovedClaw.model();
				if (model == null)
				{
					textCorners.remove(glovedClaw);
					continue;
				}

				faceCounts.put(glovedClaw, model.getFaceCount());
				applyGloves(model, glovedClaw.getClaw());
				recordTextCorners(glovedClaw, model);
			}
		}
	}

	Map<Object, GlovedClaw> getClaws()
	{
		return claws;
	}

	Integer getFaceCount(GlovedClaw glovedClaw)
	{
		return faceCounts.get(glovedClaw);
	}

	Map<GlovedClaw, float[]> getTextCorners()
	{
		return textCorners;
	}

	private void track(GameObject object)
	{
		Claw claw = Claw.forObject(object.getId());
		if (claw != null)
		{
			log.debug("Gloving Olm claw object {} ({})", object.getId(), claw);
			claws.put(object, GlovedClaw.real(claw, object));
		}
	}

	private void forget(Object key)
	{
		GlovedClaw removed = claws.remove(key);
		if (removed != null)
		{
			faceCounts.remove(removed);
			textCorners.remove(removed);
		}
	}

	private void rescan()
	{
		if (client.getTopLevelWorldView() == null || client.getTopLevelWorldView().getScene() == null)
		{
			// Not logged in yet; GameObjectSpawned will pick the claws up later
			return;
		}

		Scene scene = client.getTopLevelWorldView().getScene();
		if (scene.getTiles() == null)
		{
			return;
		}

		for (Tile[][] plane : scene.getTiles())
		{
			if (plane == null)
			{
				continue;
			}
			for (Tile[] row : plane)
			{
				if (row == null)
				{
					continue;
				}
				for (Tile tile : row)
				{
					if (tile == null || tile.getGameObjects() == null)
					{
						continue;
					}
					for (GameObject object : tile.getGameObjects())
					{
						if (object != null)
						{
							track(object);
						}
					}
				}
			}
		}
	}

	/** Spawns both claws, built from the real cache models and animations, either side of the player. */
	private void spawnTestClaws()
	{
		Player player = client.getLocalPlayer();
		if (client.getGameState() != GameState.LOGGED_IN || player == null)
		{
			return;
		}

		LocalPoint here = player.getLocalLocation();
		int plane = client.getTopLevelWorldView().getPlane();
		int side = -1;
		for (Claw claw : Claw.values())
		{
			int[] modelIds = claw.getTestModels();
			ModelData[] parts = new ModelData[modelIds.length];
			for (int i = 0; i < modelIds.length; i++)
			{
				parts[i] = client.loadModelData(modelIds[i]);
				if (parts[i] == null)
				{
					log.warn("Couldn't load model {} for test {}", modelIds[i], claw);
					return;
				}
			}

			RuneLiteObject object = client.createRuneLiteObject();
			object.setModel(client.mergeModels(parts).light());
			object.setRadius(800);
			object.setLocation(here.dx(side * TEST_OFFSET_TILES * 128), plane);
			object.setActive(true);

			GlovedClaw glovedClaw = GlovedClaw.test(claw, object);
			playTestAnimation(glovedClaw, claw.getRiseAnimation(), RISE_TICKS);
			testObjects.add(object);
			claws.put(object, glovedClaw);
			side = -side;
		}
		log.debug("Spawned {} test claws", testObjects.size());
	}

	/**
	 * Steps the test claws through their animations: the rise once, then every attack in turn,
	 * with a short pause between each.
	 */
	@Subscribe
	public void onClientTick(ClientTick event)
	{
		if (testObjects.isEmpty())
		{
			return;
		}

		synchronized (claws)
		{
			for (RuneLiteObject object : testObjects)
			{
				GlovedClaw glovedClaw = claws.get(object);
				if (glovedClaw == null || glovedClaw.tickTestAnimation() > 0)
				{
					continue;
				}

				int[] attacks = glovedClaw.getClaw().getAttackAnimations();
				int next = glovedClaw.nextAttackIndex(attacks.length);
				playTestAnimation(glovedClaw, attacks[next], ATTACK_TICKS);
			}
		}
	}

	private void playTestAnimation(GlovedClaw glovedClaw, int animationId, int ticks)
	{
		Animation animation = client.loadAnimation(animationId);
		if (animation == null)
		{
			log.warn("Couldn't load animation {}", animationId);
			glovedClaw.startTestAnimation(animationId, ticks + PAUSE_TICKS);
			return;
		}
		glovedClaw.getTestObject().setAnimation(animation);
		glovedClaw.startTestAnimation(animationId, ticks + PAUSE_TICKS);
	}

	private void despawnTestClaws()
	{
		for (RuneLiteObject object : testObjects)
		{
			object.setActive(false);
			forget(object);
		}
		testObjects.clear();
	}

	private void applyGloves(Model model, Claw claw)
	{
		if (model.getFaceCount() != claw.getExpectedFaces())
		{
			// The model isn't the one the face list was made for (game update?), so leave it alone
			if (!warnedMismatch)
			{
				warnedMismatch = true;
				log.warn("Olm claw {} has {} faces, expected {}. Gloves skipped.",
					claw, model.getFaceCount(), claw.getExpectedFaces());
			}
			return;
		}

		int[] c1 = model.getFaceColors1();
		int[] c2 = model.getFaceColors2();
		int[] c3 = model.getFaceColors3();
		if (c1 == null || c2 == null || c3 == null)
		{
			return;
		}

		OriginalColours original = originals.computeIfAbsent(c1, k -> new OriginalColours(c1, c2, c3));
		FaceRanges glove = claw.getGloveFaces();
		int faces = Math.min(model.getFaceCount(), c1.length);
		for (int i = 0; i < faces; i++)
		{
			int o3 = original.c3[i];
			if (o3 == -2 || !glove.contains(i))
			{
				// Hidden face, or not part of the glove
				continue;
			}

			c1[i] = JagexHsl.recolour(original.c1[i], gloveHsl);
			if (o3 != -1)
			{
				// Smooth-shaded face: all three vertex colours are used
				c2[i] = JagexHsl.recolour(original.c2[i], gloveHsl);
				c3[i] = JagexHsl.recolour(o3, gloveHsl);
			}
		}
	}

	private void recordTextCorners(GlovedClaw glovedClaw, Model model)
	{
		Claw claw = glovedClaw.getClaw();
		if (model.getFaceCount() != claw.getExpectedFaces() || model.getVerticesCount() != claw.getExpectedVertices())
		{
			textCorners.remove(glovedClaw);
			return;
		}

		float[] xs = model.getVerticesX();
		float[] ys = model.getVerticesY();
		float[] zs = model.getVerticesZ();
		int[][] anchors = claw.getTextAnchors();
		float[] corners = new float[anchors.length * 3];
		for (int a = 0; a < anchors.length; a++)
		{
			float x = 0, y = 0, z = 0;
			for (int v : anchors[a])
			{
				x += xs[v];
				y += ys[v];
				z += zs[v];
			}
			corners[a * 3] = x / anchors[a].length;
			corners[a * 3 + 1] = y / anchors[a].length;
			corners[a * 3 + 2] = z / anchors[a].length;
		}
		textCorners.put(glovedClaw, corners);
	}

	private void restoreAll()
	{
		for (OriginalColours original : originals.values())
		{
			original.restore();
		}
		originals.clear();
	}

	private static final class OriginalColours
	{
		private final int[] live1;
		private final int[] live2;
		private final int[] live3;
		private final int[] c1;
		private final int[] c2;
		private final int[] c3;

		OriginalColours(int[] live1, int[] live2, int[] live3)
		{
			this.live1 = live1;
			this.live2 = live2;
			this.live3 = live3;
			this.c1 = live1.clone();
			this.c2 = live2.clone();
			this.c3 = live3.clone();
		}

		void restore()
		{
			System.arraycopy(c1, 0, live1, 0, Math.min(c1.length, live1.length));
			System.arraycopy(c2, 0, live2, 0, Math.min(c2.length, live2.length));
			System.arraycopy(c3, 0, live3, 0, Math.min(c3.length, live3.length));
		}
	}
}
