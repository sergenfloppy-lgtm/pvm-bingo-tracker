package com.pvmbingo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BingoTilesTest
{
	private static BingoTile tile(int id)
	{
		return BingoTiles.ALL.stream().filter(t -> t.getId() == id).findFirst().orElseThrow(AssertionError::new);
	}

	@Test
	public void cardHas25Tiles()
	{
		assertEquals(25, BingoTiles.ALL.size());
		assertEquals(25, BingoTiles.ALL.stream().map(BingoTile::getId).distinct().count());
		for (int i = 0; i < 25; i++)
		{
			assertEquals(i + 1, BingoTiles.ALL.get(i).getId());
		}
	}

	@Test
	public void matchingIgnoresCase()
	{
		assertTrue(tile(19).matches("Staff of the Dead", "K'ril Tsutsaroth"));
		assertTrue(tile(3).matches("Dharok's greataxe", "Barrows"));
	}

	@Test
	public void sourceIsChecked()
	{
		assertTrue(tile(18).matches("Dragon pickaxe", "King Black Dragon"));
		assertFalse(tile(18).matches("Dragon pickaxe", "Kalphite Queen"));
		assertFalse(tile(11).matches("Uncut onyx", "Skotizo"));
		assertFalse(tile(7).matches("Odium shard 3", "Scorpia"));
		// A collection log line has no source.
		assertTrue(tile(18).matches("Dragon pickaxe", null));
	}

	@Test
	public void petsAndMessages()
	{
		assertTrue(BingoTiles.petTile().matches("Vet'ion Jr.", null));
		assertTrue(BingoTiles.isPetMessage("You have a funny feeling like you're being followed."));
		assertTrue(BingoTiles.isPetMessage("You have a funny feeling like you would have been followed..."));
		assertFalse(BingoTiles.isPetMessage("Your Giant Mole kill count is: 5."));
		assertEquals(2, BingoTiles.killCountTile().getId());
	}
}
