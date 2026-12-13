package cl.galaxyoptimizer;
import android.content.Context;
/** No overlay permissions or service in Standard. */
final class FpsOverlay {
    static boolean running(){return false;}
    static boolean start(Context c,String pkg){return false;}
    static void stop(Context c){}
}
