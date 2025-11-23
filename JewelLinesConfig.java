package net.runelite.client.plugins.jewellines;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup("jewellines")
public interface JewelLinesConfig extends Config
{
    @ConfigItem(
		keyName = "clipDistance",
		name = "Clip Distance",
		description = "Distance to clip the line (0 for don't clip).",
		position = 0
	)
	default double clipDistance()
	{
		return 20000.0;
	}

    @ConfigItem(
            keyName = "testFigureSize",
            name = "Test Figure Size",
            description = "Size in tiles to draw the test figure with",
            position = 1
    )
    default int testFigureSize()
    {
        return 100;
    }
}
