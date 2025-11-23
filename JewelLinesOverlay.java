package net.runelite.client.plugins.jewellines;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nonnull;
import javax.inject.Inject;

import lombok.extern.slf4j.Slf4j;
import net.runelite.api.*;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

import static net.runelite.api.Constants.TILE_FLAG_BRIDGE;
import static net.runelite.api.Constants.CHUNK_SIZE;

@Slf4j
public class JewelLinesOverlay extends Overlay
{
	private final Client client;
	private final JewelLinesConfig config;

	@Inject
	private JewelLinesOverlay(Client client, JewelLinesConfig config)
	{
		this.client = client;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(PRIORITY_MED);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
        final WorldPoint playerPos = client.getLocalPlayer().getWorldLocation();

        // Convert some reference point to a local point for figuring out line world point offsets
        // (this point should always be a point that you KNOW is currently able to be converted to a local point, like the player/boat pos)
        //
        // You can also remove this code and directly convert one of start/end into a local point and use that instead, but
        // then you cant render lines where both points are out of the local space (maybe one far in front, one far behind)
        LocalPoint refLp = WorldPerspective.worldToLocal(client, playerPos);

        if (refLp == null)
        {
            log.error("Error rendering line, couldn't find reference local point");
            return null;
        }


        WorldPoint startWp = new WorldPoint(3161, 3492, 0);

        List<WorldPoint> lineList = new ArrayList<>();

        int size = config.testFigureSize();

        lineList.add(startWp);
        lineList.add(offsetWorldPoint(startWp,0, size));
        lineList.add(offsetWorldPoint(startWp,size, size));
        lineList.add(offsetWorldPoint(startWp,size, 0));
        lineList.add(offsetWorldPoint(startWp,0, 0));
        lineList.add(offsetWorldPoint(startWp,0, size));
        lineList.add(offsetWorldPoint(startWp,size/4, 0));
        lineList.add(offsetWorldPoint(startWp,size/2, size));
        lineList.add(offsetWorldPoint(startWp,size/4*3, 0));
        lineList.add(offsetWorldPoint(startWp,size, size));

        final int height = -300; // Just hardcoded a random number, you should prob give the sea height

        for (int i = 0; i < lineList.size() - 1; i++)
        {
            renderLineWorld(graphics, playerPos, refLp, lineList.get(i), height, lineList.get(i+1), height, Color.RED, 2, (float)config.clipDistance());
        }

		return null;
	}

    private WorldPoint offsetWorldPoint(final WorldPoint wp, int x, int y)
    {
        WorldPoint ret = wp;
        if (x != 0) ret = ret.dx(x);
        if (y != 0) ret = ret.dy(y);
        return ret;
    }

    private void renderLineWorld(final Graphics2D graphics, final WorldPoint refWp, final LocalPoint refLp, final WorldPoint startWp, int startHeight, final WorldPoint endWp, int endHeight, final Color c, final float lineWidth, final float distanceClip)
    {
        // Now convert the start and end into local points based on an offset
        LocalPoint startLp = new LocalPoint(refLp.getX() + (startWp.getX() - refWp.getX()) * Perspective.LOCAL_TILE_SIZE, refLp.getY() + (startWp.getY() - refWp.getY()) * Perspective.LOCAL_TILE_SIZE, -1);
        LocalPoint endLp   = new LocalPoint(refLp.getX() + (  endWp.getX() - refWp.getX()) * Perspective.LOCAL_TILE_SIZE, refLp.getY() + (  endWp.getY() - refWp.getY()) * Perspective.LOCAL_TILE_SIZE, -1);

        renderLineLocal(graphics, startLp, startHeight, endLp, endHeight, c, lineWidth, distanceClip);
    }

    private void renderLineLocal(final Graphics2D graphics, final LocalPoint start, int startHeight, final LocalPoint end, int endHeight, final Color c, final float lineWidth, final float distanceClip)
    {
        Polygon poly = getLinePoly(client, start, startHeight, end, endHeight, distanceClip);

        if (poly != null)
        {
            OverlayUtil.renderPolygon(graphics, poly, c, c, new BasicStroke(lineWidth));
        }
    }

    public static Point cameraToCanvas(@Nonnull Client client, float x, float y, float z)
    {
        final float viewportXMiddle = client.getViewportWidth() / 2f;
        final float viewportYMiddle = client.getViewportHeight() / 2f;
        final float viewportXOffset = client.getViewportXOffset();
        final float viewportYOffset = client.getViewportYOffset();

        final float zoom3d = client.getScale();

        int viewX, viewY;
        float sX, sY;

        if (z < 0)
        {
            // Never happens since we clip to the near plane, but a failsafe just in case
            return null;
        }
        else
        {
            sX = (viewportXMiddle + (x * zoom3d) / z);
            sY = (viewportYMiddle + (y * zoom3d) / z);
        }

        viewX = Math.round(sX + viewportXOffset);
        viewY = Math.round(sY + viewportYOffset);

        return new Point(viewX, viewY);
    }

    public static float[] localToCamera(@Nonnull Client client, float x, float y, float z)
    {
        final double cameraPitch = client.getCameraFpPitch();
        final double cameraYaw = client.getCameraFpYaw();

        final float pitchSin = (float) Math.sin(cameraPitch);
        final float pitchCos = (float) Math.cos(cameraPitch);
        final float yawSin = (float) Math.sin(cameraYaw);
        final float yawCos = (float) Math.cos(cameraYaw);

        final float cx = (float) client.getCameraFpX();
        final float cy = (float) client.getCameraFpY();
        final float cz = (float) client.getCameraFpZ();

        x -= cx;
        y -= cy;
        z -= cz;

        float x1 = x * yawCos + y * yawSin;
        float y1 = y * yawCos - x * yawSin;
        float y2 = z * pitchCos - y1 * pitchSin;
        float z1 = y1 * pitchCos + z * pitchSin;

        return new float[] { x1, y2, z1 };
    }

    private void lerpPos(float[] srcDst, float[] target, float amount) {
        srcDst[0] = srcDst[0] + (target[0] - srcDst[0]) * amount;
        srcDst[1] = srcDst[1] + (target[1] - srcDst[1]) * amount;
        srcDst[2] = srcDst[2] + (target[2] - srcDst[2]) * amount;
    }

    private Polygon getLinePoly(@Nonnull Client client, @Nonnull LocalPoint localLocation1, int z1, @Nonnull LocalPoint localLocation2, int z2, float distanceClip)
    {
        final int x1 = localLocation1.getX();
        final int y1 = localLocation1.getY();

        final int x2 = localLocation2.getX();
        final int y2 = localLocation2.getY();

        // First turn it into cameraspace so we can clip to the near plane, before turning it into screenspace
        float[] p1Cam = localToCamera(client, x1, y1, z1);
        float[] p2Cam = localToCamera(client, x2, y2, z2);

        final float near = 50; // arbitrary near plane

        if (p1Cam[2] < near && p2Cam[2] < near)
        {
            // both points behind cam, skip this line entirely
            return null;
        }

        if (distanceClip > 0)
        {
            // find points along the line that are x distance away
            final float cx = (float)client.getCameraFpX();
            final float cy = (float)client.getCameraFpY();

            final double rayX = x2 - x1;
            final double rayY = y2 - y1;

            final double camToAX = x1 - (int)cx;
            final double camToAY = y1 - (int)cy;

            // so we dont have to sqrt
            final double distanceClipSquared = distanceClip * distanceClip;
            final double p1DistanceSquared = Math.pow(cx - x1, 2) + Math.pow(cy - y1, 2);
            final double p2DistanceSquared = Math.pow(cx - x2, 2) + Math.pow(cy - y2, 2);

            // Stop calculating if they're both in bounds
            if (p1DistanceSquared > distanceClipSquared || p2DistanceSquared > distanceClipSquared)
            {
                // do some math to figure out the proportions along the line where the distance would be equal to the clip distance
                // sorry this math is messy but at least it works
                final double rayDistSquared = Math.pow(rayX, 2) + Math.pow(rayY, 2);

                final double camDotRay = 2f * ((camToAX * rayX) + (camToAY * rayY));
                final double p1DistanceDifferenceSquared = p1DistanceSquared - distanceClipSquared;

                final double discriminantSquared = Math.pow(camDotRay, 2) - 4.0 * rayDistSquared * p1DistanceDifferenceSquared;

                // If discriminant <= 0, no intersections, discard the line
                if (discriminantSquared <= 0)
                {
                    return null;
                }

                final double discriminant = Math.sqrt(discriminantSquared);

                // two possible intersection ratios
                final double tIntersection1 = (-camDotRay - discriminant) / (2 * rayDistSquared);
                final double tIntersection2 = (-camDotRay + discriminant) / (2 * rayDistSquared);

                // intersection happens exactly on a tangent, or both are past either endpoint, discard this line
                if (tIntersection1 == tIntersection2 || (tIntersection1 <= 0 && tIntersection2 <= 0) || (tIntersection1 >= 1 && tIntersection2 >= 1))
                {
                    return null;
                }

                final float tIntersectionClosestToA = (float)Math.min(tIntersection1, tIntersection2);
                final float tIntersectionClosestToB = (float)Math.max(tIntersection1, tIntersection2);

                // keep p1 original just so when we lerp it we're not lerping to the lerped point
                float[] p1CamOriginal = p1Cam.clone();

                if (p1DistanceSquared > distanceClipSquared && tIntersectionClosestToA > 0 && tIntersectionClosestToA < 1)
                {
                    lerpPos(p1Cam, p2Cam, tIntersectionClosestToA);
                }

                if (p2DistanceSquared > distanceClipSquared && tIntersectionClosestToB > 0 && tIntersectionClosestToB < 1)
                {
                    lerpPos(p2Cam, p1CamOriginal, 1-tIntersectionClosestToB);
                }
            }
        }

        // If point is behind the cam, lerp the point between itself and p1 proportionally until it hits the intersection
        if (p1Cam[2] < near)
        {
            lerpPos(p1Cam, p2Cam, 1 - ((near - p2Cam[2]) / (p1Cam[2] - p2Cam[2])));
            p1Cam[2] = near;
        }

        if (p2Cam[2] < near)
        {
            lerpPos(p2Cam, p1Cam, 1 - ((near - p1Cam[2]) / (p2Cam[2] - p1Cam[2])));
            p2Cam[2] = near;
        }

        Point p1 = cameraToCanvas(client, p1Cam[0], p1Cam[1], p1Cam[2]);
        Point p2 = cameraToCanvas(client, p2Cam[0], p2Cam[1], p2Cam[2]);

        if (p1 == null || p2 == null)
        {
            return null;
        }

        Polygon poly = new Polygon();
        poly.addPoint(p1.getX(), p1.getY());
        poly.addPoint(p2.getX(), p2.getY());

        return poly;
    }
}

// borrowed from porttasks for worldToLocal
class WorldPerspective
{
    private final static int SW = 0;
    private final static int NW = 3;
    private final static int NE = 2;
    private final static int SE = 1;

    public static Collection<WorldPoint> toLocalInstanceFromReal(Client client, WorldPoint worldPoint)
    {
        if (!client.isInInstancedRegion())
        {
            return Collections.singleton(worldPoint);
        }

        if (worldPoint == null) return Collections.singleton(null);

        List<WorldPoint> worldPoints = new ArrayList<>();

        int[][][] instanceTemplateChunks = client.getInstanceTemplateChunks();
        for (int z = 0; z < instanceTemplateChunks.length; ++z)
        {
            for (int x = 0; x < instanceTemplateChunks[z].length; ++x)
            {
                for (int y = 0; y < instanceTemplateChunks[z][x].length; ++y)
                {
                    int chunkData = instanceTemplateChunks[z][x][y];
                    int rotation = chunkData >> 1 & 0x3;
                    int templateChunkY = (chunkData >> 3 & 0x7FF) * CHUNK_SIZE;
                    int templateChunkX = (chunkData >> 14 & 0x3FF) * CHUNK_SIZE;
                    if (worldPoint.getX() >= templateChunkX && worldPoint.getX() < templateChunkX + CHUNK_SIZE
                            && worldPoint.getY() >= templateChunkY && worldPoint.getY() < templateChunkY + CHUNK_SIZE)
                    {
                        WorldPoint p =
                                new WorldPoint(client.getBaseX() + x * CHUNK_SIZE + (worldPoint.getX() & (CHUNK_SIZE - 1)),
                                        client.getBaseY() + y * CHUNK_SIZE + (worldPoint.getY() & (CHUNK_SIZE - 1)),
                                        z);
                        p = rotate(p, rotation);
                        if (p.isInScene(client))
                        {
                            worldPoints.add(p);
                        }
                    }
                }
            }
        }
        return worldPoints;
    }

    private static WorldPoint rotate(WorldPoint point, int rotation)
    {
        int chunkX = point.getX() & -CHUNK_SIZE;
        int chunkY = point.getY() & -CHUNK_SIZE;
        int x = point.getX() & (CHUNK_SIZE - 1);
        int y = point.getY() & (CHUNK_SIZE - 1);
        switch (rotation)
        {
            case 1:
                return new WorldPoint(chunkX + y, chunkY + (CHUNK_SIZE - 1 - x), point.getPlane());
            case 2:
                return new WorldPoint(chunkX + (CHUNK_SIZE - 1 - x), chunkY + (CHUNK_SIZE - 1 - y), point.getPlane());
            case 3:
                return new WorldPoint(chunkX + (CHUNK_SIZE - 1 - y), chunkY + x, point.getPlane());
        }
        return point;
    }

    public static LocalPoint worldToLocal(Client client, WorldPoint worldPoint)
    {
        if (worldPoint == null)
        {
            return null;
        }

        Collection<WorldPoint> instances = WorldPerspective.toLocalInstanceFromReal(client, worldPoint);
        for (WorldPoint wp : instances)
        {
            if (wp == null)
            {
                continue;
            }

            LocalPoint lp = LocalPoint.fromWorld(client.getTopLevelWorldView(), wp);
            if (lp != null)
            {
                return lp;
            }
        }

        return null;
    }

    public static Point worldToCanvasWithOffset(Client client, WorldPoint worldPoint, int zOffset)
    {
        List<Point> canvasPoints = new ArrayList<>();

        if (worldPoint == null)
        {
            return null;
        }

        Collection<WorldPoint> instances = WorldPerspective.toLocalInstanceFromReal(client, worldPoint);
        for (WorldPoint wp : instances)
        {
            if (wp == null)
            {
                continue;
            }

            LocalPoint lp = LocalPoint.fromWorld(client.getTopLevelWorldView(), wp);
            if (lp == null)
            {
                continue;
            }

            Point canvas = net.runelite.api.Perspective.localToCanvas(client, lp, wp.getPlane(), zOffset);
            if (canvas != null)
            {
                canvasPoints.add(canvas);
            }
        }

        if (canvasPoints.isEmpty())
        {
            return null;
        }

        return canvasPoints.get(0);
    }
}