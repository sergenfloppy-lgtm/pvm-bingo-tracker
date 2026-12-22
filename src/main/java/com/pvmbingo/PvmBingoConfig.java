package com.pvmbingo;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(PvmBingoConfig.GROUP)
public interface PvmBingoConfig extends Config
{
	String GROUP = "pvmbingo";

	@ConfigItem(
		keyName = "webhookUrl",
		name = "Discord webhook URL",
		description = "Completed tiles are posted to this Discord webhook. Leave empty to disable.",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers",
		position = 1
	)
	default String webhookUrl()
	{
		return "";
	}

	@ConfigItem(
		keyName = "scoreboardMessageId",
		name = "Standings message ID",
		description = "ID of the Discord message with the shared standings. The organiser creates it with the button"
			+ " in the bingo panel and gives this ID to every player. Leave empty to play without shared standings.",
		position = 2
	)
	default String scoreboardMessageId()
	{
		return "";
	}

	@ConfigItem(
		keyName = "sendScreenshot",
		name = "Send screenshot",
		description = "Attach a screenshot of the game to the Discord message",
		position = 3
	)
	default boolean sendScreenshot()
	{
		return true;
	}

	@ConfigItem(
		keyName = "chatMessage",
		name = "Chat message",
		description = "Show a message in the chatbox when a tile is completed",
		position = 4
	)
	default boolean chatMessage()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notify",
		name = "Notification",
		description = "Send a RuneLite notification when a tile is completed",
		position = 5
	)
	default boolean notifyOnTile()
	{
		return true;
	}
}
