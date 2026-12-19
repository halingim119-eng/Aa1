package com.aaone.chat;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.json.*;

public class MainActivity extends Activity {
    LinearLayout root, list; TextView status, conversation; EditText name,code,message; CheckBox delayed; Api api; String peer="",peerName=""; Handler handler=new Handler(); boolean running;
    void task(Runnable r){new Thread(r).start();}
    void ui(Runnable r){runOnUiThread(r);}
    TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.rgb(38,39,50));t.setPadding(8,12,8,12);return t;}
    Button button(String s){Button b=new Button(this);b.setText(s);return b;}
    EditText input(String hint){EditText e=new EditText(this);e.setHint(hint);e.setSingleLine();return e;}
    void error(Exception e){ui(()->{status.setText("Supabase 연결 실패 또는 설정 오류: "+e.getMessage());status.setTextColor(Color.RED);});}
    void ok(String s){ui(()->{status.setText(s);status.setTextColor(Color.rgb(50,120,80));});}
    @Override public void onCreate(Bundle b){super.onCreate(b); api=new Api(this); root=new LinearLayout(this);root.setOrientation(1);root.setPadding(24,20,24,20);root.setBackgroundColor(Color.rgb(249,249,252));setContentView(root);
      root.addView(text("우리 메신저",25));status=text("이름과 친구 코드를 입력해 주세요",14);root.addView(status);name=input("내 이름");code=input("친구와 같은 코드 (8자 이상)");root.addView(name);root.addView(code);
      Button search=button("같은 코드의 친구 검색");root.addView(search); search.setOnClickListener(v->{String n=name.getText().toString().trim(),c=code.getText().toString().trim();if(n.isEmpty()||c.length()<8){status.setText("이름과 8자 이상의 코드를 입력해 주세요.");return;}ok("서버에 연결하는 중...");task(()->{try{api.join(n,c);getPreferences(0).edit().putString("name",n).putString("code",c).apply();ui(()->startService(new Intent(this,WatchService.class)));loadFriends();}catch(Exception e){error(e);}});});
      Button access=button("폰 키면 전달 권한 설정");root.addView(access);access.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
      list=new LinearLayout(this);list.setOrientation(1);root.addView(list);conversation=text("친구를 선택해 주세요",15);ScrollView sc=new ScrollView(this);sc.addView(conversation);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
      message=input("메시지 입력");root.addView(message);delayed=new CheckBox(this);delayed.setText("폰 키면 전달");root.addView(delayed);Button send=button("보내기");root.addView(send);send.setOnClickListener(v->{String m=message.getText().toString().trim(),to=peer;boolean d=delayed.isChecked();if(to.isEmpty()||m.isEmpty())return;task(()->{try{api.send(to,m,d);ui(()->message.setText(""));loadMessages();}catch(Exception e){error(e);}});});
      name.setText(getPreferences(0).getString("name",""));code.setText(getPreferences(0).getString("code",""));
    }
    void loadFriends(){try{JSONArray a=api.profiles();ui(()->{list.removeAllViews();int count=0;for(int i=0;i<a.length();i++){JSONObject p=a.optJSONObject(i);if(p==null||p.optString("id").equals(api.uid()))continue;count++;String id=p.optString("id"),n=p.optString("name");Button b=button(n+" 님과 대화");list.addView(b);b.setOnClickListener(v->{peer=id;peerName=n;task(this::loadMessages);});}status.setText(count==0?"연결됨 · 같은 코드를 입력한 친구를 기다리는 중":"연결됨 · 친구를 선택하세요");});}catch(Exception e){error(e);}}
    void loadMessages(){try{JSONArray a=api.messages();String current=peer;StringBuilder s=new StringBuilder(peerName+" 님과 대화\n\n");for(int i=a.length()-1;i>=0;i--){JSONObject m=a.getJSONObject(i);String from=m.getString("sender"),to=m.getString("recipient");if(!((from.equals(api.uid())&&to.equals(current))||(to.equals(api.uid())&&from.equals(current))))continue;if(m.optBoolean("delayed")&&to.equals(api.uid())&&!getSharedPreferences("watch",0).getStringSet("shown",java.util.Collections.emptySet()).contains(m.optString("id")))continue;s.append(from.equals(api.uid())?"나: ":peerName+": ").append(m.optString("body")).append(m.optBoolean("delayed")?"  ⏱":"").append("\n\n");}ui(()->conversation.setText(s.toString()));}catch(Exception e){error(e);}}
    @Override protected void onResume(){super.onResume();running=true;handler.post(tick);}
    @Override protected void onPause(){running=false;handler.removeCallbacks(tick);super.onPause();}
    final Runnable tick=new Runnable(){public void run(){if(!running)return;if(!api.uid().isEmpty())task(()->{if(!peer.isEmpty())loadMessages();});handler.postDelayed(this,5000);}};
}
