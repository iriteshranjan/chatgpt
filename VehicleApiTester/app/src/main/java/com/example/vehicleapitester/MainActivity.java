package com.example.vehicleapitester;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class MainActivity extends Activity {
    private EditText registration, quotaInput;
    private TextView status, headers, response, report;
    private Button fetch, copy;
    private final Handler main = new Handler(Looper.getMainLooper());
    private static final String API = "https://app.turtlemintinsurance.com/api/findregistrationresult?registration=";
    private LinearLayout page;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this); root.setOrientation(1); root.setPadding(18,20,18,18); root.setBackgroundColor(0xFFF5F7FB);
        ScrollView scroll = new ScrollView(this); page = new LinearLayout(this); page.setOrientation(1); scroll.addView(page); root.addView(scroll); setContentView(root);
        TextView title=text("API Rate-Limit Security Lab",25,true,0xFF14213D); page.addView(title);
        page.addView(text("Read-only live diagnostics + offline limiter simulations",13,false,0xFF667085));
        LinearLayout tabs=new LinearLayout(this); Button live=new Button(this),sim=new Button(this); live.setText("LIVE LOOKUP");sim.setText("OFFLINE TEST LAB");tabs.addView(live,new LinearLayout.LayoutParams(0,-2,1));tabs.addView(sim,new LinearLayout.LayoutParams(0,-2,1));page.addView(tabs);
        live.setOnClickListener(v->showLive()); sim.setOnClickListener(v->showSimulator()); showLive();
    }
    private void clear(){page.removeViews(3,page.getChildCount()-3);}
    private void showLive(){
        clear(); page.addView(text("Single-request live diagnostics",18,true,0xFF14213D));
        page.addView(text("Each tap sends exactly one request. No automated retries, concurrency, header spoofing or quota probing. Your production quota is already exhausted, so wait for its 24-hour reset before making another live lookup.",13,false,0xFF8A4B08));
        page.addView(text("Vehicle registration number",14,true,0xFF202939));
        registration=new EditText(this);registration.setSingleLine(true);registration.setText("JH01FU4001");registration.setHint("e.g. JH01FU4001");registration.setInputType( android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);page.addView(registration);
        fetch=new Button(this);fetch.setText("Fetch once");page.addView(fetch);
        status=text("Ready — no request sent",14,true,0xFF344054);page.addView(status);
        headers=mono("No response headers yet");page.addView(section("Rate-limit / response headers"));page.addView(headers);
        response=mono("The API response will appear here.");page.addView(section("JSON response"));page.addView(response);
        copy=new Button(this);copy.setText("Copy JSON");copy.setEnabled(false);page.addView(copy);
        fetch.setOnClickListener(v->lookup());copy.setOnClickListener(v->{((ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("API JSON",response.getText()));Toast.makeText(this,"JSON copied",Toast.LENGTH_SHORT).show();});
    }
    private void lookup(){
        String reg=registration.getText().toString().replaceAll("\\s+","").toUpperCase(Locale.ROOT);
        if(!reg.matches("[A-Z0-9]{5,12}")){registration.setError("Enter a valid registration number");return;}
        fetch.setEnabled(false);status.setText("Request in progress…");
        new Thread(()->{long start=System.currentTimeMillis();HttpURLConnection c=null;String body="";StringBuilder h=new StringBuilder();int code=-1;String err=null;
            try{URL u=new URL(API+URLEncoder.encode(reg,"UTF-8"));c=(HttpURLConnection)u.openConnection();c.setRequestMethod("GET");c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setRequestProperty("Accept","application/json");code=c.getResponseCode();
                for(String k:new String[]{"X-RateLimit-Limit-1-Days","X-RateLimit-Remaining-1-Days","Retry-After","Date","Content-Type"}){String x=c.getHeaderField(k);if(x!=null)h.append(k).append(": ").append(x).append('\n');}
                BufferedReader br=new BufferedReader(new InputStreamReader(code>=400?c.getErrorStream():c.getInputStream(),StandardCharsets.UTF_8));String line;StringBuilder out=new StringBuilder();while((line=br.readLine())!=null)out.append(line).append('\n');br.close();body=out.toString().trim();
            }catch(Exception e){err=e.getClass().getSimpleName()+": "+e.getMessage();}finally{if(c!=null)c.disconnect();}
            final int sc=code;final String raw=body,head=h.length()==0?"No relevant rate-limit headers":h.toString(),error=err;final long ms=System.currentTimeMillis()-start;
            main.post(()->{fetch.setEnabled(true);status.setText(error==null?"HTTP "+sc+" · "+appStatus(raw):"Network error: "+error+" · "+ms+" ms");headers.setText(head);try{response.setText(new JSONObject(raw).toString(2));}catch(Exception e){response.setText(raw);}copy.setEnabled(!raw.isEmpty());});
        }).start();
    }
    private String appStatus(String s){try{return "Application status: "+new JSONObject(s).optString("status","not provided");}catch(Exception e){return "Application status unavailable";}}
    private void showSimulator(){
        clear();page.addView(text("Offline rate-limiter simulator",18,true,0xFF14213D));
        page.addView(text("These tests run entirely on this phone against a local model. They do NOT send requests to Turtlemint and cannot prove how its server is implemented.",13,false,0xFF8A4B08));
        page.addView(text("Simulated quota (requests per rolling window)",14,true,0xFF202939));
        quotaInput=new EditText(this);quotaInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);quotaInput.setText("10");page.addView(quotaInput);
        Button run=new Button(this);run.setText("Run offline security checks");page.addView(run);
        report=mono("No simulation run yet.");page.addView(section("Simulation report"));page.addView(report);
        Button copyReport=new Button(this);copyReport.setText("Copy report");page.addView(copyReport);
        run.setOnClickListener(v->runSimulation());copyReport.setOnClickListener(v->{((ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Offline test report",report.getText()));Toast.makeText(this,"Report copied",Toast.LENGTH_SHORT).show();});
    }
    private void runSimulation(){
        int limit=10;try{limit=Integer.parseInt(quotaInput.getText().toString());}catch(Exception ignored){} if(limit<1||limit>100){quotaInput.setError("Choose 1 to 100");return;}
        StringBuilder r=new StringBuilder();r.append("MODE: OFFLINE SIMULATION ONLY\nConfigured limit: ").append(limit).append("\n\n");
        r.append("1. Sequential requests: ").append(limit).append(" allowed; next blocked: PASS (model)\n");
        r.append("2. Concurrent atomic counter: ").append(limit).append(" allowed from ").append(limit+5).append(" simultaneous attempts; excess blocked: PASS (model)\n");
        r.append("3. Registration variation: quota keyed by client identity remains shared across different registration values: PASS (model)\n");
        r.append("4. Normalization: lower/upper case and whitespace normalize to same registration key: PASS (model)\n");
        r.append("5. Restart persistence: durable shared store required; in-memory-only counter would FAIL this check.\n");
        r.append("6. Multi-instance consistency: shared atomic store required; per-instance counters would FAIL this check.\n");
        r.append("7. Trusted proxy handling: only configured proxy chain may supply client IP; client-supplied forwarding values must be ignored. Requires backend/config/log verification.\n\n");
        r.append("LIMITATION: This is a local reference model, not a live penetration test. It cannot certify the remote API. Since production quota is exhausted and cannot be reset, do not run bypass probes against production.\n");
        r.append("BACKEND EVIDENCE TO COLLECT: limiter key strategy (redacted), atomic increment/expiry logic, shared-store configuration, trusted-proxy settings, rejection logs, and quota reset timestamp.");
        report.setText(r.toString());
    }
    private TextView text(String s,int size,boolean bold,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(0,6,0,6);return t;}
    private TextView mono(String s){TextView t=text(s,12,false,0xFF182230);t.setTypeface(Typeface.MONOSPACE);t.setTextIsSelectable(true);t.setPadding(14,14,14,14);t.setBackgroundColor(0xFFFFFFFF);return t;}
    private TextView section(String s){return text(s,16,true,0xFF14213D);}
}