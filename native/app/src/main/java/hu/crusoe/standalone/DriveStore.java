package hu.crusoe.standalone;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Drive v3. Only this app's hidden folder is requested. */
final class DriveStore {
    static final String PREFIX="crusoe-save-";
    private static final String FILES="https://www.googleapis.com/drive/v3/files";
    private static final String UPLOAD="https://www.googleapis.com/upload/drive/v3/files";
    interface Transport {
        byte[] send(String method,String url,String type,byte[] body) throws IOException;
    }
    /** An answer of Google's servers other than "done". */
    static final class Refused extends IOException {
        final int status;
        final String detail;
        Refused(int status,String detail){super("Drive HTTP "+status);this.status=status;this.detail=detail;}
    }
    /** The backup belongs to somebody else's account. */
    static final class WrongAccount extends IOException {}
    private final Transport transport;
    DriveStore(Transport transport){this.transport=transport;}
    record Copy(String id,String name,String modified){}
    record Profile(String sub,String email){}

    DriveStore(String token) throws IOException {
        if(token==null || token.isEmpty())throw new IOException();
        transport=(method,url,type,body)->send(token,method,url,type,body);
    }

    private static byte[] send(String token,String method,String url,String type,byte[] body) throws IOException {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        try {
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(12000);
            c.setReadTimeout(20000);
            c.setRequestMethod(method);
            c.setRequestProperty("Authorization","Bearer "+token);
            if(body!=null){
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type",type);
                c.setFixedLengthStreamingMode(body.length);
                try(OutputStream out=c.getOutputStream()){out.write(body);}
            }
            if(c.getResponseCode()/100!=2)throw new Refused(c.getResponseCode(),detail(c));
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                byte[] buf=new byte[8192];
                for(int n;(n=in.read(buf))!=-1;){
                    if(bytes.size()+n>256000)throw new IOException("Oversized Drive response");
                    bytes.write(buf,0,n);
                }
                return bytes.toByteArray();
            }
        }finally{c.disconnect();}
    }

    private static String detail(HttpURLConnection c){
        try(InputStream in=c.getErrorStream()){
            byte[] text=new byte[4000];
            int n=0;
            if(in!=null)for(int k;n<text.length&&(k=in.read(text,n,text.length-n))>0;)n+=k;
            return new String(text,0,n,StandardCharsets.UTF_8);
        }catch(IOException e){return "";}
    }

    private JSONObject json(String url)throws Exception{
        return new JSONObject(new String(transport.send("GET",url,null,null),StandardCharsets.UTF_8));
    }

    Profile profile(String expected)throws Exception{
        JSONObject user=json("https://openidconnect.googleapis.com/v1/userinfo");
        return verify(user,expected);
    }

    static Profile verify(JSONObject user,String expected)throws Exception{
        String sub=user.getString("sub"),email=user.getString("email");
        if(sub.isEmpty()||email.isEmpty()||!user.optBoolean("email_verified")
                ||(!expected.isEmpty()&&!expected.equals(sub)))throw new WrongAccount();
        return new Profile(sub,email);
    }

    List<Copy> copies()throws Exception{
        List<Copy> copies=new ArrayList<>();
        String page="";
        do{
            JSONObject response=json(FILES+"?spaces=appDataFolder&orderBy=modifiedTime%20desc"
                    +"&q=trashed%3Dfalse%20and%20name%20contains%20%27"+PREFIX+"%27"
                    +"&fields=nextPageToken,files(id,name,modifiedTime)&pageSize=100"
                    +(page.isEmpty()?"":"&pageToken="+URLEncoder.encode(page,"UTF-8")));
            JSONArray files=response.getJSONArray("files");
            for(int i=0;i<files.length();i++){
                JSONObject f=files.getJSONObject(i);
                String name=f.getString("name"),id=f.getString("id");
                if(name.startsWith(PREFIX)&&id.matches("[A-Za-z0-9_-]+"))
                    copies.add(new Copy(id,name,f.getString("modifiedTime")));
            }
            page=response.optString("nextPageToken");
        }while(!page.isEmpty());
        return copies;
    }

    SaveBackup.Snapshot download(Copy copy,GameData data)throws Exception{
        byte[] raw=transport.send("GET",FILES+"/"+copy.id()+"?alt=media",null,null);
        SaveBackup.Snapshot save=SaveBackup.readFrom(new ByteArrayInputStream(raw),data);
        if(save==null)throw new IOException("Empty backup");
        return save;
    }

    static Copy ownCopy(List<Copy> copies,String slot){
        for(Copy copy:copies)if(copy.name().equals(PREFIX+slot))return copy;
        return null;
    }

    void upload(Copy own,String slot,SaveBackup.Snapshot save)throws Exception{
        ByteArrayOutputStream body=new ByteArrayOutputStream();
        if(own!=null){
            if(!own.name().equals(PREFIX+slot))throw new IOException("Foreign backup");
            save.writeTo(body);
            transport.send("PATCH",UPLOAD+"/"+own.id()+"?uploadType=media","application/octet-stream",body.toByteArray());
            return;
        }
        String boundary=UUID.randomUUID().toString();
        JSONObject meta=new JSONObject().put("name",PREFIX+slot)
                .put("parents",new JSONArray().put("appDataFolder"));
        body.write(("--"+boundary+"\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"
                +meta+"\r\n--"+boundary+"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        save.writeTo(body);
        body.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));
        transport.send("POST",UPLOAD+"?uploadType=multipart","multipart/related; boundary="+boundary,body.toByteArray());
    }
}
