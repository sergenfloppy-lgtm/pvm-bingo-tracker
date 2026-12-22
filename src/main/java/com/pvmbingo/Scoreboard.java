package com.pvmbingo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The shared standings. They live in one Discord message that every player's client reads and edits,
 * one line per player: {@code 1. **Name** - 7/25, 1 line [1,3,5,7,9,11,13]}.
 */
final class Scoreboard
{
	static final String TITLE = "PvM Bingo - standings";
	private static final int SIZE = 5;
	private static final Pattern LINE = Pattern.compile("\\*\\*(.+?)\\*\\* - \\d+/\\d+.*\\[([\\d,]*)]");
	/** Discord allows 4096 characters in an embed description. */
	private static final int MAX_LENGTH = 4000;

	private Scoreboard()
	{
	}

	static Map<String, Set<Integer>> parse(String description)
	{
		Map<String, Set<Integer>> board = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		if (description == null)
		{
			return board;
		}
		for (String line : description.split("\n"))
		{
			Matcher m = LINE.matcher(line);
			if (!m.find())
			{
				continue;
			}
			Set<Integer> tiles = new TreeSet<>();
			for (String part : m.group(2).split(","))
			{
				if (!part.isEmpty())
				{
					int id = Integer.parseInt(part);
					if (id >= 1 && id <= SIZE * SIZE)
					{
						tiles.add(id);
					}
				}
			}
			board.put(m.group(1), tiles);
		}
		return board;
	}

	/** Players from most to fewest tiles; the same number of tiles is ordered by completed lines, then by name. */
	static List<Map.Entry<String, Set<Integer>>> ranking(Map<String, Set<Integer>> board)
	{
		List<Map.Entry<String, Set<Integer>>> entries = new ArrayList<>(board.entrySet());
		entries.sort((a, b) ->
		{
			int byTiles = Integer.compare(b.getValue().size(), a.getValue().size());
			if (byTiles != 0)
			{
				return byTiles;
			}
			int byLines = Integer.compare(lines(b.getValue()), lines(a.getValue()));
			return byLines != 0 ? byLines : a.getKey().compareToIgnoreCase(b.getKey());
		});
		return entries;
	}

	static String render(Map<String, Set<Integer>> board)
	{
		if (board.isEmpty())
		{
			return "No players yet.";
		}
		StringBuilder out = new StringBuilder();
		int place = 1;
		for (Map.Entry<String, Set<Integer>> entry : ranking(board))
		{
			Set<Integer> tiles = entry.getValue();
			int lines = lines(tiles);
			String line = place++ + ". **" + entry.getKey() + "** - " + tiles.size() + "/" + (SIZE * SIZE)
				+ ", " + lines + (lines == 1 ? " line" : " lines") + " ["
				+ tiles.stream().sorted().map(String::valueOf).collect(Collectors.joining(",")) + "]\n";
			if (out.length() + line.length() > MAX_LENGTH)
			{
				break;
			}
			out.append(line);
		}
		return out.toString().trim();
	}

	/** Completed rows, columns and diagonals on the 5 x 5 card (tile 1 top left, tile 25 bottom right). */
	static int lines(Set<Integer> tiles)
	{
		int lines = 0;
		boolean diagonal = true;
		boolean antiDiagonal = true;
		for (int i = 0; i < SIZE; i++)
		{
			boolean row = true;
			boolean column = true;
			for (int j = 0; j < SIZE; j++)
			{
				row &= tiles.contains(i * SIZE + j + 1);
				column &= tiles.contains(j * SIZE + i + 1);
			}
			lines += (row ? 1 : 0) + (column ? 1 : 0);
			diagonal &= tiles.contains(i * SIZE + i + 1);
			antiDiagonal &= tiles.contains(i * SIZE + (SIZE - 1 - i) + 1);
		}
		return lines + (diagonal ? 1 : 0) + (antiDiagonal ? 1 : 0);
	}

	static Set<Integer> copy(Set<Integer> tiles)
	{
		return Collections.unmodifiableSet(new TreeSet<>(tiles));
	}
}
