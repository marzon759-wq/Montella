import com.krolasyon.golazo.sim.*;
import java.awt.*; import java.awt.image.*; import java.io.*; import javax.imageio.*;
/** Pictures of a match from above, for looking at shape and movement. */
public class Dump {
    public static void main(String[] a) throws Exception {
        Match m = new Match(Team.TURKIYE, Team.SPAIN, 180, Long.parseLong(a[0]));
        int from = Integer.parseInt(a[1]), step = 14, S = 4, W = 110 * S, H = 72 * S;
        BufferedImage im = new BufferedImage(W * 4, H * 4, 1); Graphics2D g = im.createGraphics();
        for (int i = 0; i < from; i++) m.tick();
        for (int f = 0; f < 16; f++) {
            g.setTransform(new java.awt.geom.AffineTransform()); g.translate(f % 4 * W + W / 2, f / 4 * H + H / 2);
            g.setColor(new Color(0x2c7a2c)); g.fillRect(-W / 2 + 1, -H / 2 + 1, W - 2, H - 2); g.setColor(Color.WHITE);
            g.drawRect(-50 * S, -32 * S, 100 * S, 64 * S); g.drawLine(0, -32 * S, 0, 32 * S); g.drawRect(-50 * S, -20 * S, 16 * S, 40 * S); g.drawRect(34 * S, -20 * S, 16 * S, 40 * S);
            g.drawString(m.phase + " " + m.tick + " " + m.goals[0] + "-" + m.goals[1] + (m.dir(0) > 0 ? " red->" : " <-red"), -50 * S, -33 * S);
            for (Footballer p : m.all) if (!p.off) { g.setColor(p.side == 0 ? Color.RED : Color.YELLOW); int x = (int) (p.x * S), z = (int) (p.z * S); g.fillOval(x - 5, z - 5, 10, 10); g.drawLine(x, z, (int) ((p.x + p.vx) * S), (int) ((p.z + p.vz) * S)); if (p == m.owner) { g.setColor(Color.WHITE); g.drawOval(x - 7, z - 7, 14, 14); } if (p.act != Act.NONE) { g.setColor(Color.WHITE); g.drawString(p.act.name(), x + 6, z); } }
            g.setColor(Color.BLACK); g.fillOval((int) (m.ball.x * S) - 3, (int) (m.ball.z * S) - 3, 7, 7);
            for (int i = 0; i < step; i++) m.tick();
        }
        ImageIO.write(im, "png", new File(a[2]));
    }
}
