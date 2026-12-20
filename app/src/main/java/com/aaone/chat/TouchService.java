package com.aaone.chat;
import android.accessibilityservice.AccessibilityService;
import android.app.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.TextView;
import org.json.*;

public class TouchService extends AccessibilityService {
    private boolean showing;
    @Override public void onAccessibilityEvent(AccessibilityEvent e){
        if(e.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && e.getPackageName()!=null && getSharedPreferences("watch",0).getBoolean("share_current_app",false)){
          String pkg=e.getPackageName().toString();try{android.content.pm.PackageManager pm=getPackageManager();String label=pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();if(label.length()>80)label=label.substring(0,80);getSharedPreferences("watch",0).edit().putString("current_app",label).apply();}catch(Exception ignored){}
        }
        if(showing)return;PowerManager power=getSystemService(PowerManager.class);KeyguardManager keyguard=getSystemService(KeyguardManager.class);if(!power.isInteractive()||keyguard.isKeyguardLocked())return;
       synchronized(WatchService.class){android.content.SharedPreferences p=getSharedPreferences("watch",0);try{JSONArray q=new JSONArray(p.getString("queue","[]"));if(q.length()==0)return;JSONObject item=q.optJSONObject(0);String text=item!=null?item.optString("body"):q.getString(0);JSONArray rest=new JSONArray();for(int i=1;i<q.length();i++)rest.put(q.get(i));showing=true;TextView view=new TextView(this);view.setText(text);view.setTextSize(26);view.setTextColor(Color.WHITE);view.setBackgroundColor(0xee242532);view.setGravity(Gravity.CENTER);view.setPadding(40,40,40,40);WindowManager wm=getSystemService(WindowManager.class);WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);wm.addView(view,lp);JSONArray receipts=new JSONArray(p.getString("receipts","[]"));if(item!=null && !item.optString("sender").isEmpty())receipts.put(new JSONObject().put("sender",item.getString("sender")).put("message_id",item.getLong("id")));java.util.Set<String> shown=new java.util.HashSet<>(p.getStringSet("shown",new java.util.HashSet<>()));if(item!=null)shown.add(item.optString("id"));p.edit().putString("queue",rest.toString()).putString("receipts",receipts.toString()).putStringSet("shown",shown).apply();new Handler(getMainLooper()).postDelayed(()->{try{wm.removeView(view);}catch(Exception ignored){}showing=false;},2000);}catch(Exception ex){showing=false;}}
    }
    @Override public void onInterrupt(){}
}
