package com.pvmbingo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** What completed a tile. Stored per RuneScape profile. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TileProgress
{
	private String item;
	private String source;
	private long time;
}
