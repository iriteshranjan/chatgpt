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
    private EditText registration;
    private TextView status, headers, response, timing;
    private Button fetch, copy;
    private final Handler main = new Handler(Looper.getMainLooper());
    private static final String API = "https://app.turtlemintinsurance.com/api/findregistrationresult?registration=";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this); root.setOrientation(1); root.setPadding(20,24,20,20); root.setBackgroundColor(0xFFF5F7FB);
        ScrollView scroll = new ScrollView(this); LinearLayout page = new LinearLayout(this); page.setOrientation(1); page.setPadding(0,0,0,20); scroll.addView(page);
        TextView title = text("Vehicle API Tester", 25, true, 0xFF14213D); page.addView(title);
        TextView sub = text("Manual registration lookup · JSON and rate-limit headers", 13, false, 0xFF667085); page.addView(sub);
        page.addView(space(20)); page.addView(text("Vehicle registration number", 14, true, 0xFF202939));
        registration = new EditText(this); registration.setSingleLine(true); registration.setText("JH01FU4001"); registration.setHint("e.g. JH01FU4001"); registration.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS); page.addView(registration);
        fetch = new Button(this); fetch.setText("Fetch vehicle details"); page.addView(fetch);
        status = text("Ready — no request sent", 14, true, 0xFF344054); page.addView(status);
        timing = text("Response time: —", 12, false, 0xFF667085); page.addView(timing);
        page.addView(section("Rate-limit / response headers")); headers = mono("No response headers yet"); page.addView(headers);
        page.addView(section("JSON response")); response = mono("The API response will appear here."); page.addView(response);
        copy = new Button(this); copy.setText("Copy JSON"); copy.setEnabled(false); page.addView(copy);
        TextView note = text("Each tap sends one request. No automatic retries or quota-bypass behaviour. Use only for registrations and systems you are authorized to test.", 12, false, 0xFF667085); page.addView(space(12)); page.addView(note);
        root.addView(scroll); setContentView(root);
        fetch.setOnClickListener(v -> lookup());
        copy.setOnClickListener(v -> { ((ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("API JSON", response.getText())); Toast.makeText(this,"JSON copied",Toast.LENGTH_SHORT).show(); });
    }
    private void lookup() {
        String reg = registration.getText().toString().replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (!reg.matches("[A-Z0-9]{5,12}")) { registration.setError("Enter a valid registration number"); return; }
        fetch.setEnabled(false); status.setText("Request in progress…"); headers.setText("Waiting for response…"); response.setText(""); copy.setEnabled(false);
        new Thread(() -> {
            long start = System.currentTimeMillis(); HttpURLConnection c = null; String body = ""; StringBuilder h = new StringBuilder(); int code = -1; String error = null;
            try {
                URL url = new URL(API + URLEncoder.encode(reg, "UTF-8")); c = (HttpURLConnection)url.openConnection(); c.setRequestMethod("GET"); c.setConnectTimeout(15000); c.setReadTimeout(20000); c.setRequestProperty("Accept","application/json");
                code = c.getResponseCode();
                for (String key : new String[]{"X-RateLimit-Limit-1-Days","X-RateLimit-Remaining-1-Days","Retry-After","RateLimit-Limit","RateLimit-Remaining","Date","Content-Type"}) { String val = c.getHeaderField(key); if (val != null) h.append(key).append(": ").append(val).append('\n'); }
                BufferedReader br = new BufferedReader(new InputStreamReader(code >= 400 ? c.getErrorStream() : c.getInputStream(), StandardCharsets.UTF_8)); String line; StringBuilder out = new StringBuilder(); while ((line=br.readLine())!=null) out.append(line).append('\n'); br.close(); body=out.toString().trim();
            } catch (Exception e) { error=e.getClass().getSimpleName()+": "+e.getMessage(); }
            finally { if(c!=null)c.disconnect(); }
            final int statusCode=code; final String raw=body, head=h.length()==0?"No relevant rate-limit headers returned":h.toString(), err=error; final long elapsed=System.currentTimeMillis()-start;
            main.post(() -> { fetch.setEnabled(true); timing.setText("Response time: "+elapsed+" ms"); headers.setText(head); if(err!=null){status.setText("Network error");response.setText(err);} else { String app=""; try { JSONObject j=new JSONObject(raw); app=j.optString("status", "not provided"); } catch(Exception ignored){} status.setText("HTTP "+statusCode+" · Application status: "+app); try { response.setText(new JSONObject(raw).toString(2)); } catch(Exception e){response.setText(raw.isEmpty()?"Empty response body":raw);} copy.setEnabled(!raw.isEmpty()); } });
        }).start();
    }
    private TextView text(String s,int size,boolean bold,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private TextView mono(String s){TextView t=text(s,12,false,0xFF182230);t.setTypeface(Typeface.MONOSPACE);t.setTextIsSelectable(true);t.setPadding(14,14,14,14);t.setBackgroundColor(0xFFFFFFFF);return t;}
    private TextView section(String s){TextView t=text(s,16,true,0xFF14213D);t.setPadding(0,22,0,8);return t;}
    private View space(int h){View v=new View(this);v.setLayoutParams(new LinearLayout.LayoutParams(1,h));return v;}
}