package cl.galaxyoptimizer;

import android.content.Context;
import android.os.Binder;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Shizuku v13 user service. No arbitrary shell, exported service or persistent daemon. */
public final class AdvancedService extends IAdvancedService.Stub {
    private final int ownerUid;
    private static final Set<String> KEYS = new HashSet<>(Arrays.asList(
        "window_animation_scale","transition_animation_scale","animator_duration_scale"));
    private final Handler idle=new Handler(Looper.getMainLooper());
    private final Runnable exit=()->System.exit(0);
    public AdvancedService(Context context) {
        ownerUid=context.getApplicationInfo().uid;
        idle.postDelayed(exit,60000);
    }
    // Older servers cannot supply the caller identity. Fail closed.
    public AdvancedService() { ownerUid=-1;idle.postDelayed(exit,60000); }
    @Override public void destroy(){System.exit(0);}
    private String run(String... args) throws Exception {
        java.lang.Process proc=new ProcessBuilder(args).redirectErrorStream(true).start();
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        Thread reader=new Thread(()->{try(InputStream in=proc.getInputStream()){
            byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()<262144)out.write(buf,0,n);}
        }catch(Exception ignored){}});
        reader.setDaemon(true);reader.start();
        try {
            long until=SystemClock.elapsedRealtime()+8000;
            while(SystemClock.elapsedRealtime()<until){
                try{int code=proc.exitValue();reader.join(1500);String result=out.toString("UTF-8").trim();
                    if(code!=0)throw new IllegalStateException("Command failed: "+code+" "+result);
                    return result;
                }catch(IllegalThreadStateException running){Thread.sleep(50);}
            }
            throw new IllegalStateException("Command timed out");
        }finally{proc.destroy();}
    }
    private void ownerUser() throws Exception {
        if(!"0".equals(run("/system/bin/am","get-current-user")))throw new SecurityException("Only primary user supported");
    }
    private void userPackage(String pkg) throws Exception {
        if(pkg==null||!pkg.matches("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+")||pkg.equals("cl.galaxyoptimizer")||pkg.equals("moe.shizuku.privileged.api"))throw new SecurityException("Invalid target");
        String list=run("/system/bin/pm","list","packages","-3","--user","0",pkg);
        if(!Arrays.asList(list.split("\\r?\\n")).contains("package:"+pkg))throw new SecurityException("Not a third-party app");
    }
    @Override public synchronized String execute(String action,String key,String value){
        if(ownerUid<0||ownerUid/100000!=0||Binder.getCallingUid()!=ownerUid)throw new SecurityException("Unauthorized caller");
        idle.removeCallbacks(exit);
        try{
            ownerUser();
            switch(action){
                case "readAnimation":
                    if(!KEYS.contains(key))throw new SecurityException("Unknown key");
                    return "OK\n"+run("/system/bin/settings","get","global",key);
                case "writeAnimation":
                    if(!KEYS.contains(key)||value==null||!value.matches("null|[0-9]{1,2}(?:\\.[0-9]{1,6})?"))throw new SecurityException("Invalid animation setting");
                    if(value.equals("null"))run("/system/bin/settings","delete","global",key);
                    else run("/system/bin/settings","put","global",key,value);
                    return "OK\n"+run("/system/bin/settings","get","global",key);
                case "stop":
                    userPackage(key);run("/system/bin/am","force-stop","--user","0",key);
                    return "OK\nForce-stop command completed";
                case "gameRead":
                    userPackage(key);return "OK\n"+run("/system/bin/cmd","game","list-modes",key);
                case "gameWrite":
                    userPackage(key);
                    if(!Arrays.asList("standard","performance","battery").contains(value))throw new SecurityException("Invalid game mode");
                    run("/system/bin/cmd","game","mode","--user","0",value,key);
                    return "OK\n"+run("/system/bin/cmd","game","list-modes",key);
                default:throw new SecurityException("Unsupported action");
            }
        }catch(Exception e){return "ERR\n"+e.getClass().getSimpleName()+": "+e.getMessage();}
        finally{idle.postDelayed(exit,60000);}
    }
}
