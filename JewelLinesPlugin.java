package net.runelite.client.plugins.jewellines;

import com.google.inject.Provides;
import javax.inject.Inject;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
	name = "Jewel Lines",
	description = "Draw lines with a test figure",
	tags = {"overlay"},
	enabledByDefault = true
)
public class JewelLinesPlugin extends Plugin
{
	@Inject
	private OverlayManager overlayManager;

	@Inject
	private JewelLinesOverlay overlay;

	@Provides
	JewelLinesConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(JewelLinesConfig.class);
	}

	@Override
	protected void startUp() throws Exception
	{
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown() throws Exception
	{
		overlayManager.remove(overlay);
	}
}
