package dev.vectorcontrols;

import org.joml.Vector3d;

/** Pure steering math; coordinates follow Propulsion 2.1's west/east/down/up mapping. */
public final class Steering {
    private Steering() {}
    public static double coordinate(int positive, int negative) {
        return Math.clamp((positive - negative) / 15.0, -1, 1);
    }
    public static Vector3d controls(int left,int right,int down,int up,boolean inverted,double angle) {
        double sign=inverted?-1:1;
        return direction(sign*coordinate(left,right),sign*coordinate(down,up),angle);
    }
    public static Vector3d direction(double x, double y, double angle) {
        double radians = Math.toRadians(angle);
        return new Vector3d(x * Math.sin(radians), y * Math.sin(radians), Math.cos(radians)).normalize();
    }
    public static Vector3d advance(Vector3d current, Vector3d target, double degreesPerSecond, double seconds) {
        double angle = current.angle(target);
        double step = Math.toRadians(degreesPerSecond) * Math.max(0, seconds);
        if (angle <= step || angle < 1e-8) return new Vector3d(target);
        if (step == 0) return new Vector3d(current);
        Vector3d tangent = new Vector3d(target).fma(-current.dot(target), current).normalize();
        return new Vector3d(current).mul(Math.cos(step)).fma(Math.sin(step), tangent).normalize();
    }
    public static Vector3d right(Vector3d forward) {
        Vector3d right = new Vector3d(forward).cross(0, 1, 0);
        return right.lengthSquared() < 1e-8 ? new Vector3d(1, 0, 0) : right.normalize();
    }
    public static Vector3d local(Vector3d steering, Vector3d forward) {
        Vector3d right = right(forward);
        Vector3d up = new Vector3d(right).cross(forward).normalize();
        return new Vector3d(forward).mul(steering.z).fma(-steering.x, right).fma(-steering.y, up).normalize();
    }
}

