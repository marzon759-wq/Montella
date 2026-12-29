package dev.rev.denji;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

final class FirstPerson {
    private static final FirstPerson.Key IDLE = rest(0.0);
    private static final FirstPerson.Key[] START_R = new FirstPerson.Key[]{
        k(0.0, 0.45, 0.47, 0.13, -7.0, 2.0, 1.0),
        k(5.0, 0.34, 0.39, 0.15, 23.0, 14.0, -2.0),
        k(10.0, 0.267, 0.27, 0.2, 56.0, 22.0, 59.0),
        k(13.0, 0.265, 0.267, 0.2, 56.0, 22.0, 62.0),
        k(17.6, 0.436, 0.314, 0.314, 22.0, 25.0, 73.0),
        k(20.0, 0.475, 0.356, 0.293, 16.0, 20.0, 51.0),
        k(25.0, 0.414, 0.398, 0.178, 4.0, 3.0, 18.0),
        k(30.0, 0.314, 0.342, 0.174, 20.0, 14.0, -18.0),
        k(34.0, 0.33, 0.267, 0.2, 31.0, 25.0, -28.0),
        k(37.0, 0.39, 0.299, 0.218, 5.0, 19.0, -16.0),
        k(41.0, 0.379, 0.323, 0.177, 1.0, 10.0, -12.0),
        k(45.0, 0.315, 0.283, 0.242, 13.0, 23.0, -35.0),
        k(49.0, 0.481, 0.342, 0.211, -7.0, 19.0, -11.0),
        rest(56.0)
    };
    private static final FirstPerson.Key[] START_L = new FirstPerson.Key[]{
        k(0.0, 0.43, 0.51, 0.13, -6.0, 3.0, 7.0),
        k(9.0, 0.42, 0.361, 0.214, 13.0, 14.0, -56.0),
        k(14.0, 0.41, 0.341, 0.187, 11.0, 17.0, -38.0),
        k(19.0, 0.348, 0.402, 0.15, 4.0, 12.0, -19.0),
        k(24.0, 0.397, 0.34, 0.19, 19.0, 15.0, -15.0),
        k(30.0, 0.462, 0.364, 0.164, 8.0, 8.0, 18.0),
        k(35.0, 0.406, 0.315, 0.21, 22.0, 16.0, -21.0),
        k(38.0, 0.327, 0.276, 0.19, 32.0, 24.0, -23.0),
        k(41.0, 0.392, 0.293, 0.209, 2.0, 21.0, -8.0),
        k(45.0, 0.326, 0.29, 0.242, 18.0, 22.0, -31.0),
        k(49.0, 0.47, 0.347, 0.213, -9.0, 16.0, -8.0),
        rest(56.0)
    };
    private static final FirstPerson.Key[] STOP = new FirstPerson.Key[]{
        IDLE,
        k(2.0, 0.334, 0.301, 0.225, 15.0, 21.0, -18.0),
        k(5.0, 0.37, 0.32, 0.18, 7.0, 13.0, -27.0),
        k(9.0, 0.358, 0.337, 0.21, 20.0, 16.0, 14.0),
        k(14.0, 0.39, 0.37, 0.19, 11.0, 13.0, 38.0),
        k(21.0, 0.42, 0.5, 0.09, 3.0, -5.0, 8.0)
    };
    private static final FirstPerson.Key[] CUT = new FirstPerson.Key[]{
        IDLE,
        k(2.0, 0.454, 0.285, 0.196, -11.0, 37.0, -38.0),
        k(4.0, 0.302, 0.236, 0.246, 34.0, 22.0, -66.0),
        k(5.45, 0.211, 0.262, 0.228, 58.0, 6.0, -89.0),
        k(7.0, 0.265, 0.325, 0.167, 37.0, 2.0, -50.0),
        rest(10.0)
    };
    private static final FirstPerson.Key[] BACK = new FirstPerson.Key[]{
        IDLE,
        k(1.9, 0.424, 0.373, 0.148, 2.0, 3.0, -48.0),
        k(4.0, 0.315, 0.241, 0.263, 35.0, 21.0, -75.0),
        k(5.6, 0.249, 0.222, 0.205, 65.0, 32.0, -63.0),
        k(7.7, 0.327, 0.277, 0.184, 28.0, 26.0, -40.0),
        rest(10.0)
    };
    private static final FirstPerson.Key[] CHOP = new FirstPerson.Key[]{
        IDLE,
        k(3.6, 0.354, 0.262, 0.175, 9.0, 50.0, 10.0),
        k(5.0, 0.273, 0.198, 0.213, 19.0, 43.0, 5.0),
        k(7.2, 0.218, 0.229, 0.235, 24.0, 17.0, 1.0),
        k(9.0, 0.275, 0.313, 0.187, 19.0, 0.0, 1.0),
        k(11.0, 0.37, 0.38, 0.16, 9.0, 6.0, -3.0),
        rest(14.0)
    };
    private static final FirstPerson.Key[] UPPERCUT = new FirstPerson.Key[]{
        IDLE,
        k(2.7, 0.432, 0.407, 0.163, 24.0, 3.0, 29.0),
        k(5.0, 0.253, 0.247, 0.241, 28.0, 22.0, 16.0),
        k(6.8, 0.245, 0.201, 0.201, 48.0, 44.0, 15.0),
        k(8.4, 0.348, 0.253, 0.165, 23.0, 38.0, 4.0),
        rest(12.0)
    };
    private static final FirstPerson.Key[] CROSS = new FirstPerson.Key[]{
        IDLE,
        k(3.0, 0.34, 0.275, 0.17, 27.0, 32.0, -18.0),
        k(6.6, 0.481, 0.212, 0.199, -6.0, 27.0, -66.0),
        k(9.0, 0.304, 0.229, 0.225, 42.0, 23.0, -71.0),
        k(10.4, 0.237, 0.231, 0.193, 65.0, 12.0, -76.0),
        k(13.0, 0.313, 0.322, 0.179, 35.0, 5.0, -48.0),
        rest(18.0)
    };
    private static final FirstPerson.Key[] SPIN = new FirstPerson.Key[]{
        IDLE,
        k(2.0, 0.446, 0.302, 0.151, -9.0, 33.0, -68.0),
        k(4.0, 0.32, 0.222, 0.221, 35.0, 20.0, -88.0),
        k(5.8, 0.249, 0.243, 0.197, 59.0, 15.0, -73.0),
        rest(8.0)
    };
    private static final FirstPerson.Key[] RIP = new FirstPerson.Key[]{
        IDLE,
        k(1.5, 0.412, 0.344, 0.118, 10.0, 11.0, -36.0),
        k(3.8, 0.291, 0.261, 0.265, 26.0, 21.0, -51.0),
        k(5.1, 0.245, 0.25, 0.211, 41.0, 21.0, -39.0),
        rest(8.0)
    };
    private static final FirstPerson.Key[] DASH = new FirstPerson.Key[]{
        IDLE,
        k(1.8, 0.383, 0.309, 0.16, 8.0, 14.0, -14.0),
        k(4.0, 0.273, 0.249, 0.259, 16.0, 21.0, -47.0),
        k(8.0, 0.283, 0.255, 0.262, 19.0, 20.0, -42.0),
        k(10.0, 0.437, 0.277, 0.185, -5.0, 22.0, -33.0),
        rest(14.0)
    };
    private static final FirstPerson.Key[] DIVE = new FirstPerson.Key[]{
        IDLE,
        k(4.0, 0.42, 0.396, 0.147, 18.0, 6.0, 12.0),
        k(8.0, 0.447, 0.295, 0.18, 5.0, 31.0, -19.0),
        k(11.0, 0.327, 0.233, 0.204, 18.0, 47.0, 0.0),
        k(13.0, 0.292, 0.231, 0.227, 23.0, 39.0, -4.0),
        k(15.0, 0.244, 0.257, 0.248, 21.0, 10.0, -11.0),
        k(16.6, 0.309, 0.385, 0.17, 14.0, 3.0, -11.0),
        k(19.0, 0.386, 0.314, 0.166, 13.0, 11.0, -18.0),
        rest(23.0)
    };
    private static final FirstPerson.Key[] HOOK = new FirstPerson.Key[]{
        IDLE,
        k(1.5, 0.415, 0.354, 0.157, 9.0, 16.0, -41.0),
        k(3.5, 0.332, 0.262, 0.252, 9.0, 17.0, -66.0),
        k(7.5, 0.348, 0.258, 0.234, 12.0, 16.0, -62.0),
        k(11.0, 0.397, 0.323, 0.186, 18.0, 23.0, -31.0),
        rest(16.0)
    };
    private static final FirstPerson.Key[] BLOCK = new FirstPerson.Key[]{
        IDLE, k(2.6, 0.296, 0.281, 0.225, 62.0, 34.0, -26.0), k(5.0, 0.305, 0.29, 0.224, 59.0, 32.0, -18.0)
    };
    private static final FirstPerson.Key[] FLINCH = new FirstPerson.Key[]{
        IDLE, k(1.4, 0.407, 0.289, 0.159, 2.0, 27.0, -40.0), k(3.7, 0.42, 0.37, 0.178, 16.0, 4.0, -7.0), rest(8.0)
    };
    private static final FirstPerson.Key[] LAND = new FirstPerson.Key[]{
        IDLE, k(1.8, 0.396, 0.405, 0.169, 11.0, 8.0, -24.0), k(4.0, 0.36, 0.321, 0.224, 8.0, 20.0, -11.0), rest(7.0)
    };
    private static final FirstPerson.Key[] BALANCE = new FirstPerson.Key[]{
        IDLE, k(0.34, 0.389, 0.362, 0.154, 0.0, 9.0, -8.0), k(0.6, 0.421, 0.312, 0.182, 9.0, 18.0, -33.0), rest(1.0)
    };
    private static final FirstPerson.Key[] SLIP_LEAD = new FirstPerson.Key[]{
        IDLE,
        k(1.4, 0.319, 0.321, 0.214, 13.0, 21.0, -24.0),
        k(3.5, 0.424, 0.388, 0.14, -7.0, 11.0, 18.0),
        k(5.2, 0.452, 0.351, 0.153, -9.0, 18.0, 37.0),
        k(7.8, 0.39, 0.31, 0.218, 14.0, 17.0, 2.0),
        rest(10.0)
    };
    private static final FirstPerson.Key[] SLIP_TRAIL = new FirstPerson.Key[]{
        IDLE,
        k(1.5, 0.393, 0.301, 0.19, 17.0, 21.0, -28.0),
        k(3.6, 0.286, 0.248, 0.207, 38.0, 30.0, -56.0),
        k(5.5, 0.244, 0.28, 0.184, 52.0, 23.0, -61.0),
        k(7.5, 0.33, 0.353, 0.162, 20.0, 10.0, -33.0),
        rest(10.0)
    };
    private static final FirstPerson.Key[] BACKSTEP = new FirstPerson.Key[]{
        IDLE,
        k(1.1, 0.398, 0.371, 0.155, 8.0, 10.0, -28.0),
        k(3.0, 0.306, 0.266, 0.235, 21.0, 21.0, -53.0),
        k(5.0, 0.28, 0.256, 0.282, 15.0, 27.0, -29.0),
        k(7.4, 0.377, 0.374, 0.211, 1.0, 13.0, -8.0),
        rest(10.0)
    };
    private static final FirstPerson.Key[] WEAVE = new FirstPerson.Key[]{
        IDLE,
        k(1.3, 0.353, 0.315, 0.211, 23.0, 17.0, -35.0),
        k(3.5, 0.447, 0.289, 0.148, 14.0, 23.0, -69.0),
        k(5.3, 0.474, 0.337, 0.163, 1.0, 21.0, -72.0),
        k(7.5, 0.331, 0.337, 0.242, 13.0, 15.0, -29.0),
        rest(10.0)
    };
    private static final FirstPerson.Key[] PARRY = new FirstPerson.Key[]{
        k(0.0, 0.305, 0.29, 0.224, 59.0, 32.0, -18.0),
        k(1.1, 0.282, 0.257, 0.248, 65.0, 35.0, -29.0),
        k(2.4, 0.24, 0.284, 0.155, 60.0, 29.0, -24.0),
        k(4.45, 0.401, 0.224, 0.224, 9.0, 29.0, -68.0),
        k(5.75, 0.435, 0.273, 0.203, -8.0, 23.0, -48.0),
        rest(8.0)
    };
    private static final FirstPerson.Key[] RIPOSTE_R = new FirstPerson.Key[]{
        IDLE,
        k(2.3, 0.428, 0.311, 0.149, -1.0, 35.0, 11.0),
        k(4.8, 0.433, 0.216, 0.169, 6.0, 39.0, -37.0),
        k(7.0, 0.291, 0.209, 0.258, 36.0, 20.0, -66.0),
        k(8.6, 0.215, 0.257, 0.221, 70.0, 8.0, -81.0),
        k(11.0, 0.239, 0.324, 0.17, 54.0, 4.0, -51.0),
        k(13.8, 0.39, 0.345, 0.183, 8.0, 18.0, -24.0),
        rest(16.0)
    };
    private static final FirstPerson.Key[] RIPOSTE_L = new FirstPerson.Key[]{
        IDLE,
        k(2.7, 0.304, 0.27, 0.249, 34.0, 24.0, -48.0),
        k(5.0, 0.252, 0.245, 0.239, 20.0, 29.0, -39.0),
        k(7.0, 0.384, 0.338, 0.162, 9.0, 11.0, -28.0),
        k(9.5, 0.447, 0.354, 0.129, -3.0, 13.0, -12.0),
        k(12.4, 0.343, 0.312, 0.218, 15.0, 19.0, -26.0),
        rest(16.0)
    };
    private static final FirstPerson.Key[] SMASH = new FirstPerson.Key[]{
        IDLE,
        k(2.4, 0.315, 0.368, 0.142, 18.0, 7.0, -24.0),
        k(5.5, 0.426, 0.268, 0.167, 6.0, 34.0, -21.0),
        k(8.8, 0.324, 0.204, 0.18, 15.0, 51.0, 4.0),
        k(11.1, 0.293, 0.207, 0.176, 19.0, 49.0, 8.0),
        k(13.0, 0.241, 0.254, 0.253, 23.0, 15.0, -9.0),
        k(14.4, 0.279, 0.37, 0.203, 22.0, -1.0, -23.0),
        k(15.6, 0.31, 0.342, 0.199, 18.0, 10.0, -12.0),
        k(17.8, 0.316, 0.37, 0.17, 14.0, 6.0, -19.0),
        k(20.0, 0.382, 0.32, 0.211, 4.0, 15.0, -17.0),
        rest(22.0)
    };
    private static final FirstPerson.Key[] AWAKEN = new FirstPerson.Key[]{
        IDLE,
        k(3.0, 0.406, 0.376, 0.152, 7.0, 5.0, -31.0),
        k(7.0, 0.348, 0.288, 0.208, 23.0, 23.0, -41.0),
        k(11.0, 0.264, 0.26, 0.192, 54.0, 25.0, -54.0),
        k(15.0, 0.239, 0.232, 0.18, 65.0, 31.0, -68.0),
        k(17.0, 0.255, 0.24, 0.186, 63.0, 28.0, -67.0),
        k(19.5, 0.435, 0.187, 0.229, -4.0, 37.0, -25.0),
        k(22.0, 0.477, 0.231, 0.186, -14.0, 29.0, -19.0),
        k(25.0, 0.407, 0.301, 0.171, 12.0, 9.0, -48.0),
        k(28.0, 0.348, 0.226, 0.216, 21.0, 32.0, -28.0),
        k(31.5, 0.493, 0.257, 0.195, -11.0, 38.0, -6.0),
        k(34.0, 0.468, 0.274, 0.191, -4.0, 26.0, 8.0),
        k(37.0, 0.391, 0.342, 0.192, 11.0, 10.0, -21.0),
        rest(40.0)
    };
    private static final FirstPerson.Key[] EXEC_R = new FirstPerson.Key[]{
        IDLE,
        k(2.6, 0.322, 0.277, 0.165, 31.0, 31.0, -79.0),
        k(5.0, 0.454, 0.197, 0.181, -12.0, 46.0, -37.0),
        k(7.0, 0.229, 0.159, 0.264, 36.0, 14.0, -56.0),
        k(8.2, 0.129, 0.222, 0.239, 71.0, 0.0, -80.0),
        k(10.6, 0.381, 0.372, 0.133, 12.0, 4.0, -22.0),
        k(13.1, 0.456, 0.24, 0.171, -11.0, 22.0, -88.0),
        k(15.0, 0.235, 0.174, 0.287, 39.0, 15.0, -88.0),
        k(16.3, 0.138, 0.175, 0.221, 74.0, 14.0, -97.0),
        k(19.0, 0.365, 0.335, 0.152, 5.0, 1.0, -49.0),
        k(21.1, 0.396, 0.397, 0.146, 13.0, -4.0, -127.0),
        k(23.0, 0.214, 0.178, 0.28, 29.0, 15.0, -158.0),
        k(24.5, 0.124, 0.12, 0.234, 63.0, 54.0, -153.0),
        k(26.0, 0.278, 0.168, 0.167, 22.0, 57.0, -74.0),
        k(28.0, 0.329, 0.08, 0.188, 14.0, 67.0, -11.0),
        k(29.7, 0.264, 0.111, 0.229, 19.0, 55.0, -8.0),
        k(31.0, 0.164, 0.151, 0.313, 20.0, 14.0, -16.0),
        k(32.5, 0.178, 0.371, 0.224, 16.0, -23.0, -21.0),
        k(34.0, 0.216, 0.318, 0.236, 17.0, 0.0, -16.0),
        k(36.0, 0.252, 0.36, 0.189, 14.0, -4.0, -31.0),
        k(39.0, 0.376, 0.319, 0.159, -1.0, 20.0, -53.0),
        rest(44.0)
    };
    private static final FirstPerson.Key[] EXEC_L = new FirstPerson.Key[]{
        IDLE,
        k(3.2, 0.316, 0.253, 0.235, 44.0, 29.0, -39.0),
        k(6.8, 0.39, 0.351, 0.14, 11.0, 6.0, -15.0),
        k(9.3, 0.427, 0.367, 0.171, -7.0, -2.0, -96.0),
        k(11.0, 0.238, 0.17, 0.274, 41.0, 17.0, -82.0),
        k(12.4, 0.155, 0.111, 0.224, 67.0, 36.0, -57.0),
        k(15.0, 0.398, 0.309, 0.159, -2.0, 11.0, -52.0),
        k(17.1, 0.45, 0.215, 0.19, -14.0, 12.0, -85.0),
        k(19.0, 0.224, 0.159, 0.28, 42.0, 13.0, -90.0),
        k(20.3, 0.137, 0.184, 0.219, 73.0, 10.0, -111.0),
        k(23.0, 0.389, 0.341, 0.148, 0.0, 8.0, -59.0),
        k(25.0, 0.418, 0.213, 0.182, -7.0, 34.0, -38.0),
        k(27.6, 0.327, 0.095, 0.163, 12.0, 64.0, 1.0),
        k(29.6, 0.263, 0.121, 0.195, 18.0, 55.0, -7.0),
        k(31.3, 0.171, 0.158, 0.282, 23.0, 14.0, -9.0),
        k(32.9, 0.191, 0.384, 0.221, 14.0, -24.0, -21.0),
        k(34.3, 0.221, 0.312, 0.208, 17.0, -2.0, -8.0),
        k(36.6, 0.269, 0.37, 0.194, 15.0, 1.0, -18.0),
        k(39.5, 0.392, 0.328, 0.161, -4.0, 18.0, -42.0),
        rest(44.0)
    };
    private static final FirstPerson.Key LOWER = k(0.0, 0.281, 0.399, 0.228, 19.0, 13.0, -26.0);
    private static final FirstPerson.Key[] UNFOLD = new FirstPerson.Key[]{
        k(0.0, 0.357, 0.62, 0.116, 51.0, -11.0, -85.0),
        k(20.0, 0.335, 0.502, 0.139, 41.0, 2.0, -64.0),
        k(22.0, 0.212, 0.341, 0.203, 52.0, 16.0, -78.0),
        k(24.2, 0.344, 0.325, 0.267, 2.0, 19.0, -19.0),
        k(26.8, 0.304, 0.391, 0.184, 9.0, 8.0, -24.0),
        k(29.0, 0.232, 0.36, 0.237, 29.0, 21.0, -67.0),
        k(32.0, 0.372, 0.328, 0.224, -7.0, 17.0, -26.0),
        k(36.0, 0.258, 0.417, 0.201, 25.0, 12.0, -17.0),
        k(40.0, 0.281, 0.399, 0.228, 19.0, 13.0, -26.0)
    };
    private static final FirstPerson.Key[] RAKE = new FirstPerson.Key[]{
        LOWER,
        k(1.7, 0.386, 0.369, 0.178, -7.0, 7.0, -43.0),
        k(3.4, 0.34, 0.286, 0.217, 11.0, 12.0, -71.0),
        k(4.65, 0.168, 0.238, 0.283, 42.0, 18.0, -90.0),
        k(5.9, 0.127, 0.236, 0.219, 62.0, 19.0, -94.0),
        k(7.0, 0.212, 0.367, 0.191, 23.0, 7.0, -52.0),
        k(8.0, 0.281, 0.399, 0.228, 19.0, 13.0, -26.0)
    };
    private static final FirstPerson.Key[] LOW_SLAM = new FirstPerson.Key[]{
        LOWER,
        k(3.0, 0.343, 0.278, 0.193, 1.0, 33.0, -62.0),
        k(4.75, 0.393, 0.231, 0.226, 5.0, 39.0, -34.0),
        k(6.0, 0.288, 0.235, 0.291, 7.0, 24.0, -21.0),
        k(7.7, 0.22, 0.328, 0.254, 14.0, 0.0, -49.0),
        k(9.5, 0.188, 0.42, 0.216, 27.0, -5.0, -81.0),
        k(11.0, 0.251, 0.378, 0.239, 21.0, 9.0, -39.0),
        k(14.0, 0.324, 0.4, 0.189, 9.0, 7.0, -42.0),
        k(18.0, 0.281, 0.399, 0.228, 19.0, 13.0, -26.0)
    };
    private static final Denji.Move[] MOVES = Denji.Move.values();

    private FirstPerson() {
    }

    private static FirstPerson.Key k(double var0, double var2, double var4, double var6, double var8, double var10, double var12) {
        return new FirstPerson.Key((float)var0, (float)var2, (float)var4, (float)var6, (float)var8, (float)var10, (float)var12);
    }

    private static FirstPerson.Key rest(double var0) {
        return k(var0, 0.362, 0.343, 0.199, 6.0, 13.0, -14.0);
    }

    static FirstPerson.Guide guide(float var0, float var1) {
        LocalPlayer var2 = Minecraft.getInstance().player;
        if (var2 == null) {
            return new FirstPerson.Guide(0.0F, 0.0F, 0.0F, 0.0F);
        } else {
            float var3 = Mth.wrapDegrees(var2.getViewYRot(var0) - Mth.rotLerp(var0, var2.yBobO, var2.yBob));
            float var4 = var2.getViewXRot(var0) - Mth.lerp(var0, var2.xBobO, var2.xBob);
            float var5 = !var2.onGround() && !var2.isPassenger() && !var2.isInWaterOrBubble() ? Mth.clamp((float)var2.getDeltaMovement().y * 1.9F, -1.0F, 1.0F) : 0.0F;
            return new FirstPerson.Guide(
                var1 * Mth.clamp(var3 * 0.065F, -1.0F, 1.0F),
                var1 * Mth.clamp(var4 * 0.073F, -1.0F, 1.0F),
                var1 * var5,
                var1 * (float)(var2.isCrouching() ? 1 : 0)
            );
        }
    }

    static float restWeight(String var0, float var1) {
        if (var0.isEmpty()) {
            return 1.0F;
        } else if (var0.equals("parry")) {
            return ease((var1 - 6.0F) / 2.0F);
        } else if (!var0.equals("guard") && !var0.equals("block")) {
            int var2 = var0.equals("hurt") ? 8 : (var0.equals("land") ? 7 : 0);

            for (Denji.Move var6 : MOVES) {
                if (var6.clip.equals(var0)) {
                    var2 = var6.length;
                    break;
                }
            }

            return 1.0F - ease(var1 / 1.8F) * (var2 == 0 ? 1.0F : ease(((float)var2 - var1) / 2.2F));
        } else {
            return 1.0F - ease(var1 / 2.0F);
        }
    }

    private static float ease(float var0) {
        var0 = Mth.clamp(var0, 0.0F, 1.0F);
        return var0 * var0 * (3.0F - 2.0F * var0);
    }

    private static float mix(float var0, float var1, float var2) {
        return var0 + (var1 - var0) * var2;
    }

    private static FirstPerson.Key at(FirstPerson.Key[] var0, float var1) {
        FirstPerson.Key var2 = var0[0];
        if (var1 <= var2.tick) {
            return var2;
        } else {
            for (int var3 = 1; var3 < var0.length; var3++) {
                FirstPerson.Key var4 = var0[var3];
                if (var1 <= var4.tick) {
                    float var5 = ease((var1 - var2.tick) / (var4.tick - var2.tick));
                    return new FirstPerson.Key(
                        var1,
                        mix(var2.lateral, var4.lateral, var5),
                        mix(var2.down, var4.down, var5),
                        mix(var2.depth, var4.depth, var5),
                        mix(var2.inward, var4.inward, var5),
                        mix(var2.lift, var4.lift, var5),
                        mix(var2.roll, var4.roll, var5)
                    );
                }

                var2 = var4;
            }

            return var2;
        }
    }

    private static FirstPerson.Key interpolate(FirstPerson.Key var0, FirstPerson.Key var1, float var2) {
        return new FirstPerson.Key(
            var2,
            mix(var0.lateral, var1.lateral, var2),
            mix(var0.down, var1.down, var2),
            mix(var0.depth, var1.depth, var2),
            mix(var0.inward, var1.inward, var2),
            mix(var0.lift, var1.lift, var2),
            mix(var0.roll, var1.roll, var2)
        );
    }

    private static FirstPerson.Key closing(int var0, float var1, boolean var2, boolean var3) {
        FirstPerson.Key var4 = var3 ? LOWER : (var0 == 1 ? k(0.0, 0.31, 0.31, 0.27, 11.0, 3.0, -11.0) : IDLE);
        FirstPerson.Key var5 = var4;
        int var6 = 0;

        for (int var10 : Finale.beats(var0)) {
            char var11 = Finale.get(var0).hands().charAt(var6++);
            float var12 = var1 - (float)var10 - (var3 ? 0.84F : 0.0F);
            boolean var13 = var10 == Finale.end(var0);
            float var14 = var13 ? 6.6F : 2.65F;
            float var15 = var13 ? 7.0F : 3.1F;
            if (!(var12 <= -var14) && !(var12 >= var15)) {
                boolean var16 = var11 == 'X' || var11 == 'D' || var11 == 'U' || var11 == 'R' == (var2 != var3);
                FirstPerson.Key var17 = k(0.0, 0.46, 0.27, 0.135, -16.0, 37.0, -58.0);
                FirstPerson.Key var18;
                if (!var16) {
                    var18 = k(0.0, 0.39, 0.37, 0.21, -11.0, 14.0, -24.0);
                } else if (var0 == 1) {
                    var18 = var6 == 3
                        ? k(0.0, 0.29, 0.22, 0.32, 18.0, 28.0, 0.0)
                        : k(0.0, var13 ? 0.038 : 0.115, 0.153, var13 ? 0.535 : 0.449, var13 ? 44.0 : 11.0, 0.0, -5.0);
                } else {
                    var18 = switch (var11) {
                        case 'D' -> k(0.0, 0.23, 0.326, 0.407, 9.0, -14.0, -4.0);
                        case 'U' -> k(0.0, 0.17, 0.123, 0.332, 8.0, 62.0, -33.0);
                        case 'X' -> k(0.0, -0.079, 0.244, 0.334, 51.0, 9.0, -70.0);
                        default -> k(0.0, var6 % 2 == 1 ? 0.056 : -0.032, 0.221, 0.36, 37.0, 13.0, var6 % 2 == 1 ? -53.0 : 44.0);
                    };
                }

                if (var3) {
                    var18 = k(
                        0.0,
                        (double)var18.lateral + 0.058,
                        (double)var18.down + 0.112,
                        (double)var18.depth - 0.07,
                        (double)(var18.inward + 9.0F),
                        (double)(var18.lift - 7.0F),
                        (double)(-var18.roll)
                    );
                }

                float var19 = ease((var12 + var14) / (var14 * 0.54F));
                float var20 = ease((var12 + var14 * 0.51F) / (var14 * 0.51F));
                var5 = interpolate(interpolate(var5, var17, var16 ? var19 * (1.0F - var20) : 0.0F), var18, var20 * (1.0F - ease(var12 / var15)));
            }
        }

        return var5;
    }

    private static FirstPerson.Key motion(String var0, float var1, boolean var2) {
        return switch (var0) {
            case "transform" -> at(var2 ? START_R : START_L, var1);
            case "awaken" -> at(AWAKEN, var1 - (var2 ? 0.0F : 0.37F));
            case "execution" -> at(var2 ? EXEC_R : EXEC_L, var1);
            case "revert" -> at(STOP, var1 - (float)(var2 ? 2 : 0));
            case "punch", "slash1" -> var2 ? at(CUT, var1) : at(BALANCE, var1 / 10.0F);
            case "slash2" -> var2 ? at(BALANCE, var1 / 10.0F) : at(BACK, var1);
            case "slash3" -> at(CHOP, var1 - (var2 ? 0.0F : 0.67F));
            case "slash4" -> var2 ? at(UPPERCUT, var1) : at(BALANCE, var1 / 12.0F);
            case "slash5" -> at(CROSS, var1 - (var2 ? 0.0F : 0.46F));
            case "guard", "block" -> at(BLOCK, var1);
            case "parry" -> at(PARRY, var1 - (var2 ? 0.0F : 0.25F));
            case "counter" -> at(var2 ? RIPOSTE_R : RIPOSTE_L, var1);
            case "smash" -> at(SMASH, var1 - (var2 ? 0.0F : 0.32F));
            case "dodge_left" -> at(var2 ? SLIP_TRAIL : SLIP_LEAD, var1);
            case "dodge_right" -> at(var2 ? SLIP_LEAD : SLIP_TRAIL, var1);
            case "dodge_back" -> at(BACKSTEP, var1 - (var2 ? 0.0F : 0.48F));
            case "dodge_forward" -> at(WEAVE, var1 - (var2 ? 0.0F : 0.82F));
            case "hurt" -> at(FLINCH, var1 - (var2 ? 0.0F : 0.43F));
            case "land" -> at(LAND, var1);
            case "hook" -> var2 ? at(BACK, var1 - 8.0F) : at(HOOK, var1);
            case "dash" -> at(DASH, var1 - (var2 ? 0.0F : 0.5F));
            case "dive" -> at(DIVE, var1 - (var2 ? 0.0F : 0.31F));
            case "rip" -> at(RIP, var1 <= (float)(var2 ? 24 : 28) ? Math.max(0.0F, var1 - (float)(var2 ? 0 : 4)) % 8.0F : 8.0F);
            case "cyclone" -> at(SPIN, !var2 && var1 >= 19.3F ? (var1 - 19.3F) * 8.0F / 4.7F : Math.max(0.0F, var1 - (var2 ? 0.0F : 3.3F)) % 8.0F);
            default -> IDLE;
        };
    }

    private static FirstPerson.Key lower(String var0, float var1, boolean var2) {
        float var3 = var2 ? 0.0F : 0.46F;
        if (var0.equals("awaken")) {
            return at(UNFOLD, var1 - var3);
        } else if (var0.equals("execution")) {
            if (var1 >= 26.0F) {
                return at(LOW_SLAM, var1 - 26.0F - var3);
            } else {
                float var8 = var1 - (var2 ? 7.7F : 3.7F);
                return !(var8 < 0.0F) && !(var8 >= (var2 ? 16.0F : 22.3F))
                    ? at(RAKE, !var2 && var8 > 16.0F ? (var8 - 16.0F) * 8.0F / 6.3F : var8 % 8.0F)
                    : LOWER;
            }
        } else if (var0.equals("guard") || var0.equals("block")) {
            float var7 = ease(var1 / 3.0F);
            return k(
                (double)var1,
                0.281 + 0.054 * (double)var7,
                0.399 - 0.078 * (double)var7,
                0.228 + 0.044 * (double)var7,
                (double)(19.0F - 7.0F * var7),
                (double)(13.0F + 8.0F * var7),
                (double)(-26.0F - 31.0F * var7)
            );
        } else if (!var0.equals("rip") && !var0.equals("cyclone")) {
            FirstPerson.Key var6 = motion(var0, Math.max(0.0F, var1 - 0.81F), !var2);
            return k(
                (double)var1,
                0.281 + 0.74 * (double)(var6.lateral - IDLE.lateral),
                0.399 + 0.73 * (double)(var6.down - IDLE.down),
                0.228 + 0.66 * (double)(var6.depth - IDLE.depth),
                19.0 + 0.54 * (double)(var6.inward - IDLE.inward),
                13.0 + 0.58 * (double)(var6.lift - IDLE.lift),
                -26.0 + 0.74 * (double)(var6.roll - IDLE.roll)
            );
        } else {
            float var4 = var0.equals("rip") ? 30.0F : 24.0F;
            float var5 = var1 - (float)(var2 ? 2 : 6);
            return !(var5 < 0.0F) && !(var1 >= var4) ? at(RAKE, var5 % 8.0F * 8.0F / Math.min(8.0F, var4 - var1 + var5 % 8.0F)) : LOWER;
        }
    }

    static void hands(
        Rig var0,
        GeoObjectRenderer<Rig> var1,
        ResourceLocation var2,
        ResourceLocation var3,
        PoseStack var4,
        MultiBufferSource var5,
        int var6,
        float var7,
        String var8,
        float var9,
        float var10
    ) {
        BakedGeoModel var11 = var1.getGeoModel().getBakedModel(var2);
        RenderType var12 = RenderType.entityCutoutNoCull(var3);
        VertexConsumer var13 = var5.getBuffer(var12);
        LocalPlayer var14 = Minecraft.getInstance().player;
        float var15 = var14 == null ? 0.0F : Math.min(1.0F, var14.walkAnimation.speed(var7));
        float var16 = var14 == null ? 0.0F : var14.walkAnimation.position(var7) * 0.82F;
        boolean var17 = var8.equals("transform");
        boolean var18 = var8.equals("revert");
        boolean var19 = var8.equals("guard") || var8.equals("block");
        boolean var20 = var0.style == 3;
        boolean var21 = var8.equals("awaken");
        boolean var22 = var8.equals("human_execution");
        boolean var23 = var22 || var8.equals("execution");
        boolean var24 = var8.equals("parry");
        boolean var25 = var19 || var8.equals("slash5") || var21;
        float var26 = var20 ? (var21 ? ease((var9 - 17.0F) / 5.0F) : 1.0F) : 0.0F;
        float var27 = var21
            ? ease((var9 - 7.0F) / 8.0F) * (1.0F - ease((var9 - 31.0F) / 7.0F))
            : (var23 ? ease(var9 / 4.0F) * (1.0F - ease((var9 - (float)Finale.end(var22 ? 1 : (var20 ? 3 : 2))) / 7.0F)) : 0.0F);
        float var28 = restWeight(var8, var9);
        float var29 = var14 != null && var14.isSprinting() ? ease(var15) * var28 : 0.0F;
        float var30 = var14 == null ? 0.0F : var14.walkAnimation.position(var7) * 0.6662F;
        float var31 = Mth.sin(var30);
        float var32 = Mth.cos(var30);
        float var33 = mix(var19 ? 0.46F : 0.17F, 1.0F, var28);
        FirstPerson.Guide var34 = guide(var7, var33);

        for (int var35 = 0; var35 < (var20 ? 4 : 2); var35++) {
            boolean var36 = (var35 & 1) == 1;
            boolean var37 = var35 >= 2;
            int var38 = var36 ? 1 : -1;
            String var39 = var37 ? (var36 ? "extraLeft" : "extraRight") : (var36 ? "left" : "right");
            GeoBone var40 = bone(var11, var39 + "Forearm");
            GeoBone var41 = bone(var11, var39 + "Saw");
            GeoBone var42 = bone(var11, var39 + "SawA");
            GeoBone var43 = bone(var11, var39 + "SawB");
            if (var40 != null && var41 != null) {
                FirstPerson.Frame var44 = new FirstPerson.Frame(var40);
                FirstPerson.Frame var45 = new FirstPerson.Frame(var41);
                FirstPerson.Frame var46 = var42 == null ? null : new FirstPerson.Frame(var42);
                FirstPerson.Frame var47 = var43 == null ? null : new FirstPerson.Frame(var43);
                float var48 = var37 ? 1.67F : 0.0F;
                float var49 = 0.314F - 0.628F * ((var10 * (var20 ? 0.56F : 0.47F) + (var36 ? 0.0F : 0.37F) + (var37 ? 0.23F : 0.0F)) % 1.0F);
                float var50 = var22
                    ? 0.0F
                    : (
                        var17
                            ? ease((var9 - (float)(var36 ? 35 : 39)) / 2.0F)
                            : (var18 ? 1.0F - ease((var9 - (float)(var36 ? 4 : 2)) / (float)(var36 ? 4 : 3)) : 1.0F)
                    );
                float var51 = var37 && var21 ? ease((var9 - (var36 ? 20.0F : 20.7F)) / 3.4F) : 1.0F;
                if (!(var51 < 0.001F)) {
                    float var52 = var50
                        * Mth.sin(var10 * 2.55F + (float)var38 * 1.1F + var48)
                        * ((double)var33 > 0.8 ? 0.0021F : 0.0039F)
                        * (1.0F + 0.69F * var27);
                    float var53 = var33 * (0.008F * Mth.sin(var10 * 0.105F + var48) + var15 * 0.019F * Mth.sin(var16 + var48));
                    float var54 = var33
                        * (0.009F * Mth.sin(var10 * 0.164F + (float)var38 * 0.46F + var48) + var15 * 0.014F * Mth.sin(var16 * 2.0F + 0.5F + var48));
                    float var55 = var24 ? (float)var38 * (1.0F - ease((var9 - 2.4F) / 2.6F)) : (var25 ? (float)var38 * ease(var9 / 3.0F) : 0.0F);
                    if (var21) {
                        var55 *= 1.0F - ease((var9 - 17.0F) / 4.0F);
                    }

                    FirstPerson.Key var56 = var23
                        ? closing(var22 ? 1 : (var20 ? 3 : 2), var9, var36, var37)
                        : (var37 ? lower(var8, var9, var36) : motion(var8, var9, var36));
                    float var57 = var37 ? 0.0F : var26 * mix(var19 ? 0.37F : 0.46F, 1.0F, var28);
                    float var58 = (float)var38 * (var37 ? -0.65F : 1.0F) * var31 * var29;
                    float var59 = (float)var38 * (var37 ? -0.65F : 1.0F) * var32 * var29;
                    float var60 = (float)var38 * (var56.lateral + 0.061F * var57 + 0.022F * var29 - 0.045F * var58 - 0.018F * var34.crouch)
                        + var53
                        - 0.023F * var34.turn;
                    float var61 = -var56.down
                        + 0.037F * var57
                        + var54
                        + var52
                        + 0.009F * var55
                        + 0.026F * var58
                        + 0.012F * var59
                        + 0.022F * var34.pitch
                        - 0.027F * var34.jump
                        + 0.022F * var34.crouch;
                    float var62 = -var56.depth
                        - 0.036F * var55
                        + var33 * var15 * (float)var38 * 0.018F * Mth.cos(var16)
                        - 0.052F * var58
                        + 0.011F * var59
                        - 0.019F * var34.crouch
                        + 0.012F * var34.jump;
                    float var63 = var56.inward - 5.0F * var57 + var29 * 6.0F + 5.0F * var58 + (float)(var38 * 3) * var34.turn;
                    float var64 = var56.lift + 7.0F * var57 + 94.0F * var54 + 3.0F * var58 - 2.7F * var59 + 1.9F * var34.pitch - 3.0F * var34.jump;
                    Quaternionf var65 = new Quaternionf()
                        .rotationYXZ((float)var38 * var63 * (float) (Math.PI / 180.0), (90.0F + var64) * (float) (Math.PI / 180.0), 0.0F);
                    var65.rotateY(
                        ((float)var38 * (var56.roll - 18.0F * var29 - 6.0F * var59 + 5.0F * var34.jump) + 6.0F * var34.turn) * (float) (Math.PI / 180.0)
                    );
                    var4.pushPose();

                    try {
                        var4.translate(var60, var61, var62);
                        var4.mulPose(var65);
                        float var66 = (var37 ? 0.794F : (var20 ? 0.836F : 0.87F)) * var51;
                        var4.scale(var66, var66, var66);
                        var4.translate(-var40.getPivotX() / 16.0F, -var40.getPivotY() / 16.0F, -var40.getPivotZ() / 16.0F);
                        neutral(var40);
                        neutral(var41);
                        if (var22) {
                            var41.updateScale(0.0F, 0.0F, 0.0F);
                        } else {
                            var41.updateScale(1.0F, var50, 1.0F);
                        }

                        if (var46 != null) {
                            neutral(var42);
                            var42.setPosY(var49);
                        }

                        if (var47 != null) {
                            neutral(var43);
                            var43.setPosY(-var49);
                        }

                        var1.renderRecursively(var4, var0, var40, var12, var5, var13, true, var7, var6, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
                    } finally {
                        var44.restore();
                        var45.restore();
                        if (var46 != null) {
                            var46.restore();
                        }

                        if (var47 != null) {
                            var47.restore();
                        }

                        var4.popPose();
                    }

                    if (!var37 && var36 && var17 && var9 >= 9.5F && var9 < 23.5F) {
                        Vector3f var70 = var65.transform(new Vector3f(-0.007F, -0.279F, 0.01F)).add(var60, var61, var62);
                        float var67 = ease((var9 - 9.5F) / 1.5F) * (1.0F - ease((var9 - 19.0F) / 4.5F));
                        var70.lerp(new Vector3f(0.005F, -0.256F, -0.155F), 1.0F - var67);
                        pull(var0, var1, var11, var4, var12, var5, var13, var7, var6, var70);
                    }
                }
            }
        }
    }

    private static void pull(
        Rig var0,
        GeoObjectRenderer<Rig> var1,
        BakedGeoModel var2,
        PoseStack var3,
        RenderType var4,
        MultiBufferSource var5,
        VertexConsumer var6,
        float var7,
        int var8,
        Vector3f var9
    ) {
        GeoBone var10 = bone(var2, "cord");
        GeoBone var11 = bone(var2, "cordLine");
        if (var10 != null && var11 != null) {
            FirstPerson.Frame var12 = new FirstPerson.Frame(var10);
            FirstPerson.Frame var13 = new FirstPerson.Frame(var11);
            Vector3f var14 = new Vector3f(var9).sub(0.005F, -0.256F, -0.155F);
            float var15 = var14.length();
            if (!(var15 < 0.02F)) {
                var3.pushPose();

                try {
                    neutral(var10);
                    neutral(var11);
                    var3.translate(0.005F, -0.256F, -0.155F);
                    var3.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, -1.0F), var14.normalize()));
                    var3.scale(1.15F, 1.15F, var15 * 16.0F);
                    var3.translate(-var11.getPivotX() / 16.0F, -var11.getPivotY() / 16.0F, -var11.getPivotZ() / 16.0F);
                    var1.renderRecursively(var3, var0, var11, var4, var5, var6, true, var7, var8, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
                    var3.popPose();
                    var3.pushPose();
                    var3.translate(var9.x(), var9.y() + 0.012F, var9.z());
                    var3.mulPose(Axis.ZP.rotationDegrees(12.0F));
                    var3.scale(1.9F, 1.9F, 1.8F);
                    var3.translate(-var10.getPivotX() / 16.0F, -var10.getPivotY() / 16.0F, -var10.getPivotZ() / 16.0F);
                    var1.renderRecursively(var3, var0, var10, var4, var5, var6, true, var7, var8, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
                } finally {
                    var3.popPose();
                    var12.restore();
                    var13.restore();
                }
            }
        }
    }

    private static GeoBone bone(BakedGeoModel var0, String var1) {
        return (GeoBone)var0.getBone(var1).orElse(null);
    }

    private static void neutral(GeoBone var0) {
        var0.updatePosition(0.0F, 0.0F, 0.0F);
        var0.updateScale(1.0F, 1.0F, 1.0F);
        var0.updateRotation(0.0F, 0.0F, 0.0F);
    }

    private static record Frame(GeoBone bone, float x, float y, float z, float rx, float ry, float rz, float sx, float sy, float sz) {
        Frame(GeoBone var1) {
            this(
                var1,
                var1.getPosX(),
                var1.getPosY(),
                var1.getPosZ(),
                var1.getRotX(),
                var1.getRotY(),
                var1.getRotZ(),
                var1.getScaleX(),
                var1.getScaleY(),
                var1.getScaleZ()
            );
        }

        void restore() {
            this.bone.updatePosition(this.x, this.y, this.z);
            this.bone.updateRotation(this.rx, this.ry, this.rz);
            this.bone.updateScale(this.sx, this.sy, this.sz);
        }
    }

    static record Guide(float turn, float pitch, float jump, float crouch) {
    }

    private static record Key(float tick, float lateral, float down, float depth, float inward, float lift, float roll) {
    }
}
