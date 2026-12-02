package com.gridsandcircles.notification.discord;

public record DiscordMessage(
	String title,
	String description,
	int color
) {
}
