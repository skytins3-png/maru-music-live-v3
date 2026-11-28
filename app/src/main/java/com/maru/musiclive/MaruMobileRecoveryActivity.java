package com.maru.musiclive;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.InputStream;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Owner-directed, strictly local agency recovery tools.
 * Cannot scan other apps' private data, cure malware or execute independent AI agents.
 */
public final class MaruMobileRecoveryActivity extends Activity {
    private static final int PICK_FILE=2407;
    private static final String STORE="maru_mobile_recovery_log_v1";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler ui=new Handler(Looper.getMainLooper());
    private LinearLayout layout;
    private TextView journal;
    private String report="";

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        layout=new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(26,30,26,35);
        layout.setBackgroundColor(Color.rgb(16,25,39));
        scroll.addView(layout);
        addText("MARU 모바일 복구 조종실",23,true);
        addText("원본 PC 파이썬·2025년 AI 실행 환경은 아직 복원되지 않았습니다. 아래는 휴대폰에서 실제 동작하는 로컬 검사와 작업 기록입니다.",13,false);
        addText("7명 AI 에이전시 · 역할/업무 기록",19,true);
        addText("MARU 총괄 | LEO 수집 | TOTO 분석 | MIMI 보고 | HAPPY 시스템 | TORI 연동 | NURI 개선",14,false);
        addButton("업무 기록 입력 · 에이전트 지정",()->enterTask());
        addButton("데이터 수집 기록 · URL/메모 저장",()->enterData());
        addText("자동 사이트 수집 · 허용된 공개 메타데이터",19,true);
        addText("서버의 MARU 수집기는 허용 목록의 공식 API만 정기 방문합니다. robots.txt와 허가 범위를 확인하며, 불허·불명확한 본문은 저장하지 않고 차단 사유만 기록합니다. Android 앱 자체가 백그라운드에서 모든 웹사이트를 탐색하는 것은 아닙니다.",13,false);
        addButton("자동 수집 실행 기록 · 보고서 보기",()->openCollectorRuns());
        addButton("수집 범위·허용 기준 확인",()->openLink(
            "https://www.crossref.org/documentation/retrieve-metadata/"));

        addText("보안 · 악성 파일 점검",19,true);
        addText("사용자가 선택한 파일의 SHA-256, 크기와 확장자를 점검합니다. 바이러스 판정·치료가 아니며 어떤 파일도 수정하거나 삭제하지 않습니다.",13,false);
        addButton("내 파일 선택 · SHA-256 검사",()->pickFile());
        addButton("Android 보안 설정 확인",()->{
            try{ startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS)); }
            catch(Exception e){addText("보안 설정 실행 실패",13,false);}
        });
        addButton("검사·업무 기록 내보내기",()->shareReport());
        addButton("내 복구 기록만 지우기",()->new AlertDialog.Builder(this)
            .setTitle("MARU 복구 기록만 삭제").setMessage("파일 원본과 기존 MARU 음악은 삭제되지 않습니다.")
            .setPositiveButton("기록 삭제",(d,w)->{
                getPreferences(MODE_PRIVATE).edit().remove(STORE).apply();
                report="";refreshJournal();
            }).setNegativeButton("취소",null).show());
        addText("실행 기록",19,true);
        journal=new TextView(this);journal.setTextColor(Color.WHITE);journal.setTextSize(13);
        layout.addView(journal);
        setContentView(scroll);
        refreshJournal();
    }
    private void addText(String text,int size,boolean strong){
        TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(Color.WHITE);
        v.setPadding(5,10,5,12);if(strong)v.setTypeface(null,android.graphics.Typeface.BOLD);layout.addView(v);
    }
    private void addButton(String title,Runnable action){
        Button b=new Button(this);b.setText(title);b.setAllCaps(false);layout.addView(b);
        b.setOnClickListener(v->action.run());
    }
    private void openLink(String address){
        try {
            Intent web=new Intent(Intent.ACTION_VIEW,Uri.parse(address));
            startActivity(web);
        }catch(Exception e){append("브라우저를 열 수 없습니다.");}
    }
    private void openCollectorRuns(){
        openLink("https://github.com/skytins3-png/maru-music-live-v3/actions/workflows/maru-legal-collection.yml");
    }
    private void enterTask(){
        String[] roles={"MARU · 총괄","LEO · 수집","TOTO · 분석","MIMI · 보고","HAPPY · 시스템","TORI · 통신","NURI · 학습"};
        new AlertDialog.Builder(this).setTitle("담당 에이전트")
            .setItems(roles,(d,which)->entry("업무 기록 · "+roles[which],"업무 및 결과",roles[which]))
            .show();
    }
    private void enterData(){entry("LEO · 데이터 수집 기록","URL, 출처, 수집 내용 및 검증 상태","LEO · 수집");}
    private void entry(String title,String hint,String role){
        EditText edit=new EditText(this);edit.setHint(hint);edit.setMinLines(3);
        new AlertDialog.Builder(this).setTitle(title).setView(edit)
            .setPositiveButton("내 기기에 저장",(d,w)->{
                String s=edit.getText().toString().trim();
                if(s.length()>0) append(role+": "+s.substring(0,Math.min(1200,s.length())));
            }).setNegativeButton("취소",null).show();
    }
    private void pickFile(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try{startActivityForResult(i,PICK_FILE);}
        catch(Exception e){append("파일 선택기를 열 수 없습니다.");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK_FILE || result!=RESULT_OK || data==null || data.getData()==null)return;
        final Uri uri=data.getData();
        append("사용자가 선택한 파일 검사 중 ...");
        worker.execute(()->{
            String name="선택 파일";long length=-1;
            try(Cursor c=getContentResolver().query(uri,null,null,null,null)){
                if(c!=null&&c.moveToFirst()){
                    int ni=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    int si=c.getColumnIndex(OpenableColumns.SIZE);
                    if(ni>=0)name=c.getString(ni);
                    if(si>=0&&!c.isNull(si))length=c.getLong(si);
                }
            }catch(Exception ignored){}
            String diagnosis;
            try(InputStream in=getContentResolver().openInputStream(uri)){
                if(in==null)throw new IllegalStateException("파일 열기 실패");
                MessageDigest d=MessageDigest.getInstance("SHA-256");
                byte[] block=new byte[65536];int n;long read=0;
                while((n=in.read(block))!=-1){
                    d.update(block,0,n);read+=n;
                    if(read>1024L*1024L*1024L)throw new IllegalStateException("1GB 초과 파일은 검사를 중단합니다");
                }
                StringBuilder hex=new StringBuilder();
                for(byte b:d.digest())hex.append(String.format(Locale.US,"%02x",b&0xff));
                String lower=name.toLowerCase(Locale.ROOT);
                boolean caution=lower.endsWith(".apk")||lower.endsWith(".dex")||lower.endsWith(".jar")||
                    lower.endsWith(".sh")||lower.endsWith(".exe")||lower.endsWith(".bat")||lower.endsWith(".js");
                diagnosis="파일: "+name+" | 크기: "+read+" bytes | SHA-256: "+hex
                    +" | 위험 판정: 불가능 | "+(caution?"실행 가능 형식, 설치·실행 전 출처 확인 필요":"확장자만으로 안전 판정 불가");
            }catch(Exception e){diagnosis="검사 실패: "+e.getClass().getSimpleName();}
            String finalResult=diagnosis;ui.post(()->append("HAPPY · 파일 해시 검사: "+finalResult));
        });
    }
    private void append(String line){
        String stamp=new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.KOREA).format(new Date());
        String next="["+stamp+"] "+line+"\n";
        String prior=getPreferences(MODE_PRIVATE).getString(STORE,"");
        String combined=next+prior;
        if(combined.length()>60000)combined=combined.substring(0,60000);
        getPreferences(MODE_PRIVATE).edit().putString(STORE,combined).apply();
        refreshJournal();
    }
    private void refreshJournal(){
        report=getPreferences(MODE_PRIVATE).getString(STORE,"");
        if(journal!=null)journal.setText(report.isEmpty()?"기록 없음 · 자동 에이전트 실행이 확인된 상태가 아닙니다.":report);
    }
    private void shareReport(){
        refreshJournal();
        Intent share=new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_SUBJECT,"MARU 모바일 복구 실행 기록");
        share.putExtra(Intent.EXTRA_TEXT,"MARU 모바일 로컬 기록\n"+report
            +"\nSHA-256은 악성코드 판정이 아닙니다.\n");
        startActivity(Intent.createChooser(share,"보고서 내보내기"));
    }
    @Override protected void onDestroy(){worker.shutdownNow();super.onDestroy();}
}
