package br.com.contacerta.ia;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.database.Cursor;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.webkit.*;
import android.net.Uri;
import org.json.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.zip.*;

public class MainActivity extends Activity {
    private WebView web;
    private SQLiteDatabase db;
    private TextToSpeech tts;
    private boolean ready=false;
    private byte[] pendingZip;
    private static final int SPEECH=101, EXPORT=102;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        db=openOrCreateDatabase("financeiro_ia.db",MODE_PRIVATE,null);
        db.execSQL("CREATE TABLE IF NOT EXISTS ledger (id INTEGER PRIMARY KEY, data TEXT NOT NULL)");
        if(state!=null) pendingZip=state.getByteArray("zip");
        tts=new TextToSpeech(this,status->{ if(status==TextToSpeech.SUCCESS && tts!=null) ready=tts.setLanguage(new Locale("pt","BR"))>=0; });
        web=new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient(){ @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;} });
        web.addJavascriptInterface(new Bridge(),"Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b); /* avoid large bundle; regenerate export if process is killed */}
    private void js(String fn,String arg){runOnUiThread(()->web.evaluateJavascript(fn+"("+JSONObject.quote(arg)+")",null));}
    public class Bridge {
        @JavascriptInterface public String load(){try(Cursor c=db.rawQuery("SELECT data FROM ledger WHERE id=1",null)){return c.moveToFirst()?c.getString(0):"";}}
        @JavascriptInterface public String sourceId(){return UUID.randomUUID().toString();}
        @JavascriptInterface public boolean save(String value){try{new JSONObject(value);db.execSQL("INSERT OR REPLACE INTO ledger(id,data) VALUES(1,?)",new Object[]{value});return true;}catch(Exception e){return false;}}
        @JavascriptInterface public void speak(String text){runOnUiThread(()->{if(ready)tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"cc");});}
        @JavascriptInterface public void listen(){runOnUiThread(()->{try{if(tts!=null)tts.stop(); Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"pt-BR");i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);i.putExtra(RecognizerIntent.EXTRA_PROMPT,"Fale seu comando financeiro");startActivityForResult(i,SPEECH);}catch(Exception e){js("voiceError","Reconhecimento indisponível. Use o teclado ou instale um serviço de voz em português.");}});}
        @JavascriptInterface public void exportZip(String json){runOnUiThread(()->{try{pendingZip=makeZip(json);Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/zip");i.putExtra(Intent.EXTRA_TITLE,"Conta_Certa_IA_V003_"+java.time.LocalDate.now()+".zip");startActivityForResult(i,EXPORT);}catch(Exception e){js("voiceError","Falha ao preparar exportação: "+e.getMessage());}});}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==SPEECH){if(result==RESULT_OK&&data!=null){ArrayList<String> a=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(a!=null&&!a.isEmpty())js("voiceResult",a.get(0));else js("voiceError","Não ouvi um comando.");}}else if(request==EXPORT){if(result==RESULT_OK&&data!=null&&data.getData()!=null){try{if(pendingZip==null)throw new IOException("Gere o ZIP novamente.");try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"w")){if(out==null)throw new IOException("Destino indisponível");out.write(pendingZip);}js("exportDone","ZIP salvo com sucesso.");}catch(Exception e){js("voiceError","Não foi possível salvar: "+e.getMessage());}}pendingZip=null;}}
    private byte[] makeZip(String json)throws Exception {
        JSONObject p=new JSONObject(json);byte[] raw=json.getBytes(StandardCharsets.UTF_8);StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hex.append(String.format(Locale.ROOT,"%02x",b&255));
        JSONArray a=p.getJSONArray("accounts"),e=p.getJSONArray("entries");int active=0;for(int i=0;i<e.length();i++)if(e.getJSONObject(i).getInt("deleted")==0)active++;
        JSONObject m=new JSONObject();m.put("schema",p.getString("schema"));m.put("schema_version",1);m.put("source_id",p.getString("source_id"));m.put("export_id",p.getString("export_id"));m.put("sha256_dados_json",hex.toString());m.put("accounts",a.length());m.put("entries",e.length());m.put("active_entries",active);
        ByteArrayOutputStream buffer=new ByteArrayOutputStream();try(ZipOutputStream z=new ZipOutputStream(buffer)){add(z,"manifesto.json",m.toString(2).getBytes(StandardCharsets.UTF_8));add(z,"dados.json",raw);add(z,"contas.csv",csv(a,new String[]{"external_id","id","name","opening","balance","created"}));add(z,"lancamentos.csv",csv(e,new String[]{"external_id","id","account_external_id","account_name","kind","amount","description","day","deleted","created"}));add(z,"LEIA-ME.txt","Conta Certa IA Android V003. Valores em centavos; deleted=1 indica exclusão. Importador V051 ainda precisa ser implementado. ZIP não criptografado; proteja seus dados.".getBytes(StandardCharsets.UTF_8));}return buffer.toByteArray();
    }
    private byte[] csv(JSONArray a,String[] fields)throws JSONException {StringBuilder s=new StringBuilder("\uFEFF").append(String.join(";",fields)).append("\r\n");for(int i=0;i<a.length();i++){JSONObject r=a.getJSONObject(i);for(int j=0;j<fields.length;j++){if(j>0)s.append(';');Object o=r.opt(fields[j]);String v=o==null?"":o.toString();if(o instanceof String&&!v.isEmpty()&&"=+-@\t\r".indexOf(v.charAt(0))>=0)v="'"+v;s.append('"').append(v.replace("\"","\"\"")).append('"');}s.append("\r\n");}return s.toString().getBytes(StandardCharsets.UTF_8);}
    private void add(ZipOutputStream z,String name,byte[] b)throws IOException{z.putNextEntry(new ZipEntry(name));z.write(b);z.closeEntry();}
    @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}if(web!=null){web.removeJavascriptInterface("Android");web.destroy();}if(db!=null)db.close();super.onDestroy();}
}
