package com.pvmbingo;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Getter;

@Getter
public class BingoTile
{
	public enum Type
	{
		ITEM, KILL_COUNT, PET
	}

	private final int id;
	private final String name;
	private final String goal;
	private final Type type;
	/** Lower-case item names that complete the tile. */
	private final Set<String> items;
	/** Lower-case loot sources the item has to come from. Empty: any source. */
	private Set<String> sources = Collections.emptySet();
	private boolean chest;

	private BingoTile(int id, String name, String goal, Type type, String... items)
	{
		this.id = id;
		this.name = name;
		this.goal = goal;
		this.type = type;
		this.items = lower(items);
	}

	public static BingoTile item(int id, String name, String goal, String... items)
	{
		return new BingoTile(id, name, goal, Type.ITEM, items);
	}

	public static BingoTile killCount(int id, String name, String goal)
	{
		return new BingoTile(id, name, goal, Type.KILL_COUNT);
	}

	public static BingoTile pet(int id, String name, String goal, String... pets)
	{
		return new BingoTile(id, name, goal, Type.PET, pets);
	}

	public BingoTile from(String... sources)
	{
		this.sources = lower(sources);
		return this;
	}

	/** The item comes from a chest the loot tracker does not see: it is detected in the inventory. */
	public BingoTile fromChest()
	{
		this.chest = true;
		return this;
	}

	public boolean matches(String itemName, String source)
	{
		if (itemName == null || !items.contains(itemName.toLowerCase(Locale.ROOT)))
		{
			return false;
		}
		// A collection log message has no source: accept it.
		return sources.isEmpty() || source == null || sources.contains(source.toLowerCase(Locale.ROOT));
	}

	private static Set<String> lower(String... values)
	{
		return Arrays.stream(values).map(v -> v.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
	}
}
