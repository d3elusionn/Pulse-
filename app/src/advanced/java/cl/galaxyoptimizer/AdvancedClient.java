package cl.galaxyoptimizer;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import rikka.shizuku.Shizuku;

/** A fresh non-daemon connection for each explicit user operation. */
final class AdvancedClient {
    static boolean supported(){return true;}
    static void requestPermission(int requestCode){Shizuku.requestPermission(requestCode);}
    static boolean available(){
        try{return Shizuku.pingBinder()&&!Shizuku.isPreV11()&&Shizuku.getVersion()>=13;}catch(Exception e){return false;}
    }
    static boolean granted(){try{return available()&&Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED;}catch(Exception e){return false;}}
    interface Work {String run(IAdvancedService service)throws Exception;}
    static String session(Context context,Work work)throws Exception{return sessionTagged(context,work,"pulse_advanced");}
    static String fpsSession(Context context,Work work)throws Exception{return sessionTagged(context,work,"pulse_fps");}
    private static String sessionTagged(Context context,Work work,String tag)throws Exception{
        if(!granted())throw new IllegalStateException("Shizuku v13+ authorization required");
        Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(new ComponentName(context,AdvancedService.class))
            .daemon(false).processNameSuffix(tag).tag(tag).version(26);
        CountDownLatch ready=new CountDownLatch(1);
        final IAdvancedService[] holder={null};
        ServiceConnection conn=new ServiceConnection(){
            @Override public void onServiceConnected(ComponentName name,IBinder binder){holder[0]=IAdvancedService.Stub.asInterface(binder);ready.countDown();}
            @Override public void onServiceDisconnected(ComponentName name){ready.countDown();}
        };
        try{
            Shizuku.bindUserService(args,conn);
            if(!ready.await(12,TimeUnit.SECONDS)||holder[0]==null)throw new IllegalStateException("Connection unavailable");
            return work.run(holder[0]);
        }finally{try{Shizuku.unbindUserService(args,conn,true);}catch(Exception ignored){}}
    }
    static String checked(IAdvancedService service,String action,String key,String value)throws Exception{
        String response=service.execute(action,key,value);
        if(response==null||!response.startsWith("OK\n"))throw new IllegalStateException(response==null?"No response":response);
        return response.substring(3).trim();
    }
}
