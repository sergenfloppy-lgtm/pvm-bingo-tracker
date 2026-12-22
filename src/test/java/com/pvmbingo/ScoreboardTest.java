package com.pvmbingo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.Test;

public class ScoreboardTest
{
	private static Set<Integer> tiles(Integer... ids)
	{
		return new TreeSet<>(Arrays.asList(ids));
	}

	@Test
	public void renderAndParseRoundTrip()
	{
		Map<String, Set<Integer>> board = new TreeMap<>();
		board.put("Zezima", tiles(1, 2, 3, 4, 5, 9));
		board.put("Iron_Man-2 x", tiles(7));
		board.put("Nobody", tiles());

		String text = Scoreboard.render(board);
		assertTrue(text, text.startsWith("1. **Zezima** - 6/25, 1 line [1,2,3,4,5,9]"));
		assertEquals(board, new TreeMap<>(Scoreboard.parse(text)));
	}

	@Test
	public void namesAreCaseInsensitive()
	{
		Map<String, Set<Integer>> board = Scoreboard.parse("1. **Zezima** - 1/25, 0 lines [3]");
		assertEquals(tiles(3), board.get("zezima"));
	}

	@Test
	public void lines()
	{
		assertEquals(0, Scoreboard.lines(tiles(1, 2, 3, 4)));
		assertEquals(1, Scoreboard.lines(tiles(6, 7, 8, 9, 10)));
		assertEquals(1, Scoreboard.lines(tiles(3, 8, 13, 18, 23)));
		assertEquals(2, Scoreboard.lines(tiles(1, 7, 13, 19, 25, 5, 9, 17, 21)));
		Set<Integer> all = new TreeSet<>();
		for (int i = 1; i <= 25; i++)
		{
			all.add(i);
		}
		assertEquals(12, Scoreboard.lines(all));
	}

	@Test
	public void junkIsIgnored()
	{
		assertTrue(Scoreboard.parse("No players yet.").isEmpty());
		assertTrue(Scoreboard.parse(null).isEmpty());
		assertEquals(tiles(25), Scoreboard.parse("9. **A** - 3/25, 0 lines [0,25,99]").get("A"));
	}
}
