package com.pvmbingo;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

@Slf4j
public class DiscordWebhook
{
	private final OkHttpClient httpClient;
	private final Gson gson;

	@Inject
	private DiscordWebhook(OkHttpClient httpClient, Gson gson)
	{
		this.httpClient = httpClient;
		this.gson = gson;
	}

	private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

	private String scoreboardBody(String description)
	{
		JsonObject embed = new JsonObject();
		embed.addProperty("title", Scoreboard.TITLE);
		embed.addProperty("description", description);
		embed.addProperty("color", 0xE6B800);
		JsonArray embeds = new JsonArray();
		embeds.add(embed);
		JsonObject payload = new JsonObject();
		payload.add("embeds", embeds);
		return gson.toJson(payload);
	}

	private static HttpUrl messageUrl(String webhookUrl, String messageId)
	{
		HttpUrl url = webhookUrl == null ? null : HttpUrl.parse(webhookUrl.trim());
		if (url == null || messageId == null || !messageId.trim().matches("\\d+"))
		{
			return null;
		}
		return url.newBuilder().addPathSegment("messages").addPathSegment(messageId.trim()).build();
	}

	/** Posts a new standings message. The callback gets its id, or null when that failed, on an OkHttp thread. */
	public void createScoreboard(String webhookUrl, String description, Consumer<String> callback)
	{
		HttpUrl url = webhookUrl == null ? null : HttpUrl.parse(webhookUrl.trim());
		if (url == null)
		{
			callback.accept(null);
			return;
		}
		Request request = new Request.Builder()
			.url(url.newBuilder().addQueryParameter("wait", "true").build())
			.post(RequestBody.create(JSON, scoreboardBody(description)))
			.build();
		httpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.warn("Could not create the bingo standings message", e);
				callback.accept(null);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				String id = null;
				try (Response r = response)
				{
					if (r.isSuccessful() && r.body() != null)
					{
						id = gson.fromJson(r.body().string(), JsonObject.class).get("id").getAsString();
					}
					else
					{
						log.warn("Creating the bingo standings message returned HTTP {}", r.code());
					}
				}
				catch (IOException | RuntimeException e)
				{
					log.warn("Could not read the answer to the bingo standings message", e);
				}
				callback.accept(id);
			}
		});
	}

	/**
	 * Reads the text of the standings message. The callback runs on an OkHttp thread, and only when the
	 * message could be read.
	 */
	public void readScoreboard(String webhookUrl, String messageId, Consumer<String> callback)
	{
		HttpUrl url = messageUrl(webhookUrl, messageId);
		if (url == null)
		{
			return;
		}
		httpClient.newCall(new Request.Builder().url(url).get().build()).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.warn("Could not read the bingo standings", e);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				String description;
				try (Response r = response)
				{
					if (!r.isSuccessful() || r.body() == null)
					{
						log.warn("Reading the bingo standings returned HTTP {}", r.code());
						return;
					}
					JsonObject message = gson.fromJson(r.body().string(), JsonObject.class);
					JsonArray embeds = message.getAsJsonArray("embeds");
					boolean empty = embeds == null || embeds.size() == 0
						|| !embeds.get(0).getAsJsonObject().has("description");
					description = empty ? "" : embeds.get(0).getAsJsonObject().get("description").getAsString();
				}
				catch (IOException | RuntimeException e)
				{
					log.warn("Could not read the bingo standings", e);
					return;
				}
				callback.accept(description);
			}
		});
	}

	/** Replaces the text of the standings message. */
	public void writeScoreboard(String webhookUrl, String messageId, String description)
	{
		HttpUrl url = messageUrl(webhookUrl, messageId);
		if (url == null)
		{
			return;
		}
		Request request = new Request.Builder().url(url)
			.patch(RequestBody.create(JSON, scoreboardBody(description))).build();
		httpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.warn("Could not update the bingo standings", e);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				if (!response.isSuccessful())
				{
					log.warn("Updating the bingo standings returned HTTP {}", response.code());
				}
				response.close();
			}
		});
	}

	/** Posts the message, with the screenshot attached when one is given. */
	public void send(String webhookUrl, String content, BufferedImage screenshot)
	{
		HttpUrl url = webhookUrl == null ? null : HttpUrl.parse(webhookUrl.trim());
		if (url == null)
		{
			return;
		}

		JsonObject payload = new JsonObject();
		payload.addProperty("content", content);
		// Never ping @everyone or roles from a player or item name.
		JsonObject mentions = new JsonObject();
		mentions.add("parse", gson.toJsonTree(new String[0]));
		payload.add("allowed_mentions", mentions);

		MultipartBody.Builder body = new MultipartBody.Builder()
			.setType(MultipartBody.FORM)
			.addFormDataPart("payload_json", gson.toJson(payload));

		if (screenshot != null)
		{
			try
			{
				ByteArrayOutputStream out = new ByteArrayOutputStream();
				ImageIO.write(screenshot, "png", out);
				body.addFormDataPart("file", "bingo.png",
					RequestBody.create(MediaType.parse("image/png"), out.toByteArray()));
			}
			catch (IOException e)
			{
				log.warn("Could not encode the bingo screenshot", e);
			}
		}

		Request request = new Request.Builder().url(url).post(body.build()).build();
		httpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.warn("Bingo webhook failed", e);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				if (!response.isSuccessful())
				{
					log.warn("Bingo webhook returned HTTP {}", response.code());
				}
				response.close();
			}
		});
	}
}
