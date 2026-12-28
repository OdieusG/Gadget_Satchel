package io.github.odieusg.gadgetsatchel.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The block positions in a 3 wide by 3 tall beam reaching forward from the player's eyes. */
public final class Beam {
    private Beam() {
    }

    /**
     * Blocks the beam covers, nearest first. {@code yaw}/{@code pitch} are Minecraft's
     * degrees (yaw 0 = south, pitch 90 = straight down). Each step along the beam adds the
     * 3x3 square across it, so diagonal looks still sweep a 3-block-wide path.
     */
    public static List<int[]> positions(double eyeX, double eyeY, double eyeZ, float yaw, float pitch, int range) {
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        double dx = -Math.sin(yawRad) * Math.cos(pitchRad);
        double dy = -Math.sin(pitchRad);
        double dz = Math.cos(yawRad) * Math.cos(pitchRad);
        // Two unit vectors across the beam: "right" (level) and "up" (perpendicular to both).
        double rx = -dz;
        double rz = dx;
        double rLength = Math.sqrt(rx * rx + rz * rz);
        if (rLength < 1e-6) {
            rx = 1;
            rz = 0;
            rLength = 1;
        }
        rx /= rLength;
        rz /= rLength;
        double ux = dy * rz;
        double uy = dz * rx - dx * rz;
        double uz = -dy * rx;
        Set<Long> seen = new LinkedHashSet<>();
        List<int[]> result = new ArrayList<>();
        for (double distance = 1.0; distance <= range; distance += 0.5) {
            double cx = eyeX + dx * distance;
            double cy = eyeY + dy * distance;
            double cz = eyeZ + dz * distance;
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    int x = floor(cx + rx * a + ux * b);
                    int y = floor(cy + uy * b);
                    int z = floor(cz + rz * a + uz * b);
                    long key = ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
                    if (seen.add(key)) {
                        result.add(new int[] {x, y, z});
                    }
                }
            }
        }
        return result;
    }

    private static int floor(double value) {
        int i = (int) value;
        return value < i ? i - 1 : i;
    }
}
