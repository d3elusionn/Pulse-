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
    private String run(String... args) throws Exception {return runFor(8000,args);}
    private String runFor(long timeout,String... args) throws Exception {
        java.lang.Process proc=new ProcessBuilder(args).redirectErrorStream(true).start();
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        Thread reader=new Thread(()->{try(InputStream in=proc.getInputStream()){
            byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()<262144)out.write(buf,0,n);}
        }catch(Exception ignored){}});
        reader.setDaemon(true);reader.start();
        try {
            long until=SystemClock.elapsedRealtime()+timeout;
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

    private static final Set<String> OPTIONAL_PRELOADS=new HashSet<>(Arrays.asList(
        "com.samsung.android.app.tips","com.samsung.android.voc","com.samsung.android.samsungmembers",
        "com.facebook.katana","com.netflix.mediaclient","com.microsoft.office.officehubrow",
        "com.microsoft.skydrive","com.spotify.music"));
    private void optionalPreload(String pkg)throws Exception{
        if(!OPTIONAL_PRELOADS.contains(pkg))throw new SecurityException("Not an approved optional preload");
        if(!Arrays.asList(run("/system/bin/pm","list","packages","-s","--user","0",pkg).split("\\r?\\n")).contains("package:"+pkg))throw new SecurityException("Not an installed system preload");
    }
    private String packageState(String pkg)throws Exception{
        String out=run("/system/bin/dumpsys","package",pkg);
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?m)^\\s*User 0:.*?\\benabled=([0-4])\\b").matcher(out);
        if(!m.find())throw new IllegalStateException("Package state unavailable");
        return m.group(1);
    }
    private String backgroundMode(String pkg)throws Exception{
        String out=run("/system/bin/cmd","appops","get","--user","0",pkg,"RUN_ANY_IN_BACKGROUND");
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?m)^\\s*RUN_ANY_IN_BACKGROUND:\\s*(allow|ignore|deny|default|foreground)\\b").matcher(out);
        if(m.find())return m.group(1);
        if(out.trim().equals("No operations."))return "default";
        throw new IllegalStateException("Unsupported app-op output: "+out);
    }
    private String sizeState()throws Exception{
        String out=run("/system/bin/wm","size");
        java.util.regex.Matcher physical=java.util.regex.Pattern.compile("Physical size:\\s*(\\d{2,5}x\\d{2,5})").matcher(out);
        if(!physical.find())throw new IllegalStateException("Display size unavailable");
        java.util.regex.Matcher override=java.util.regex.Pattern.compile("Override size:\\s*(\\d{2,5}x\\d{2,5})").matcher(out);
        return physical.group(1)+";"+(override.find()?override.group(1):"reset");
    }
    private void validSize(String size)throws Exception{
        if("reset".equals(size))return;
        if(size==null||!size.matches("[0-9]{3,5}x[0-9]{3,5}"))throw new SecurityException("Invalid display size");
        String[] p=size.split("x");int w=Integer.parseInt(p[0]),h=Integer.parseInt(p[1]);
        if(w<480||h<480||w>8192||h>8192)throw new SecurityException("Size outside safe range");
    }
    private String cachedLayerPkg="";
    private Set<String> cachedLayers=new HashSet<>();
    private long cachedLayerTime=0;
    private String layerList(String pkg)throws Exception{
        userPackage(pkg);
        StringBuilder found=new StringBuilder();
        for(String line:run("/system/bin/dumpsys","SurfaceFlinger","--list").split("\\r?\\n")){
            if(line.length()>400||!line.contains(pkg)||!(line.contains("SurfaceView")||line.contains("BLAST")))continue;
            found.append(line).append('\n');
        }
        String result=found.toString().trim();
        cachedLayerPkg=pkg;cachedLayers=new HashSet<>(Arrays.asList(result.split("\\r?\\n")));cachedLayerTime=SystemClock.elapsedRealtime();
        return result;
    }
    private String frames(String pkg,String layer)throws Exception{
        userPackage(pkg);
        if(layer==null||layer.length()>400||!Arrays.asList(layerList(pkg).split("\\r?\\n")).contains(layer))throw new SecurityException("Layer unavailable");
        return readFrames(layer);
    }
    private String readFrames(String layer)throws Exception{
        String raw=run("/system/bin/dumpsys","SurfaceFlinger","--latency",layer);
        StringBuilder result=new StringBuilder();
        for(String line:raw.split("\\r?\\n")){
            String[] cols=line.trim().split("\\s+");if(cols.length!=3)continue;
            try{long present=Long.parseLong(cols[1]);if(present>0&&present<Long.MAX_VALUE)result.append(present).append('\n');}catch(NumberFormatException ignored){}
        }
        return result.toString().trim();
    }

    private boolean layerExpired(){return SystemClock.elapsedRealtime()-cachedLayerTime>6500;}
    @Override public synchronized String execute(String action,String key,String value){
        if(ownerUid<0||ownerUid/100000!=0||Binder.getCallingUid()!=ownerUid)throw new SecurityException("Unauthorized caller");
        idle.removeCallbacks(exit);
        try{
            if("liveFrames".equals(action)){
                if(!cachedLayerPkg.equals(key)||layerExpired()||value==null||value.isEmpty()||!cachedLayers.contains(value))throw new SecurityException("Layer discovery required");
                return "OK\n"+readFrames(value);
            }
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
                case "preloadRead":
                    optionalPreload(key);return "OK\n"+packageState(key);
                case "preloadWrite":
                    optionalPreload(key);
                    if(!Arrays.asList("0","1","3").contains(value))throw new SecurityException("Invalid enabled state");
                    run("/system/bin/pm",value.equals("0")?"default-state":value.equals("1")?"enable":"disable-user","--user","0",key);
                    return "OK\n"+packageState(key);
                case "backgroundRead":
                    userPackage(key);if(android.os.Build.VERSION.SDK_INT<28)throw new IllegalStateException("Android 9+ required");
                    return "OK\n"+backgroundMode(key);
                case "backgroundWrite":
                    userPackage(key);if(android.os.Build.VERSION.SDK_INT<28||!Arrays.asList("allow","ignore","deny","default","foreground").contains(value))throw new SecurityException("Unsupported background mode");
                    run("/system/bin/cmd","appops","set","--user","0",key,"RUN_ANY_IN_BACKGROUND",value);
                    return "OK\n"+backgroundMode(key);
                case "sizeRead":return "OK\n"+sizeState();
                case "sizeWrite":
                    validSize(value);run("/system/bin/wm","size",value);return "OK\n"+sizeState();
                case "compile":
                    userPackage(key);if(android.os.Build.VERSION.SDK_INT<26)throw new IllegalStateException("Android 8+ required");
                    String compilation=runFor(90000,"/system/bin/cmd","package","compile","-m","speed-profile",key);
                    if(!compilation.trim().equalsIgnoreCase("Success"))throw new IllegalStateException(compilation);
                    return "OK\n"+compilation;
                case "launch":
                    userPackage(key);
                    if(value==null||!value.startsWith(key+"/")||!value.matches("[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+"))throw new SecurityException("Invalid launch component");
                    return "OK\n"+runFor(30000,"/system/bin/am","start","-W","-S","--user","0","-n",value);
                case "layers":return "OK\n"+layerList(key);
                case "frames":return "OK\n"+frames(key,value);
                default:throw new SecurityException("Unsupported action");
            }
        }catch(Exception e){return "ERR\n"+e.getClass().getSimpleName()+": "+e.getMessage();}
        finally{idle.postDelayed(exit,60000);}
    }
}
