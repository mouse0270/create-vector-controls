package dev.vectorcontrols.tests;

import dev.vectorcontrols.Steering;

import java.net.URLClassLoader;
import java.nio.file.Path;
import org.joml.Vector3d;

public final class SteeringTest {
    private static int checks;
    private static void check(boolean value,String message) {checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args) throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Pass the pinned Propulsion reference JAR; use gradlew steeringTest");
        Path propulsion=Path.of(args[0]).toAbsolutePath();
        try(URLClassLoader loader=new URLClassLoader(new java.net.URL[]{propulsion.toUri().toURL()},SteeringTest.class.getClassLoader())) {
            Class<?> reference=loader.loadClass("dev.propulsionteam.propulsionsimulated.content.thruster.vector_thruster.VectorThrusterControlMath");
            var direction=reference.getMethod("direction",float.class,float.class,double.class);
            for(int west=0;west<=15;west++)for(int east=0;east<=15;east++)for(int down=0;down<=15;down++)for(int up=0;up<=15;up++) {
                double x=Steering.coordinate(west,east),y=Steering.coordinate(down,up);
                Vector3d actual=Steering.direction(x,y,30);
                Vector3d expected=(Vector3d)direction.invoke(null,(float)x,(float)y,30.0);
                check(actual.distance(expected)<1e-7,"Propulsion input mapping differs");
                check(Steering.controls(west,east,down,up,false,30).distance(actual)<1e-10,"Normal controls changed");
                Vector3d inverted=Steering.controls(west,east,down,up,true,30);
                check(inverted.distance(new Vector3d(-actual.x,-actual.y,actual.z))<1e-10,"Inversion must swap both axes and preserve forward thrust");
            }
        }
        Vector3d neutral=new Vector3d(0,0,1);
        for(Vector3d forward:new Vector3d[]{new Vector3d(1,0,0),new Vector3d(-1,0,0),new Vector3d(0,1,0),new Vector3d(0,-1,0),new Vector3d(0,0,1),new Vector3d(0,0,-1)}) {
            check(Steering.local(neutral,forward).distance(forward)<1e-10,"Neutral orientation");
            for(double x:new double[]{-1,0,1})for(double y:new double[]{-1,0,1}) {
                Vector3d d=Steering.local(Steering.direction(x,y,30),forward);
                check(d.isFinite()&&Math.abs(d.length()-1)<1e-10,"Normalized direction for vertical/horizontal mounting");
                check(Math.abs(d.angle(forward)-Steering.direction(x,y,30).angle(neutral))<1e-7,"Mount-independent angle");
            }
        }
        Vector3d target=Steering.direction(1,1,30),current=new Vector3d(neutral);
        for(int i=0;i<60;i++) {
            Vector3d next=Steering.advance(current,target,120,1.0/60);
            check(current.angle(next)<=Math.toRadians(2)+1e-7,"Slew rate exceeded");
            check(next.angle(target)<=current.angle(target)+1e-7,"Movement away from target");current=next;
        }
        check(current.distance(target)<1e-8,"Reaches requested diagonal");
        for(int i=0;i<60;i++)current=Steering.advance(current,neutral,120,1.0/60);
        check(current.distance(neutral)<1e-8,"Signal loss returns to center");
        check(Steering.direction(1,1,0).distance(neutral)<1e-8,"Zero-angle config");
        check(Steering.coordinate(15,15)==0,"Opposing signals cancel");
        System.out.println("STEERING_TESTS_PASSED: "+checks+" checks, including every 0-15 four-channel input against pinned Propulsion 2.1.");
    }
}


