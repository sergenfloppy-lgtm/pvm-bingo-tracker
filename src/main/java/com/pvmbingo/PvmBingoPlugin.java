package com.pvmbingo;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.concurrent.ScheduledExecutorService;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NpcLootReceived;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.DrawManager;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;
import net.runelite.http.api.loottracker.LootRecordType;

@Slf4j
@PluginDescriptor(
	name = "PvM Bingo Tracker",
	description = "Tracks drops for a 25-tile PvM bingo card and posts completed tiles to Discord",
	tags = {"bingo", "loot", "pvm", "boss", "discord", "webhook", "clan"}
)
public class PvmBingoPlugin extends Plugin
{
	private static final String KEY_PROGRESS = "progress";
	private static final String KEY_MOLE_START = "moleStartKc";
	private static final String KEY_MOLE_KC = "moleKc";
	static final int MOLE_GOAL = 100;

	private static final Pattern MOLE_KC = Pattern.compile("Your Giant Mole kill count is: ([\\d,]+)");
	private static final Pattern COLLECTION_LOG = Pattern.compile("New item added to your collection log: (.+)");
	/** The pet message can arrive a few ticks before or after the loot of the kill it belongs to. */
	private static final int PET_WINDOW_TICKS = 4;
	private static final int CHEST_WINDOW_TICKS = 10;
	private static final int SYNC_SECONDS = 60;
	private static final Type PROGRESS_TYPE = new TypeToken<Map<Integer, TileProgress>>()
	{
	}.getType();

	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private PvmBingoConfig config;
	@Inject
	private ConfigManager configManager;
	@Inject
	private ItemManager itemManager;
	@Inject
	private ClientToolbar clientToolbar;
	@Inject
	private DrawManager drawManager;
	@Inject
	private ChatMessageManager chatMessageManager;
	@Inject
	private Notifier notifier;
	@Inject
	private ScheduledExecutorService executor;
	@Inject
	private Gson gson;
	@Inject
	private DiscordWebhook webhook;

	private final Map<Integer, TileProgress> progress = new HashMap<>();
	private PvmBingoPanel panel;
	private NavigationButton navButton;

	/** Giant Mole kill count just before the first kill that was seen, -1 when no kill was seen yet. */
	private int moleStartKc = -1;
	private int moleKc = -1;

	/** Set on the client thread, read by the standings sync on the executor. */
	private volatile String playerName;
	private volatile Set<Integer> myTiles = Collections.emptySet();
	private volatile List<Map.Entry<String, Set<Integer>>> standings = Collections.emptyList();
	private ScheduledFuture<?> syncTask;

	private int petMessageTick = -1;
	private String petMessage;
	private int lastLootTick = -1;
	private int chestClickTick = -1;
	/** Item id to quantity of the inventory as it was last seen, null before the first look. */
	private Map<Integer, Integer> inventory;
	private String lastLootSource;

	@Provides
	PvmBingoConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(PvmBingoConfig.class);
	}

	@Override
	protected void startUp()
	{
		panel = new PvmBingoPanel(this);
		navButton = NavigationButton.builder()
			.tooltip("PvM Bingo")
			.icon(icon())
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		load();
		syncTask = executor.scheduleWithFixedDelay(this::syncScoreboard, 10, SYNC_SECONDS, TimeUnit.SECONDS);
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		syncTask.cancel(false);
		playerName = null;
		progress.clear();
		panel = null;
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		load();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			load();
		}
		else if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			// Until the next account is known nothing is written to the standings.
			playerName = null;
		}
	}

	@Subscribe
	public void onLootReceived(LootReceived event)
	{
		if (event.getType() == LootRecordType.PLAYER || event.getType() == LootRecordType.PICKPOCKET)
		{
			return;
		}

		handleLoot(event.getName(), event.getItems());
	}

	/** Also fires when the Loot Tracker plugin is switched off. A drop seen twice completes its tile once. */
	@Subscribe
	public void onNpcLootReceived(NpcLootReceived event)
	{
		handleLoot(event.getNpc().getName(), event.getItems());
	}

	private void handleLoot(String source, Collection<ItemStack> items)
	{
		lastLootTick = client.getTickCount();
		lastLootSource = source;

		if (items != null)
		{
			for (ItemStack stack : items)
			{
				String name = itemManager.getItemComposition(stack.getId()).getMembersName();
				handleItem(name, source);
			}
		}
		resolvePet();
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
		{
			return;
		}

		String message = Text.removeTags(event.getMessage());

		Matcher mole = MOLE_KC.matcher(message);
		if (mole.find())
		{
			moleKill(Integer.parseInt(mole.group(1).replace(",", "")));
			return;
		}

		Matcher log = COLLECTION_LOG.matcher(message);
		if (log.find())
		{
			String item = log.group(1).trim();
			BingoTile petTile = BingoTiles.petTile();
			if (petTile != null && petTile.matches(item, null))
			{
				completeTile(petTile, item, lastLootSource != null && recentLoot() ? lastLootSource : null);
			}
			handleItem(item, null);
			return;
		}

		if (BingoTiles.isPetMessage(message))
		{
			petMessageTick = client.getTickCount();
			petMessage = message;
			resolvePet();
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		String option = event.getMenuOption();
		String target = event.getMenuTarget() == null ? "" : Text.removeTags(event.getMenuTarget());
		if (option != null && (option.equals("Open") || option.equals("Unlock")) && target.toLowerCase().contains("chest"))
		{
			chestClickTick = client.getTickCount();
			// What the inventory holds before the chest gives its loot.
			ItemContainer container = client.getItemContainer(InventoryID.INV);
			inventory = container == null ? new HashMap<>() : count(container.getItems());
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() != InventoryID.INV)
		{
			return;
		}

		Map<Integer, Integer> now = count(event.getItemContainer().getItems());
		Map<Integer, Integer> before = inventory;
		inventory = now;

		// Only right after opening a chest, so taking the item out of the bank does not count.
		if (before == null || chestClickTick < 0 || client.getTickCount() - chestClickTick > CHEST_WINDOW_TICKS)
		{
			return;
		}
		for (Map.Entry<Integer, Integer> entry : now.entrySet())
		{
			if (entry.getValue() > before.getOrDefault(entry.getKey(), 0))
			{
				String name = itemManager.getItemComposition(entry.getKey()).getMembersName();
				for (BingoTile tile : BingoTiles.ALL)
				{
					if (tile.isChest() && tile.matches(name, null))
					{
						completeTile(tile, name, "Lair chest");
					}
				}
			}
		}
	}

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		if (playerName == null && client.getLocalPlayer() != null && client.getLocalPlayer().getName() != null)
		{
			playerName = client.getLocalPlayer().getName();
			requestSync();
		}

		if (petMessageTick >= 0 && client.getTickCount() - petMessageTick > PET_WINDOW_TICKS)
		{
			// No boss loot around the pet message: it can be a skilling pet, so the tile is not completed by itself.
			petMessageTick = -1;
			BingoTile petTile = BingoTiles.petTile();
			if (petTile != null && !isCompleted(petTile))
			{
				chat("Pet message seen, but no boss loot with it. If it was a boss pet, right-click tile "
					+ petTile.getId() + " in the bingo panel to mark it.");
			}
		}
	}

	private static Map<Integer, Integer> count(Item[] items)
	{
		Map<Integer, Integer> counts = new HashMap<>();
		for (Item item : items)
		{
			if (item.getId() > 0)
			{
				counts.merge(item.getId(), item.getQuantity(), Integer::sum);
			}
		}
		return counts;
	}

	private boolean recentLoot()
	{
		return lastLootTick >= 0 && Math.abs(client.getTickCount() - lastLootTick) <= PET_WINDOW_TICKS;
	}

	private void resolvePet()
	{
		if (petMessageTick < 0 || lastLootTick < 0 || Math.abs(petMessageTick - lastLootTick) > PET_WINDOW_TICKS)
		{
			return;
		}
		petMessageTick = -1;
		BingoTile petTile = BingoTiles.petTile();
		if (petTile != null)
		{
			completeTile(petTile, "Pet", lastLootSource);
		}
	}

	private void handleItem(String itemName, String source)
	{
		for (BingoTile tile : BingoTiles.ALL)
		{
			if (tile.getType() == BingoTile.Type.ITEM && tile.matches(itemName, source))
			{
				completeTile(tile, itemName, source);
			}
		}
	}

	private void moleKill(int killCount)
	{
		if (moleStartKc < 0 || killCount <= moleStartKc)
		{
			moleStartKc = killCount - 1;
		}
		moleKc = killCount;
		setProfile(KEY_MOLE_START, moleStartKc);
		setProfile(KEY_MOLE_KC, moleKc);

		BingoTile tile = BingoTiles.killCountTile();
		if (tile != null && moleProgress() >= MOLE_GOAL)
		{
			completeTile(tile, MOLE_GOAL + " kills", "Giant Mole");
		}
		refreshPanel();
	}

	int moleProgress()
	{
		return moleStartKc < 0 ? 0 : Math.max(0, moleKc - moleStartKc);
	}

	boolean isCompleted(BingoTile tile)
	{
		return progress.containsKey(tile.getId());
	}

	TileProgress getProgress(BingoTile tile)
	{
		return progress.get(tile.getId());
	}

	int completedCount()
	{
		return progress.size();
	}

	private void completeTile(BingoTile tile, String item, String source)
	{
		if (isCompleted(tile))
		{
			return;
		}

		progress.put(tile.getId(), new TileProgress(item, source, System.currentTimeMillis()));
		save();
		refreshPanel();
		requestSync();

		String text = "Bingo tile " + tile.getId() + " (" + tile.getName() + ") completed: " + item
			+ (source != null ? " from " + source : "") + ". " + completedCount() + "/" + BingoTiles.ALL.size() + " tiles.";
		if (config.chatMessage())
		{
			chat(text);
		}
		if (config.notifyOnTile())
		{
			notifier.notify(text);
		}
		sendWebhook(tile, item, source);
	}

	private void sendWebhook(BingoTile tile, String item, String source)
	{
		String url = config.webhookUrl();
		if (url == null || url.trim().isEmpty())
		{
			return;
		}

		String player = client.getLocalPlayer() != null && client.getLocalPlayer().getName() != null
			? client.getLocalPlayer().getName() : "Unknown player";
		String content = "**" + player + "** completed bingo tile **" + tile.getId() + " - " + tile.getName() + "**: "
			+ item + (source != null ? " (" + source + ")" : "") + "  [" + completedCount() + "/" + BingoTiles.ALL.size() + "]";

		if (config.sendScreenshot())
		{
			drawManager.requestNextFrameListener(image ->
				executor.submit(() -> webhook.send(url, content, ImageUtil.bufferedImageFromImage(image))));
		}
		else
		{
			webhook.send(url, content, null);
		}
	}

	/** Called from the panel. */
	void markManually(BingoTile tile)
	{
		clientThread.invokeLater(() -> completeTile(tile, "Marked by hand", null));
	}

	/** Called from the panel. */
	void resetTile(BingoTile tile)
	{
		clientThread.invokeLater(() ->
		{
			progress.remove(tile.getId());
			if (tile.getType() == BingoTile.Type.KILL_COUNT)
			{
				moleStartKc = -1;
				moleKc = -1;
				configManager.unsetRSProfileConfiguration(PvmBingoConfig.GROUP, KEY_MOLE_START);
				configManager.unsetRSProfileConfiguration(PvmBingoConfig.GROUP, KEY_MOLE_KC);
			}
			save();
			refreshPanel();
			requestSync();
		});
	}

	/** Called from the panel. */
	void resetAll()
	{
		clientThread.invokeLater(() ->
		{
			progress.clear();
			moleStartKc = -1;
			moleKc = -1;
			configManager.unsetRSProfileConfiguration(PvmBingoConfig.GROUP, KEY_MOLE_START);
			configManager.unsetRSProfileConfiguration(PvmBingoConfig.GROUP, KEY_MOLE_KC);
			save();
			refreshPanel();
			requestSync();
		});
	}

	private void load()
	{
		progress.clear();
		moleStartKc = -1;
		moleKc = -1;

		String json = configManager.getRSProfileConfiguration(PvmBingoConfig.GROUP, KEY_PROGRESS);
		if (json != null && !json.isEmpty())
		{
			try
			{
				Map<Integer, TileProgress> stored = gson.fromJson(json, PROGRESS_TYPE);
				if (stored != null)
				{
					progress.putAll(stored);
				}
			}
			catch (RuntimeException e)
			{
				log.warn("Could not read stored bingo progress", e);
			}
		}

		Integer start = configManager.getRSProfileConfiguration(PvmBingoConfig.GROUP, KEY_MOLE_START, Integer.class);
		Integer kc = configManager.getRSProfileConfiguration(PvmBingoConfig.GROUP, KEY_MOLE_KC, Integer.class);
		if (start != null && kc != null)
		{
			moleStartKc = start;
			moleKc = kc;
		}
		myTiles = Scoreboard.copy(progress.keySet());
		refreshPanel();
	}

	private void save()
	{
		myTiles = Scoreboard.copy(progress.keySet());
		setProfile(KEY_PROGRESS, gson.toJson(progress, PROGRESS_TYPE));
	}

	private void setProfile(String key, Object value)
	{
		// Without a RuneScape profile (not logged in yet) there is nowhere to store it.
		if (configManager.getRSProfileKey() != null)
		{
			configManager.setRSProfileConfiguration(PvmBingoConfig.GROUP, key, value);
		}
	}

	List<Map.Entry<String, Set<Integer>>> getStandings()
	{
		return standings;
	}

	String getPlayerName()
	{
		return playerName;
	}

	boolean hasScoreboard()
	{
		return !config.webhookUrl().trim().isEmpty() && !config.scoreboardMessageId().trim().isEmpty();
	}

	/** Syncs now, and once more a little later: two players writing at the same moment can overwrite each other. */
	void requestSync()
	{
		syncScoreboard();
		executor.schedule(this::syncScoreboard, 12, TimeUnit.SECONDS);
	}

	/** Reads the shared standings message and puts this player's own tiles in it when they differ. */
	private void syncScoreboard()
	{
		try
		{
			if (!hasScoreboard())
			{
				standings = Collections.emptyList();
				refreshPanel();
				return;
			}
			String url = config.webhookUrl();
			String id = config.scoreboardMessageId();
			webhook.readScoreboard(url, id, description ->
			{
				Map<String, Set<Integer>> board = Scoreboard.parse(description);
				String player = playerName;
				Set<Integer> mine = myTiles;
				if (player != null && !mine.equals(board.get(player)))
				{
					board.put(player, mine);
					webhook.writeScoreboard(url, id, Scoreboard.render(board));
				}
				standings = Scoreboard.ranking(board);
				refreshPanel();
			});
		}
		catch (RuntimeException e)
		{
			// A scheduled task that throws is never run again.
			log.warn("Bingo standings sync failed", e);
		}
	}

	/** Called from the panel by the organiser: posts the standings message and stores its id in the settings. */
	void createScoreboard(Consumer<String> done)
	{
		webhook.createScoreboard(config.webhookUrl(), Scoreboard.render(Collections.emptyMap()), id ->
		{
			if (id != null)
			{
				configManager.setConfiguration(PvmBingoConfig.GROUP, "scoreboardMessageId", id);
				requestSync();
			}
			SwingUtilities.invokeLater(() -> done.accept(id));
		});
	}

	boolean hasWebhook()
	{
		return !config.webhookUrl().trim().isEmpty();
	}

	private void refreshPanel()
	{
		PvmBingoPanel p = panel;
		if (p != null)
		{
			SwingUtilities.invokeLater(p::refresh);
		}
	}

	private void chat(String text)
	{
		chatMessageManager.queue(QueuedMessage.builder()
			.type(ChatMessageType.CONSOLE)
			.runeLiteFormattedMessage("<col=1f8b24>[Bingo]</col> " + text)
			.build());
	}

	private static BufferedImage icon()
	{
		BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		for (int row = 0; row < 3; row++)
		{
			for (int col = 0; col < 3; col++)
			{
				g.setColor((row + col) % 2 == 0 ? new Color(0xE6B800) : new Color(0x3FA34D));
				g.fillRect(1 + col * 5, 1 + row * 5, 4, 4);
			}
		}
		g.dispose();
		return image;
	}
}
