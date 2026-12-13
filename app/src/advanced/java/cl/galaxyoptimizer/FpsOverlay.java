package cl.galaxyoptimizer;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;
import java.util.TreeSet;

/** User-initiated, bounded overlay. No capture, accessibility service or boot receiver. */
public final class FpsOverlay extends Service {
    private static final String CHANNEL="pulse_fps",STOP="cl.galaxyoptimizer.STOP_FPS";
    private static volatile boolean active;
    private volatile boolean stopped;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private LinearLayout box;
    private TextView reading;
    private Thread worker;
    private boolean receiverRegistered;
    private final BroadcastReceiver screenOff=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){if(Intent.ACTION_SCREEN_OFF.equals(i.getAction()))stopSelf();}
    };
    static boolean running(){return active;}
    static boolean start(Context context,String pkg){
        if(active||!Settings.canDrawOverlays(context)||!AdvancedClient.granted())return false;
        Intent i=new Intent(context,FpsOverlay.class).putExtra("pkg",pkg);
        active=true;
        try{
            if(Build.VERSION.SDK_INT>=26)context.startForegroundService(i);else context.startService(i);
            return true;
        }catch(Exception e){active=false;return false;}
    }
    static void stop(Context context){context.stopService(new Intent(context,FpsOverlay.class));}
    @Override public IBinder onBind(Intent i){return null;}
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent!=null&&STOP.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        if(worker!=null)return START_NOT_STICKY;
        active=true;
        try{
            startForeground(918,notification());
            String pkg=intent==null?null:intent.getStringExtra("pkg");
            if(pkg==null||!Settings.canDrawOverlays(this)||!AdvancedClient.granted()){stopSelf();return START_NOT_STICKY;}
            wm=(WindowManager)getSystemService(WINDOW_SERVICE);
            createOverlay();
            IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);
            if(Build.VERSION.SDK_INT>=33)registerReceiver(screenOff,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screenOff,filter);
            receiverRegistered=true;
            worker=new Thread(()->sample(pkg),"Pulse-FPS");
            worker.start();
        }catch(Exception e){stopSelf();}
        return START_NOT_STICKY;
    }
    private Notification notification(){
        Notification.Builder b;
        if(Build.VERSION.SDK_INT>=26){
            NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Pulse FPS Monitor",NotificationManager.IMPORTANCE_LOW));
            b=new Notification.Builder(this,CHANNEL);
        }else b=new Notification.Builder(this);
        PendingIntent end=PendingIntent.getService(this,919,new Intent(this,FpsOverlay.class).setAction(STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent open=PendingIntent.getActivity(this,920,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        return b.setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle("Pulse FPS Monitor").setContentText("FPS overlay active · tap × to stop").setContentIntent(open).setOngoing(true).addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop",end).build();
    }
    @SuppressWarnings("deprecation")
    private void createOverlay(){
        box=new LinearLayout(this);box.setOrientation(LinearLayout.HORIZONTAL);box.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xe6222934);bg.setCornerRadius(dp(9));box.setBackground(bg);
        box.setPadding(dp(9),dp(3),dp(3),dp(3));
        reading=new TextView(this);reading.setText("— FPS");reading.setTextColor(0xffa5f3d5);reading.setTextSize(14);reading.setTypeface(android.graphics.Typeface.MONOSPACE,android.graphics.Typeface.BOLD);reading.setMinWidth(dp(65));
        box.addView(reading,new LinearLayout.LayoutParams(-2,dp(32)));
        reading.setGravity(Gravity.CENTER_VERTICAL);
        TextView close=new TextView(this);close.setText("×");close.setTextColor(Color.WHITE);close.setTextSize(20);close.setGravity(Gravity.CENTER);close.setContentDescription("Stop FPS overlay");box.addView(close,new LinearLayout.LayoutParams(dp(32),dp(32)));close.setOnClickListener(v->stopSelf());
        final WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-2,-2,Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.LEFT;lp.x=dp(12);lp.y=dp(48);
        reading.setOnTouchListener(new android.view.View.OnTouchListener(){
            float x,y;int startX,startY;
            @Override public boolean onTouch(android.view.View v,MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();startX=lp.x;startY=lp.y;return true;}
                if(e.getAction()==MotionEvent.ACTION_MOVE){
                    android.util.DisplayMetrics m=new android.util.DisplayMetrics();wm.getDefaultDisplay().getMetrics(m);
                    lp.x=Math.max(0,Math.min(Math.max(0,m.widthPixels-box.getWidth()),startX+(int)(e.getRawX()-x)));
                    lp.y=Math.max(0,Math.min(Math.max(0,m.heightPixels-box.getHeight()),startY+(int)(e.getRawY()-y)));
                    try{wm.updateViewLayout(box,lp);}catch(Exception ignored){}
                    return true;
                }
                if(e.getAction()==MotionEvent.ACTION_UP){v.performClick();return true;}
                return true;
            }
        });
        wm.addView(box,lp);
    }
    private void showValue(String value){ui.post(()->{if(!stopped&&reading!=null&&!value.contentEquals(reading.getText()))reading.setText(value);});}
    private String chooseLayer(String raw){
        ArrayList<String> surfaces=new ArrayList<>(),other=new ArrayList<>(),blast=new ArrayList<>();
        for(String s:raw.split("\\r?\\n")){if(s.isEmpty())continue;if(s.contains("SurfaceView")){surfaces.add(s);if(s.contains("BLAST"))blast.add(s);}else other.add(s);}
        if(blast.size()==1)return blast.get(0);
        if(surfaces.size()==1)return surfaces.get(0);
        if(surfaces.isEmpty()&&other.size()==1)return other.get(0);
        return null;
    }
    private void sample(String pkg){
        try{
            AdvancedClient.fpsSession(this,service->{
                long deadline=SystemClock.elapsedRealtime()+30*60*1000L, lastDiscovery=0;
                String layer=null;TreeSet<Long> previous=new TreeSet<>();
                while(!stopped&&SystemClock.elapsedRealtime()<deadline){
                    if(!Settings.canDrawOverlays(this)||!AdvancedClient.granted())break;
                    long tick=SystemClock.elapsedRealtime();
                    try{
                        if(layer==null||tick-lastDiscovery>=5000){
                            String chosen=chooseLayer(AdvancedClient.checked(service,"layers",pkg,""));
                            lastDiscovery=tick;if(chosen==null||!chosen.equals(layer))previous.clear();layer=chosen;
                        }
                        if(layer==null){showValue("— FPS");}
                        else{
                            String raw=AdvancedClient.checked(service,"liveFrames",pkg,layer);
                            TreeSet<Long> current=new TreeSet<>();
                            for(String line:raw.split("\\r?\\n"))try{long t=Long.parseLong(line.trim());if(t>0&&t<Long.MAX_VALUE)current.add(t);}catch(NumberFormatException ignored){}
                            long now=System.nanoTime();
                            if(current.size()<2||now-current.last()>2000000000L||current.last()>now+100000000L){showValue("— FPS");previous.clear();}
                            else{
                                // Use a recent interval wholly covered by timestamps. Reject buffer gaps.
                                long last=current.last();
                                TreeSet<Long> merged=new TreeSet<>(current);
                                boolean overlap=!previous.isEmpty()&&current.first()<=previous.last()&&current.contains(previous.last());
                                if(overlap)merged.addAll(previous);
                                long cutoff=last-1000000000L;
                                Long first=merged.ceiling(cutoff);
                                if(first!=null&&last-first>=500000000L){
                                    int n=merged.tailSet(first,true).size();
                                    double fps=(n-1)*1000000000.0/(last-first);
                                    showValue(fps>0&&fps<=300?String.format(Locale.US,"%.0f FPS",fps):"— FPS");
                                }else showValue("— FPS");
                                previous=new TreeSet<>(merged.tailSet(cutoff,true));
                            }
                        }
                    }catch(Exception e){layer=null;previous.clear();showValue("— FPS");}
                    Thread.sleep(Math.max(100,850-(SystemClock.elapsedRealtime()-tick)));
                }
                return "";
            });
        }catch(Exception e){showValue("— FPS");}
        finally{ui.post(()->{if(!stopped)stopSelf();});}
    }
    @Override public void onDestroy(){
        stopped=true;active=false;
        if(worker!=null)worker.interrupt();
        ui.removeCallbacksAndMessages(null);
        if(receiverRegistered)try{unregisterReceiver(screenOff);}catch(Exception ignored){}
        if(wm!=null&&box!=null)try{wm.removeView(box);}catch(Exception ignored){}
        stopForeground(true);
        super.onDestroy();
    }
}
