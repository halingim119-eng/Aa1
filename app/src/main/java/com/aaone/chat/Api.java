package com.aaone.chat;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class Api {
    static final String BASE="https://messenger-relay-2026.carvedcocoa512.chatgpt.site";
    static final String KEY="sb_publishable_Xn2UjMtIkzXQU_6xPlMvrg_Rtc9VY0v";
    private final SharedPreferences prefs;
    Api(Context c){prefs=c.getSharedPreferences("site_chat",0);}
    String request(String method,String path,JSONObject body,boolean retry) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(BASE+path).openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(22000); c.setRequestMethod(method);
        c.setRequestProperty("apikey",KEY); c.setRequestProperty("Content-Type","application/json");
        String token=prefs.getString("access","");
        c.setRequestProperty("Authorization","Bearer "+(token.isEmpty()?KEY:token));
        if(body!=null){c.setDoOutput(true); try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}}
        int status=c.getResponseCode(); InputStream in=status<400?c.getInputStream():c.getErrorStream();
        ByteArrayOutputStream out=new ByteArrayOutputStream(); if(in!=null){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);in.close();} c.disconnect();
        String response=out.toString("UTF-8");
        
        if(status<200||status>=300)throw new IOException("서버 오류 ("+status+"): "+response);
        return response;
    }
    void session(JSONObject o)throws Exception {prefs.edit().putString("access",o.getString("access_token")).putString("refresh",o.getString("refresh_token")).putString("uid",o.getJSONObject("user").getString("id")).apply();}
    void login() throws Exception {if(!prefs.getString("access","").isEmpty())return;session(new JSONObject(request("POST","/api/signup",new JSONObject(),false)));}
    void refresh()throws Exception {session(new JSONObject(request("POST","/auth/v1/token?grant_type=refresh_token",new JSONObject().put("refresh_token",prefs.getString("refresh","")),false)));}
    void join(String name,String code)throws Exception {login();request("POST","/api/join",new JSONObject().put("p_name",name).put("p_code",code),true);}
    JSONArray profiles()throws Exception{return new JSONArray(request("GET","/api/profiles",null,true));}
    JSONArray messages()throws Exception{return new JSONArray(request("GET","/api/messages",null,true));}
    void send(String to,String body,boolean delayed)throws Exception{request("POST","/api/messages",new JSONObject().put("sender",uid()).put("recipient",to).put("body",body).put("delayed",delayed),true);}
    void sendWithId(String to,String body,boolean delayed,String id)throws Exception{request("POST","/api/messages",new JSONObject().put("recipient",to).put("body",body).put("delayed",delayed).put("client_id",id),true);}
    void scheduleWithId(String to,String body,boolean delayed,int seconds,String id)throws Exception{request("POST","/api/schedule",new JSONObject().put("recipient",to).put("body",body).put("delayed",delayed).put("seconds",seconds).put("client_id",id),true);}
    void setAppStatus(String label)throws Exception {request("POST","/api/status",new JSONObject().put("app",label),true);}
    void markRead(long id)throws Exception {request("POST","/api/read",new JSONObject().put("p_id",id),true);}
    void typing(String peer,boolean value)throws Exception {request("POST","/api/typing",new JSONObject().put("p_peer",peer).put("p_typing",value),true);}
    boolean isTyping(String peer)throws Exception {return request("POST","/api/is-typing",new JSONObject().put("p_peer",peer),true).trim().equals("true");}
    void schedule(String to,String body,boolean delayed,int seconds)throws Exception{request("POST","/api/schedule",new JSONObject().put("recipient",to).put("body",body).put("delayed",delayed).put("seconds",seconds),true);}
    String uid(){return prefs.getString("uid","");}
    long waitEvents(long id)throws Exception{return new JSONObject(request("GET","/api/events?after="+id,null,true)).optLong("latest",id);}
    byte[] storage(String method,String path,byte[] data,boolean retry)throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(BASE+"/api/photos/"+path).openConnection();
        c.setConnectTimeout(15000);c.setReadTimeout(25000);c.setRequestMethod(method);c.setRequestProperty("apikey",KEY);c.setRequestProperty("Authorization","Bearer "+prefs.getString("access",""));
        if(data!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","image/jpeg");try(OutputStream out=c.getOutputStream()){out.write(data);}}
        int status=c.getResponseCode();InputStream in=status<400?c.getInputStream():c.getErrorStream();ByteArrayOutputStream out=new ByteArrayOutputStream();if(in!=null){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);in.close();}c.disconnect();
        if(status<200||status>=300)throw new IOException("사진 서버 오류 ("+status+"): "+out.toString("UTF-8"));return out.toByteArray();
    }
    String uploadPhoto(String recipient,byte[] data)throws Exception {String path=uid()+"/"+recipient+"/"+java.util.UUID.randomUUID()+".jpg";storage("POST",path,data,true);return path;}
    byte[] downloadPhoto(String path)throws Exception {if(!path.matches("[0-9a-fA-F-]{36}/[0-9a-fA-F-]{36}/[0-9a-fA-F-]{36}\\.jpg"))throw new IOException("Invalid photo path");return storage("GET",path,null,true);}
}
