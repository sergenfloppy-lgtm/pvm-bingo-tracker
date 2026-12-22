package com.pvmbingo;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The 25 tiles of the bingo card. Item names are the in-game names; matching ignores case. */
final class BingoTiles
{
	static final List<BingoTile> ALL = Collections.unmodifiableList(Arrays.asList(
		// The lair chests are not seen by the loot tracker: these two are picked up from the inventory.
		BingoTile.item(1, "Obor / Bryophyta", "Any unique",
			"Hill giant club", "Bryophyta's essence").fromChest(),
		BingoTile.killCount(2, "Giant Mole", "100 KC"),
		BingoTile.item(3, "Barrows", "Any unique",
			"Ahrim's hood", "Ahrim's robetop", "Ahrim's robeskirt", "Ahrim's staff",
			"Dharok's helm", "Dharok's platebody", "Dharok's platelegs", "Dharok's greataxe",
			"Guthan's helm", "Guthan's platebody", "Guthan's chainskirt", "Guthan's warspear",
			"Karil's coif", "Karil's leathertop", "Karil's leatherskirt", "Karil's crossbow",
			"Torag's helm", "Torag's platebody", "Torag's platelegs", "Torag's hammers",
			"Verac's helm", "Verac's brassard", "Verac's plateskirt", "Verac's flail"),
		BingoTile.item(4, "Scurrius", "Scurrius' spine", "Scurrius' spine"),
		BingoTile.item(5, "Sarachnis", "Sarachnis cudgel", "Sarachnis cudgel"),
		BingoTile.item(6, "Amoxliatl", "Glacial temotli", "Glacial temotli").from("Amoxliatl"),
		BingoTile.item(7, "Archaeologists / Chaos Fanatic", "Any ward shard",
			"Odium shard 1", "Odium shard 2", "Malediction shard 1", "Malediction shard 2")
			.from("Chaos Fanatic", "Crazy archaeologist", "Deranged archaeologist"),
		BingoTile.item(8, "Royal Titans", "Any unique",
			"Fire element staff crown", "Ice element staff crown",
			"Mystic vigour prayer scroll", "Deadeye prayer scroll"),
		BingoTile.item(9, "Hueycoatl", "Any unique",
			"Dragon hunter wand", "Tome of Earth (empty)", "Hueycoatl hide"),
		BingoTile.item(10, "Dagannoth Kings", "Any ring",
			"Berserker ring", "Warrior ring", "Seers ring", "Archers ring"),
		BingoTile.item(11, "Zulrah", "Any unique",
			"Tanzanite fang", "Magic fang", "Serpentine visage", "Uncut onyx",
			"Tanzanite mutagen", "Magma mutagen", "Jar of swamp").from("Zulrah"),
		BingoTile.item(12, "Phantom Muspah", "Venator shard", "Venator shard"),
		BingoTile.item(13, "Moons of Peril", "Any equipment unique",
			"Blood Moon helm", "Blood Moon chestplate", "Blood Moon tassets", "Dual macuahuitl",
			"Blue Moon helm", "Blue Moon chestplate", "Blue Moon tassets", "Blue Moon spear",
			"Eclipse Moon helm", "Eclipse Moon chestplate", "Eclipse Moon tassets", "Eclipse atlatl"),
		BingoTile.item(14, "Nex", "Any unique",
			"Ancient hilt", "Nihil horn", "Zaryte vambraces",
			"Torva full helm (damaged)", "Torva platebody (damaged)", "Torva platelegs (damaged)"),
		BingoTile.item(15, "Mad Angel", "Any unique", "Hallowfell", "Jar of Light"),
		BingoTile.item(16, "Wilderness Bosses (Voidwaker)", "Any Voidwaker piece (hilt, gem or blade)",
			"Voidwaker hilt", "Voidwaker gem", "Voidwaker blade"),
		BingoTile.item(17, "Revenants", "Any ancient weapon",
			"Craw's bow (u)", "Thammaron's sceptre (u)", "Viggora's chainmace (u)"),
		BingoTile.item(18, "KBD / Wilderness", "Dragon pickaxe", "Dragon pickaxe")
			.from("King Black Dragon", "Chaos Elemental", "Callisto", "Artio",
				"Venenatis", "Spindel", "Vet'ion", "Calvar'ion"),
		BingoTile.item(19, "God Wars Dungeon", "Any unique (Bandos, Zamorak, Saradomin, Armadyl)",
			"Bandos chestplate", "Bandos tassets", "Bandos boots", "Bandos hilt",
			"Staff of the dead", "Zamorakian spear", "Steam battlestaff", "Zamorak hilt",
			"Saradomin sword", "Saradomin's light", "Armadyl crossbow", "Saradomin hilt",
			"Armadyl helmet", "Armadyl chestplate", "Armadyl chainskirt", "Armadyl hilt",
			"Godsword shard 1", "Godsword shard 2", "Godsword shard 3")
			.from("General Graardor", "K'ril Tsutsaroth", "Commander Zilyana", "Kree'arra"),
		BingoTile.item(20, "Raids", "1 purple (CoX, ToB or ToA)",
			"Dexterous prayer scroll", "Arcane prayer scroll", "Twisted buckler", "Dragon hunter crossbow",
			"Dinh's bulwark", "Ancestral hat", "Ancestral robe top", "Ancestral robe bottom",
			"Dragon claws", "Elder maul", "Kodai insignia", "Twisted bow",
			"Avernic defender hilt", "Ghrazi rapier", "Sanguinesti staff (uncharged)",
			"Justiciar faceguard", "Justiciar chestguard", "Justiciar legguards", "Scythe of vitur (uncharged)",
			"Osmumten's fang", "Lightbearer", "Elidinis' ward", "Masori mask", "Masori body", "Masori chaps",
			"Tumeken's shadow (uncharged)")
			.from("Chambers of Xeric", "Theatre of Blood", "Tombs of Amascut"),
		BingoTile.pet(21, "Any Boss Pet", "Any PvM boss pet",
			"Abyssal orphan", "Aggy", "Baby mole", "Baron", "Beef", "Bran", "Butch", "Callisto cub", "Dom", "Gull",
			"Hellpuppy", "Huberte", "Ikkle hydra", "Jal-nib-rek", "Kalphite princess", "Lil' zik", "Lil'viathan",
			"Little nightmare", "Maggot marquess", "Moxi", "Muphin", "Nexling", "Nid", "Noon", "Olmlet", "Orion",
			"Pet chaos elemental", "Pet dagannoth prime", "Pet dagannoth rex", "Pet dagannoth supreme",
			"Pet dark core", "Pet general graardor", "Pet k'ril tsutsaroth", "Pet kraken", "Pet kree'arra",
			"Pet smoke devil", "Pet snakeling", "Pet zilyana", "Prince black dragon", "Scorpia's offspring",
			"Scurry", "Skotos", "Smol heredit", "Smolcano", "Sraracha", "Tumeken's guardian", "Tzrek-jad",
			"Venenatis spiderling", "Vet'ion jr.", "Vorki", "Wisp", "Yami", "Youngllef"),
		BingoTile.item(22, "Tormented Demons", "Burning claw or Tormented synapse",
			"Burning claw", "Tormented synapse"),
		BingoTile.item(23, "Demonic Gorillas", "Zenyte shard", "Zenyte shard"),
		BingoTile.item(24, "Yama", "Any unique",
			"Soulflame horn", "Oathplate helm", "Oathplate chest", "Oathplate legs"),
		BingoTile.item(25, "Brutus", "Any unique",
			"Mooleta", "Bottomless milk bucket (empty)", "Cow slippers")
	));

	private BingoTiles()
	{
	}

	static BingoTile petTile()
	{
		return ALL.stream().filter(t -> t.getType() == BingoTile.Type.PET).findFirst().orElse(null);
	}

	static BingoTile killCountTile()
	{
		return ALL.stream().filter(t -> t.getType() == BingoTile.Type.KILL_COUNT).findFirst().orElse(null);
	}

	static boolean isPetMessage(String message)
	{
		return message.startsWith("You have a funny feeling like you")
			|| message.startsWith("You feel something weird sneaking into your backpack");
	}
}
