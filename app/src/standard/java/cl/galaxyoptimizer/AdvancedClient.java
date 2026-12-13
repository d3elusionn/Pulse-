package cl.galaxyoptimizer;

import android.content.Context;

/** No Shizuku dependency or privileged implementation in Standard. */
final class AdvancedClient {
    static boolean supported(){return false;}
    static boolean available(){return false;}
    static boolean granted(){return false;}
    static void requestPermission(int requestCode){throw new UnsupportedOperationException("Standard edition");}
    interface Work {String run(IAdvancedService service)throws Exception;}
    static String session(Context context,Work work)throws Exception{throw new UnsupportedOperationException("Standard edition");}
    static String checked(IAdvancedService service,String action,String key,String value)throws Exception{throw new UnsupportedOperationException("Standard edition");}
}
