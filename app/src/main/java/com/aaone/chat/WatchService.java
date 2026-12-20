package com.aaone.chat;
import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import org.json.*;

public class WatchService extends Service {
    Handler handler=new Handler(); Api api; long statusSentAt=0; final java.util.concurrent.atomic.AtomicBoolean polling=new java.util.concurrent.atomic.AtomicBoolean(false);
    @Override public void onCreate(){super.onCreate();api=new Api(this);NotificationManager n=getSystemService(NotificationManager.class);n.createNotificationChannel(new NotificationChannel("watch","메신저 연결",NotificationManager.IMPORTANCE_LOW));n.createNotificationChannel(new NotificationChannel("messages","새 메시지",NotificationManager.IMPORTANCE_HIGH));startForeground(1,new Notification.Builder(this,"watch").setSmallIcon(android.R.drawable.stat_notify_chat).setContentTitle("메신저 연결 중").setContentText("새 메시지를 확인하고 있어요").build());handler.post(poll);}
    void notifyMessage(String title,String body,int id){Intent intent=new Intent(this,MainActivity.class);PendingIntent pi=PendingIntent.getActivity(this,0,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);getSystemService(NotificationManager.class).notify(id,new Notification.Builder(this,"messages").setSmallIcon(android.R.drawable.stat_notify_chat).setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setContentIntent(pi).setAutoCancel(true).build());}
    boolean accessibilityEnabled(){String s=Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);if(s==null)return false;for(String part:s.split(":")){ComponentName cn=ComponentName.unflattenFromString(part);if(cn!=null&&cn.getPackageName().equals(getPackageName())&&cn.getClassName().equals(TouchService.class.getName()))return true;}return false;}
    final Runnable poll=new Runnable(){public void run(){if(polling.compareAndSet(false,true))new Thread(()->{try{JSONArray rows=api.messages();android.content.SharedPreferences p=getSharedPreferences("watch",0);long last=p.getLong("last",0),max=last;for(int i=rows.length()-1;i>=0;i--){JSONObject m=rows.getJSONObject(i);long id=m.getLong("id");max=Math.max(max,id);if(id<=last||(!m.optString("recipient").equals(api.uid())&&!(m.optString("recipient").equals(MainActivity.GROUP)&&!m.optString("sender").equals(api.uid()))))continue;if(m.optBoolean("delayed")){synchronized(WatchService.class){JSONArray q;try{q=new JSONArray(p.getString("queue","[]"));}catch(Exception e){q=new JSONArray();}q.put(m);p.edit().putString("queue",q.toString()).apply();}notifyMessage("새 메시지 도착", "폰을 사용하면 메시지가 표시돼요",(int)(id%100000)+100);}else notifyMessage("새 메시지",m.optString("body").startsWith("photo:")?"사진을 보냈어요":m.optString("body"),(int)(id%100000)+100);}
 p.edit().putLong("last",max).apply();
 JSONObject receipt=null;
 synchronized(WatchService.class){JSONArray pending=new JSONArray(p.getString("receipts","[]"));if(pending.length()>0)receipt=pending.getJSONObject(0);}
 if(receipt!=null){
   api.send(receipt.getString("sender"),"상대방이 폰을 사용해서 예약 메시지가 표시됐어요.",false);
   synchronized(WatchService.class){JSONArray pending=new JSONArray(p.getString("receipts","[]"));JSONArray remaining=new JSONArray();for(int i=1;i<pending.length();i++)remaining.put(pending.get(i));p.edit().putString("receipts",remaining.toString()).apply();}
 }
 boolean enabled=accessibilityEnabled();boolean share=p.getBoolean("share_current_app",false);long now=System.currentTimeMillis();if(share&&now-statusSentAt>7000){PowerManager power=getSystemService(PowerManager.class);KeyguardManager guard=getSystemService(KeyguardManager.class);String label=(enabled&&power.isInteractive()&&!guard.isKeyguardLocked())?p.getString("current_app",""):"";try{api.setAppStatus(label);statusSentAt=now;}catch(Exception e){android.util.Log.w("Messenger","Status update failed",e);}}boolean wasEnabled=p.getBoolean("access_enabled",false);if(!enabled&&(wasEnabled||!p.getString("queue","[]").equals("[]")))notifyMessage("접근성 권한이 꺼져 있어요","폰 키면 전달 메시지를 표시하려면 접근성을 켜 주세요.",42);p.edit().putBoolean("access_enabled",enabled).apply();
 }catch(Exception e){android.util.Log.w("Messenger","Message check failed",e);} finally{polling.set(false);} });handler.removeCallbacks(this);handler.postDelayed(this,1500);}};
    @Override public int onStartCommand(Intent i,int flags,int id){handler.removeCallbacks(poll);handler.post(poll);return START_STICKY;}
    @Override public void onDestroy(){handler.removeCallbacks(poll);super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
