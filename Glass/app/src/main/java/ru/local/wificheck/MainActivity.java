package ru.local.wificheck;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.location.LocationManager;
import android.net.wifi.*;
import static android.net.NetworkCapabilities.*;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int INK=0xfff6f6f6, MUTED=0xffbcbcbc, ACCENT=0xffff923f,
            BG=0xff090909, SURFACE=0xff191919, HEADER=0xff242424;
    private LinearLayout root, results;
    private FrameLayout stage;
    private GlassDock nav;
    private TextView status,screenTitle;
    private Atmosphere sky;
    private SignalDial dial;
    private Button abortTest;
    private ProgressBar download;
    private Button refresh;
    private WifiManager wifi;
    private boolean waiting;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> showResults(false);
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            if (waiting) showResults(intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED,false));
        }
    };

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void style(View v, int color, int radius, int pad) {
        GradientDrawable shape = new GradientDrawable();
        if(color==SURFACE || color==HEADER || color==ACCENT){
            shape.setOrientation(GradientDrawable.Orientation.TL_BR);
            shape.setColors(color==ACCENT?new int[]{0xffffb16e,ACCENT,0xffff782a}:
                color==HEADER?new int[]{0x994d2b17,0xca1f1b18,0xe4121212}:new int[]{0xb9292726,0xc91b1b1b,0xda141414});
            shape.setStroke(dp(1),0x38ffffff);
        }else shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        if(v instanceof Button){
            android.content.res.ColorStateList tap=android.content.res.ColorStateList.valueOf(0x36ffffff);
            v.setBackground(new android.graphics.drawable.RippleDrawable(tap,shape,null));
        }else v.setBackground(shape);
        int p = dp(pad);
        v.setPadding(p,p,p,p);
    }

    private void add(LinearLayout parent, View v, int margin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin = dp(margin);
        parent.addView(v,lp);
    }

    private LinearLayout column(LinearLayout parent, int margin) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        add(parent,box,margin);
        return box;
    }

    private Typeface regular,bold;
    private void explain(String title,String message){
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        style(box,SURFACE,24,20);
        label(box,title,20,INK,0);
        TextView body=label(box,message,16,INK,12);
        body.setGravity(Gravity.START);
        body.setLineSpacing(dp(2),1.06f);
        android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView scroll=new ScrollView(this);
        scroll.addView(box);
        dialog.setContentView(scroll);
        button(box,L.text("Понятно","Got it"),ACCENT,v->dialog.dismiss());
        dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xff171717));
        dialog.show();
        dialog.getWindow().setLayout(Math.min(dp(420),getResources().getDisplayMetrics().widthPixels-dp(36)),-2);
    }
    private void help(Button action,String title,String message){
        LinearLayout parent=(LinearLayout)action.getParent();
        int at=parent.indexOfChild(action);
        parent.removeView(action);
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row,at,new LinearLayout.LayoutParams(-1,-2));
        ((LinearLayout.LayoutParams)row.getLayoutParams()).topMargin=dp(12);
        row.addView(action,new LinearLayout.LayoutParams(0,-2,1));
        Button q=new Button(this);
        q.setText("?");q.setContentDescription(L.text("Объяснить: ","Explain: ")+title);
        q.setTypeface(bold);q.setTextSize(21);q.setTextColor(ACCENT);
        q.setIncludeFontPadding(false);q.setGravity(Gravity.CENTER);
        q.setMinWidth(0);q.setMinimumWidth(0);q.setStateListAnimator(null);
        style(q,0x20ffffff,24,0);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(48),dp(48));
        lp.leftMargin=dp(8);row.addView(q,lp);
        q.setOnClickListener(v->explain(title,message));
    }

    private TextView label(LinearLayout parent,String text,int size,int color,int margin) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setGravity(Gravity.CENTER);
        view.setIncludeFontPadding(false);
        view.setLineSpacing(dp(1),1.09f);
        view.setTypeface(size>=16?bold:regular);
        view.setTextSize(size);
        view.setTextColor(color);

        add(parent,view,margin);
        return view;
    }

    private Button button(LinearLayout parent,String title,int color,View.OnClickListener action) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setTypeface(bold);
        b.setLetterSpacing(0);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setMinHeight(dp(50));
        b.setMinWidth(0);b.setMinimumWidth(0);
        b.setText(title);
        b.setTextColor(color==ACCENT?BG:INK);
        b.setStateListAnimator(null);
        b.setTextSize(16);
        if(color!=ACCENT)color=0xff303030;
        style(b,color,27,13);
        b.setOnClickListener(action);
        add(parent,b,12);
        return b;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        L.english=getPreferences(0).getBoolean("english",false);
        Locale.setDefault(L.english?Locale.ENGLISH:new Locale("ru"));
        regular=RoundFace.get(this,false);
        bold=RoundFace.get(this,true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        wifi = getApplicationContext().getSystemService(WifiManager.class);
        layout();
        LinearLayout header = column(pages[1],12);
        pages[1].bringChildToFront(pages[1].getChildAt(0));
        style(header,HEADER,26,18);
        label(header,L.text("Поиск Wi-Fi","Find Wi-Fi"),21,INK,0);
        status = label(header,L.text("Чтобы увидеть сети рядом, разрешите Android доступ к точному местоположению.","Allow precise location access to see nearby Wi-Fi networks."),15,0xffdddddd,8);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        refresh = button(header,L.text("Найти сети Wi-Fi","Find networks"),ACCENT,v -> scan());
        help(refresh,L.text("Поиск сетей","Nearby Wi-Fi"),L.text("Телефон покажет ближайшие сети и силу их сигнала. Для поиска Android запрашивает доступ к точному местоположению. Приложение не отправляет список сетей на сервер.\n\nЧем ближе число к нулю, тем сильнее сигнал. Например, −50 дБм лучше, чем −80 дБм.","Your phone will show nearby networks and their signal strength. Android requires precise location access for scanning. The app does not upload the list of networks.\n\nCloser to zero is stronger. For example, −50 dBm is stronger than −80 dBm."));
        select(state==null?0:state.getInt("tab",0));
        results = column(pages[1],0);

    }

    private final LinearLayout[] pages=new LinearLayout[6];
    private final ScrollView[] panes=new ScrollView[6];
    private final Button[] tabs=new Button[6];
    private android.webkit.WebView mapView;
    private int shown=4;
    private void settingsPage(){
        LinearLayout language=block(5,L.text("Язык приложения","App language"));
        for(boolean english:new boolean[]{false,true}){
            boolean selected=L.english==english;
            Button b=button(language,(selected?"✓  ":"")+(english?"English":"Русский"),selected?ACCENT:MUTED,v->{
                if(L.english==english)return;
                getPreferences(0).edit().putBoolean("english",english).apply();
                reopenSettings=true;
                recreate();
            });
            b.setSelected(selected);
        }
        label(language,L.text("Выбор сохранится на этом устройстве. Имена ваших комнат останутся без изменений.","Your choice stays on this device. Your room names will not change."),14,MUTED,12);
        LinearLayout touch=block(5,L.text("Нижняя панель","Navigation bar"));
        Switch feedback=new Switch(this);
        feedback.setTypeface(regular);
        feedback.setTextColor(INK);
        feedback.setTextSize(16);
        feedback.setMinHeight(dp(52));
        feedback.setSwitchPadding(dp(12));
        feedback.setText(L.text("Вибрация при свайпе","Vibrate on swipe"));
        feedback.setChecked(getPreferences(0).getBoolean("feedback",true));
        feedback.setOnCheckedChangeListener((v,on)->{
            nav.setHapticFeedbackEnabled(on);
            getPreferences(0).edit().putBoolean("feedback",on).apply();
        });
        add(touch,feedback,4);
        label(touch,L.text("Проведите по панели, чтобы сменить вкладку. Нажмите на активную вкладку, чтобы вернуться наверх.","Swipe across the bar to switch tabs. Tap the active tab to return to the top."),14,MUTED,6);
        LinearLayout about=block(5,L.text("О приложении","About"));
        label(about,(Atmosphere.GREEN?"Green":"Glass")+"  ·  1.9",17,ACCENT,6);
        label(about,L.text("Карта хранится на телефоне. Проверка пинга обращается к 1.1.1.1, а тесты скорости и отклика — к speed.cloudflare.com.","Your map stays on this phone. Ping uses 1.1.1.1. Speed and response tests use speed.cloudflare.com."),14,MUTED,8);
    }
    private boolean reopenSettings;
    @Override protected void onSaveInstanceState(Bundle out){
        out.putInt("tab",reopenSettings?5:shown);
        super.onSaveInstanceState(out);
    }

    private void setupMap(){
        mapView=new android.webkit.WebView(this);
        mapView.setBackgroundColor(BG);
        android.webkit.WebSettings opts=mapView.getSettings();
        opts.setJavaScriptEnabled(true);
        opts.setDomStorageEnabled(true);
        opts.setAllowFileAccess(false);
        opts.setAllowContentAccess(false);
        opts.setBlockNetworkLoads(true);
        mapView.setWebChromeClient(new android.webkit.WebChromeClient());
        mapView.setWebViewClient(new android.webkit.WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView v,android.webkit.WebResourceRequest request){return true;}
        });
        stage.addView(mapView,new FrameLayout.LayoutParams(-1,-1));
        try(java.io.InputStream in=getAssets().open(L.english?"map-en.html":"map.html");
            java.io.ByteArrayOutputStream data=new java.io.ByteArrayOutputStream()){
            byte[] buf=new byte[8192];
            int n;
            while((n=in.read(buf))!=-1)data.write(buf,0,n);
            mapView.loadDataWithBaseURL("https://coverage.invalid/",data.toString("UTF-8"),"text/html","UTF-8",null);
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    private void pushSample(int signal){
        mapView.evaluateJavascript("if(window.sample)window.sample("+signal+")",null);
    }
    @Override protected void onDestroy(){
        handler.removeCallbacks(tick);
        stage.removeView(mapView);
        mapView.destroy();
        super.onDestroy();
    }
    private TextView connection,signalNow,range,details,traffic,testResult;
    private SignalChart chart;
    private android.net.ConnectivityManager cm;
    private SpeedTest job;
    private long rx=-1,tx=-1,lastTime;
    private int currentSignal=-127;
    private String previous="";
    private List<ScanResult> snapshot=new ArrayList<>();
    private int filter;
    private boolean byFrequency;

    private LinearLayout fold(int page,String title){
        LinearLayout box=column(pages[page],10);
        style(box,SURFACE,23,10);
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));add(box,row,0);
        int icon=title.contains(L.text("оцен","ratings"))?5:title.contains(L.text("минут","minute"))?0:title.contains(L.text("провер","Ping"))?2:page==3?3:1;
        ImageView badge=new ImageView(this);
        badge.setImageDrawable(new TabIcon(icon,ACCENT,dp(22)));
        badge.setScaleType(ImageView.ScaleType.CENTER);
        style(badge,0x22ff923f,15,0);
        row.addView(badge,new LinearLayout.LayoutParams(dp(39),dp(39)));
        TextView heading=label(row,title,17,INK,0);
        heading.setPadding(dp(11),dp(5),dp(4),dp(5));
        heading.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        heading.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        ImageView arrow=new ImageView(this);
        arrow.setImageDrawable(new TabIcon(6,MUTED,dp(21)));
        arrow.setRotation(90);
        row.addView(arrow,new LinearLayout.LayoutParams(dp(24),dp(24)));
        LinearLayout content=column(box,0);
        content.setVisibility(View.GONE);
        row.setContentDescription(title+L.text(", раскрыть",", expand"));
        row.setOnClickListener(v->{
            boolean expand=content.getVisibility()==View.GONE;
            content.setVisibility(expand?View.VISIBLE:View.GONE);
            row.setContentDescription(title+(expand?L.text(", свернуть",", collapse"):L.text(", раскрыть",", expand")));
            arrow.animate().rotation(expand?270:90).setDuration(210).start();
            if(expand){
                content.setAlpha(.2f);content.setTranslationY(-dp(6));
                content.animate().alpha(1).translationY(0).setDuration(195).start();
            }
            nav.refreshGlass();
        });
        return content;
    }
    private LinearLayout block(int page,String title) {
        LinearLayout box=column(pages[page],12);
        style(box,SURFACE,25,18);
        label(box,title,20,INK,0);
        return box;
    }
    private TextView routerAddress;
    private Button launchRouter;
    private static final String XIAOMI="com.xiaomi.smarthome";
    private void external(String url){
        try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));}
        catch(ActivityNotFoundException e){Toast.makeText(this,L.text("Нет браузера для открытия ссылки","No browser available"),Toast.LENGTH_SHORT).show();}
    }
    private void xiaomiHome(){
        Intent app=getPackageManager().getLaunchIntentForPackage(XIAOMI);
        if(app!=null){
            try{startActivity(app);return;}catch(ActivityNotFoundException ignored){}
        }
        external("https://play.google.com/store/apps/details?id="+XIAOMI);
    }
    private String gateway(){
        android.net.Network n=cm.getActiveNetwork();
        if(n==null)return null;
        android.net.NetworkCapabilities c=cm.getNetworkCapabilities(n);
        if(c==null || c.hasTransport(TRANSPORT_VPN) ||
                (!c.hasTransport(TRANSPORT_WIFI) && !c.hasTransport(TRANSPORT_ETHERNET)))return null;
        android.net.LinkProperties links=cm.getLinkProperties(n);
        if(links!=null)for(android.net.RouteInfo route:links.getRoutes()){
            java.net.InetAddress a=route.getGateway();
            if(route.isDefaultRoute() && a instanceof java.net.Inet4Address && a.isSiteLocalAddress())
                return a.getHostAddress();
        }
        return null;
    }
    private void routerStatus(){
        String g=gateway();
        String text=g==null?L.text("Подключитесь к домашней сети Wi-Fi","Connect to your home Wi-Fi"):L.text("Адрес роутера   ","Router address   ")+g;
        if(!text.contentEquals(routerAddress.getText()))routerAddress.setText(text);
        launchRouter.setEnabled(g!=null);
        launchRouter.setAlpha(g==null?.45f:1f);
    }
    private void openGateway(){
        final String g=gateway();
        if(g==null){routerStatus();return;}
        EditText address=new EditText(this);
        address.setTypeface(regular); address.setGravity(Gravity.CENTER);
        address.setText(g);
        address.setHint("192.168.31.1");
        address.setSingleLine(true);
        address.setSaveEnabled(false);
        address.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        address.setSelectAllOnFocus(true);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setTitle(L.text("Адрес роутера","Router address"))
            .setMessage(L.text("Только для своей доверенной сети. При необходимости укажите порт после двоеточия. Выберите протокол роутера. HTTP не шифрует соединение.","Use only on a trusted network. Add a colon and port if needed. Choose the protocol supported by your router. HTTP is unencrypted."))
            .setView(address)
            .setPositiveButton("HTTPS",null)
            .setNegativeButton("HTTP",null)
            .setNeutralButton(L.text("Отмена","Cancel"),null).show();
        for(int key:new int[]{-1,-2}){
            dialog.getButton(key).setOnClickListener(v->{
                String host=address.getText().toString().trim();
                if(!RouterAddress.valid(host)){
                    address.setError(L.text("Введите частный IPv4 и при необходимости порт от 1 до 65535","Enter a private IPv4 address and an optional port from 1 to 65535"));
                    return;
                }
                dialog.dismiss();
                if(g.equals(gateway()))external((key==-1?"https://":"http://")+host+"/");
                else Toast.makeText(this,L.text("Сеть изменилась. Проверьте шлюз.","Network changed. Check the gateway."),Toast.LENGTH_SHORT).show();
            });
        }
    }
    private void routerPage(){
        LinearLayout box=block(3,L.text("Управление роутером","Manage router"));
        routerAddress=label(box,"",21,INK,10);
        label(box,L.text("Откройте настройки своего роутера в браузере. Вход и изменения выполняются в его панели.","Sign in and change settings in your router’s own web interface."),14,MUTED,6);
        launchRouter=button(box,L.text("Открыть настройки","Open settings"),ACCENT,v->openGateway());
        help(launchRouter,L.text("Настройки роутера","Router settings"),L.text("Откроется страница вашего роутера в браузере. На ней можно менять доступные параметры сети. Может потребоваться пароль администратора. Он может отличаться от пароля Wi-Fi.\n\nАдрес обычно уже заполнен. Меняйте его только по инструкции производителя.","Your router’s settings page will open in a browser. You may need the administrator password, which can differ from the Wi-Fi password.\n\nThe address is filled in automatically. Only change it if instructed by the manufacturer."));
        button(box,L.text("Выбрать сеть Wi-Fi","Choose Wi-Fi network"),MUTED,v->open(Settings.ACTION_WIFI_SETTINGS));
        routerStatus();
        LinearLayout mi=fold(3,"Xiaomi AX1500");
        label(mi,L.text("В Xiaomi Home выберите привязанный роутер. Там доступны гостевая сеть, управление паролями и перезагрузка по расписанию.","Select your paired router in Xiaomi Home to manage guest Wi-Fi, passwords and scheduled restarts."),14,MUTED,8);
        button(mi,getPackageManager().getLaunchIntentForPackage(XIAOMI)==null?L.text("Xiaomi Home в Google Play","Xiaomi Home on Google Play"):L.text("Открыть Xiaomi Home","Open Xiaomi Home"),ACCENT,v->xiaomiHome());
        label(mi,L.text("Стандартный адрес AX1500 — 192.168.31.1. Если адрес изменён, ориентируйтесь на адрес выше.","The default AX1500 address is 192.168.31.1. If it has changed, check the address above."),14,MUTED,10);
        button(mi,L.text("Инструкция Xiaomi","Xiaomi guide"),MUTED,v->external("https://www.mi.com/global/support/faq/details/KA-106648/"));
        LinearLayout tips=fold(3,L.text("Где искать настройки AX1500","Find AX1500 settings"));
        label(tips,L.text("Xiaomi Home  ·  Карточка роутера","Xiaomi Home  ·  Router"),15,ACCENT,6);
        label(tips,L.text("Гостевая сеть, расписание перезагрузок, настройки сети и пароли. Доступность зависит от привязки и версии приложения.","Guest network, restart schedule, network settings and passwords. Availability depends on device pairing and app version."),14,MUTED,5);
        label(tips,L.text("Веб-панель  ·  Общие настройки","Web interface  ·  General settings"),15,ACCENT,14);
        label(tips,L.text("В разделе Wi-Fi проверьте параметры беспроводной сети и режим совместимости Wi-Fi 5.","Check your wireless settings and Wi-Fi 5 compatibility mode under Wi-Fi."),14,MUTED,5);
        label(tips,L.text("Веб-панель  ·  Дополнительно","Web interface  ·  Advanced"),15,ACCENT,14);
        label(tips,L.text("IPTV находится в настройках портов. Значения для подключения предоставляет провайдер.","Find IPTV under port settings. Contact your provider for the correct values."),14,MUTED,5);
        LinearLayout other=fold(3,L.text("Другие модели","Other models"));
        label(other,L.text("Веб-панель доступна, если в сети есть частный IPv4-шлюз. Адрес и порт можно изменить при открытии. Для моделей с управлением через облако используйте приложение производителя.","A private IPv4 gateway is required. You can change the address and port before opening the page. For cloud-managed routers, use the manufacturer’s app."),14,MUTED,6);
    }
    private void navigate(int page){
        if(page==shown){
            if(page==4)mapView.evaluateJavascript("window.scrollTo(0,0)",null);
            else panes[page].smoothScrollTo(0,0);
        }else select(page);
    }

    private void select(int page) {
        int prior=shown;
        if(shown==4 && page!=4) pushSample(-127);
        shown=page;
        screenTitle.setText(new String[]{L.text("Wi-Fi рядом","Wi-Fi Nearby"),L.text("Сети рядом","Nearby networks"),L.text("Проверки","Tests"),L.text("Мой роутер","My router"),L.text("Карта Wi-Fi","Wi-Fi map"),L.text("Настройки","Settings")}[page]);
        screenTitle.setCompoundDrawables(new TabIcon(page==5?7:page,ACCENT,dp(26)),null,null,null);
        screenTitle.setCompoundDrawablePadding(dp(9));
        mapView.setVisibility(page==4?View.VISIBLE:View.GONE);
        if(page==4)mapView.post(()->mapView.evaluateJavascript("if(window.onresize)window.onresize()",null));
        for(int i=0;i<6;i++){
            if(i!=4)panes[i].setVisibility(i==page?View.VISIBLE:View.GONE);
            renderTab(i,i==page);
        }
        nav.selectPage(page,page==4 ? null:panes[page]);
        View next=page==4?mapView:panes[page];
        next.animate().cancel();
        if(prior!=page && root.isLaidOut() && android.animation.ValueAnimator.areAnimatorsEnabled()){
            next.setTranslationX(dp(14)*Integer.signum(DockMotion.slot(page)-DockMotion.slot(prior)));
            next.setAlpha(.65f);
            next.animate().translationX(0).alpha(1).setDuration(185)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }else{next.setAlpha(1);next.setTranslationX(0);}
    }
    private void open(String action) {
        try {startActivity(new Intent(action));}
        catch(ActivityNotFoundException e) {Toast.makeText(this,L.text("Раздел недоступен на этом устройстве","This section is unavailable on your device"),Toast.LENGTH_SHORT).show();}
    }
    private void layout() {
        cm=getSystemService(android.net.ConnectivityManager.class);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setFocusableInTouchMode(true);
        root.setPadding(dp(12),dp(10),dp(12),0);

        FrameLayout screen=new FrameLayout(this);
        sky=new Atmosphere(this);
        screen.addView(sky,new FrameLayout.LayoutParams(-1,-1));
        screen.addView(root,new FrameLayout.LayoutParams(-1,-1));
        setContentView(screen);
        if(Build.VERSION.SDK_INT>=30) {
            getWindow().setDecorFitsSystemWindows(false); root.setOnApplyWindowInsetsListener((v,i)->{
                Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(in.left+dp(12),in.top+dp(8),in.right+dp(12),in.bottom);
                return i;
            });
            root.requestApplyInsets();
        }
        LinearLayout banner=new LinearLayout(this);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        add(root,banner,0);
        style(banner,SURFACE,28,5);
        TextView title=screenTitle=label(banner,L.text("Wi-Fi рядом","Wi-Fi Nearby"),23,INK,0);
        title.setSingleLine(true);
        title.setAutoSizeTextTypeUniformWithConfiguration(14,24,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        title.setLetterSpacing(-.015f);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        title.setPadding(dp(6),dp(6),0,dp(5));
        title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        topState=label(banner,L.text("○  Пауза","○  Paused"),14,ACCENT,0);
        topState.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        style(topState,0x29ff923f,22,10);topState.setTypeface(bold);
        topState.setOnClickListener(v->select(0));
        stage=new FrameLayout(this);
        root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        nav=new GlassDock(this,this::navigate);

        String[] names={L.text("Обзор","Home"),"Wi-Fi",L.text("Тесты","Tests"),L.text("Роутер","Router"),L.text("Карта","Map"),L.text("Настр.","Settings")};
        for(int i=0;i<6;i++){
            if(i==4)continue;
            int index=i;
            Button tab=tabs[i]=new Button(this);
            tab.setText(names[i]);
            tab.setTextSize(14); tab.setMinWidth(0);
            tab.setAllCaps(false);
            tab.setOnClickListener(v->navigate(index));

            ScrollView pane=panes[i]=new ScrollView(this);
            stage.addView(pane,new FrameLayout.LayoutParams(-1,-1));
            pane.setOnScrollChangeListener((v,x,y,ox,oy)->nav.refreshGlass());
            pane.setVerticalScrollBarEnabled(false);
            LinearLayout page=pages[i]=new LinearLayout(this);
            page.setOrientation(LinearLayout.VERTICAL);
            page.setPadding(0,0,0,dp(100));
            pane.addView(page);
        }
        tabs[4]=new Button(this);
        tabs[4].setText(names[4]);
        tabs[4].setAllCaps(false);
        tabs[4].setTextSize(14); tabs[4].setMinWidth(0);
        tabs[4].setOnClickListener(v->navigate(4));
        settingsPage();
        nav.setHapticFeedbackEnabled(getPreferences(0).getBoolean("feedback",true));
        setupMap();
        signalPanel();
        dashboard();
        pages[0].bringChildToFront(pages[0].getChildAt(1));
        pages[0].bringChildToFront(pages[0].getChildAt(1));
        routerPage();
        nav.setElevation(dp(9));
        for(int slot=0;slot<6;slot++){
            int i=DockMotion.page(slot);
            Button tab=tabs[i];
            tab.setTypeface(bold);tab.setIncludeFontPadding(false);tab.setLetterSpacing(0);
            tab.setTextSize(11);
            if(i==5)tab.setContentDescription(L.text("Настройки","Settings"));
            tab.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            tab.setSingleLine(true);
            tab.setMinimumWidth(0);
            tab.setStateListAnimator(null);
            tab.setGravity(Gravity.CENTER);
            nav.addView(tab,new LinearLayout.LayoutParams(0,dp(59),1));
        }
        FrameLayout.LayoutParams dock=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        dock.setMargins(dp(2),dp(6),dp(2),dp(9));
        stage.addView(nav,dock);
        LinearLayout meter=block(0,L.text("Передача данных сейчас","Current data transfer"));
        traffic=label(meter,"",16,ACCENT,6);
        label(meter,L.text("Сколько данных телефон получает ↓ и отправляет ↑ прямо сейчас. Это зависит от работы приложений.","How much your phone is receiving ↓ and sending ↑ right now. This depends on app activity."),14,MUTED,6);
        LinearLayout info=fold(0,L.text("Сведения о сети","Connection details"));
        details=label(info,"",15,MUTED,8);
        details.setTextIsSelectable(true); details.setGravity(Gravity.START);
        details.setLineSpacing(dp(3),1);
        button(info,L.text("Настройки Wi-Fi","Wi-Fi settings"),ACCENT,v->open(Settings.ACTION_WIFI_SETTINGS));
        LinearLayout test=block(2,L.text("Скорость интернета","Internet speed"));
        label(test,L.text("Тест загрузки расходует около 5 МБ. Сервер speed.cloudflare.com увидит ваш IP.","The test downloads about 5 MB. The server at speed.cloudflare.com will see your IP address."),14,MUTED,8);
        download=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        download.setMax(100);
        download.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        download.setVisibility(View.GONE);
        add(test,download,16);
        testResult=label(test,"",19,ACCENT,8);
        testResult.setLineSpacing(dp(6),1);

        help(button(test,L.text("Измерить скорость","Test speed"),ACCENT,v->startTest(true)),L.text("Скорость загрузки","Download speed"),L.text("Проверяем, как быстро телефон получает данные. Чем больше Мбит/с, тем лучше. Например, при 10 Мбит/с файл размером 5 МБ загрузится примерно за 4 секунды.\n\nОценка относится к этому короткому тесту. На результат влияют другие загрузки и расстояние до сервера.","Check how quickly your phone receives data. Higher Mbps is better. At 10 Mbps, a 5 MB file takes about 4 seconds.\n\nThis rating is for a short test. Other downloads and distance to the server affect the result."));
        abortTest=button(test,L.text("Остановить","Stop"),MUTED,v->cancelTest());
        abortTest.setVisibility(View.GONE);
        LinearLayout quick=block(2,L.text("Время отклика","Response time"));
        label(quick,L.text("Узнайте, как быстро открывается соединение с сайтом.","See how quickly your phone can reach a website."),14,MUTED,8);
        help(button(quick,L.text("Проверить отклик","Test response"),MUTED,v->{panes[2].smoothScrollTo(0,0);startTest(false);}),L.text("Как быстро отвечает сайт","How fast does a site respond?"),L.text("Сначала телефон находит адрес сайта. Это называется DNS. Затем три раза запрашивает данные. Чем меньше время ожидания и разница между ответами, тем быстрее и ровнее работает соединение. Сохранённый адрес может ускорить поиск.","Your phone first looks up the site address using DNS. It then requests data three times. Short, consistent response times are better. A cached address can speed up the lookup."));
    }
    private void signalPanel(){
        LinearLayout hero=column(pages[0],12);
        style(hero,HEADER,30,15);
        connection=label(hero,"",14,INK,0);
        connection.setGravity(Gravity.CENTER);
        dial=new SignalDial(this);
        hero.addView(dial,new LinearLayout.LayoutParams(-1,dp(195)));
        signalNow=label(hero,"",20,ACCENT,0);
        signalNow.setGravity(Gravity.CENTER);
        signalNow.setTypeface(bold);
        style(signalNow,0x18ff923f,22,8);
        LinearLayout history=fold(0,L.text("Сигнал за минуту","Signal over one minute"));
        chart=new SignalChart(this);
        history.addView(chart,new LinearLayout.LayoutParams(-1,dp(126)));
        range=label(history,"",14,MUTED,4);
        label(history,L.text("Чем ближе к нулю, тем сильнее сигнал. Оценки примерные и не показывают скорость интернета.","Closer to zero means stronger signal. These estimates do not measure internet speed."),14,MUTED,6);
        LinearLayout scores=fold(0,L.text("Как понять оценки","Understanding ratings"));
        label(scores,L.text("Отлично  ·  Хорошо  ·  Средне\nПлохо  ·  Очень плохо","Excellent  ·  Good  ·  Fair\nPoor  ·  Very poor"),16,ACCENT,8);
        label(scores,L.text("Сигнал показывает, насколько хорошо телефон слышит роутер. Для хорошей связи ориентируйтесь на −67 дБм или выше.","Signal shows how well your phone can hear the router. Aim for −67 dBm or higher."),15,INK,12);
        label(scores,L.text("Для звонков и игр важны и быстрый ответ, и небольшие скачки. Пинг до 60 мс и скачки до 10 мс здесь считаются хорошими.","Calls and games benefit from fast, steady replies. We rate ping up to 60 ms and jitter up to 10 ms as good or better."),15,INK,12);
        label(scores,L.text("Для скачивания больше — лучше. От 30 Мбит/с оценка «Хорошо», от 100 — «Отлично». Для ваших задач может хватить и меньшей скорости.","Higher download speeds are better. We rate 30 Mbps as good and 100 Mbps as excellent. You may need less."),15,INK,12);
        label(scores,L.text("Прочерк означает, что результата пока нет.","A dash means no reading yet."),14,MUTED,12);
    }
    private Monitor monitor;
    private Pulse graph;
    private TextView graphLegend,pingText,jitterText,gatewayText,diagnosis,linkLabel,wanLine,lanLine,airtime,topState;
    private Button toggle;
    private boolean enabled;
    private long busyTime;
    private int utilization=-1;
    private String utilizationAP="";
    private TextView metric(LinearLayout row,String title,int color){
        LinearLayout cell=new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tile=new LinearLayout.LayoutParams(0,-2,1);
        tile.setMargins(dp(2),0,dp(2),0);
        row.addView(cell,tile);
        style(cell,0x14ffffff,18,4);
        cell.setPadding(dp(3),dp(11),dp(3),dp(11));
        TextView caption=label(cell,title,13,MUTED,0);
        caption.setSingleLine(true);
        caption.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        TextView value=label(cell,"—",24,color,3);
        value.setSingleLine(true);
        value.setAutoSizeTextTypeUniformWithConfiguration(13,25,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        TextView rating=label(cell,"—",13,INK,4);
        rating.setTypeface(bold);
        rating.setSingleLine(true);
        rating.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        value.setTag(rating);
        return value;
    }
    private void dashboard(){
        enabled=getPreferences(0).getBoolean("ping",false);
        monitor=new Monitor(this,this::displayMonitor);
        LinearLayout card=column(pages[0],12);
        style(card,HEADER,24,16);
        linkLabel=label(card,"",13,MUTED,0);
        LinearLayout row=new LinearLayout(this);
        add(card,row,15);
        pingText=metric(row,L.text("Интернет","Internet"),ACCENT);
        jitterText=metric(row,L.text("Скачки","Jitter"),INK);
        gatewayText=metric(row,L.text("Роутер","Router"),INK);
        graph=new Pulse(this,monitor);
        card.addView(graph,new LinearLayout.LayoutParams(-1,dp(150)));
        graphLegend=label(card,L.text("60 секунд     ·     ×  нет ответа     ·     —  нет данных","60 seconds     ·     ×  no reply     ·     —  no data"),12,MUTED,4);
        diagnosis=label(card,"",16,INK,12);
        toggle=button(card,"",ACCENT,v->{
            enabled=!enabled;
            getPreferences(0).edit().putBoolean("ping",enabled).apply();
            if(enabled)monitor.start();else monitor.stop();
            displayMonitor();
        });
        help(toggle,L.text("Как читать результаты","Reading the results"),L.text("Пинг — сколько времени сигнал идёт до сервера и обратно. Чем меньше миллисекунд, тем быстрее отклик.\n\nСкачки пинга называют джиттером. Чем они меньше, тем ровнее идут звонки и игры.\n\nДо роутера — проверка внутри дома. Если здесь всё хорошо, а пинг до интернета высокий, причина может быть за пределами квартиры. Оценки примерные.","Ping is the time a signal takes to reach the server and come back. Lower values mean faster responses.\n\nJitter measures changes in ping. Less jitter helps calls and games run smoothly.\n\nRouter ping checks the local connection. If that looks good but internet ping is high, the cause may be outside your home. Ratings are estimates."));
        label(card,L.text("Раз в секунду до 1.1.1.1 и роутера. Возможен расход мобильного трафика.","Once a second to 1.1.1.1 and your router. May use mobile data."),12,MUTED,10);
        LinearLayout stats=fold(0,L.text("Подробности проверки","Ping details"));
        label(stats,L.text("●  Интернет  /  1.1.1.1","●  Internet  /  1.1.1.1"),15,ACCENT,12);
        wanLine=label(stats,"",14,INK,4);
        label(stats,L.text("●  Роутер  /  Wi-Fi","●  Router  /  Wi-Fi"),15,INK,12);
        lanLine=label(stats,"",14,INK,4);
        label(stats,L.text("Скачки — разница между соседними замерами. Пропуски отмечены под графиком.","Jitter measures changes between consecutive readings. Missed replies appear below the graph."),13,MUTED,12);
        LinearLayout channel=fold(1,L.text("Насколько занят канал Wi-Fi","Wi-Fi channel usage"));
        airtime=label(channel,"",15,INK,6);
        help(button(channel,L.text("Обновить данные","Refresh"),MUTED,v->scan()),L.text("Загрузка канала","Channel usage"),L.text("Представьте очередь за правом говорить. Если канал часто занят, телефону приходится ждать. 80% означает, что роутер слышал передачу данных большую часть времени.\n\nВысокая загрузка может быть вызвана и вашими устройствами. Некоторые роутеры не сообщают этот показатель.","Imagine waiting for a turn to speak. On a busy channel your phone has to wait longer. At 80%, your router heard transmissions most of the time.\n\nYour own devices may account for heavy usage. Some routers do not report this value."));
        label(channel,L.text("Показываем данные роутера, если он их передаёт. Нужен Android 11 или новее.","Shown when reported by your router. Requires Android 11 or later."),13,MUTED,6);
        showAirtime();
        displayMonitor();
    }
    private void displayMonitor(){
        Latency a=monitor.internet,b=monitor.local;
        linkLabel.setText(monitor.running()?monitor.route+L.text("  ·  мс","  ·  ms"):L.text("Время отклика в миллисекундах","Response time in milliseconds"));
        pingText.setText(a.latest());gatewayText.setText(b.latest());
        jitterText.setText(a.pairs>0?Latency.fmt(a.jitter):"—");
        ((TextView)pingText.getTag()).setText(a.last()<0?"—":Quality.latency(a.last(),false));
        ((TextView)gatewayText.getTag()).setText(b.last()<0?"—":Quality.latency(b.last(),true));
        ((TextView)jitterText.getTag()).setText(a.pairs>0?Quality.jitter(a.jitter):"—");
        wanLine.setText(a.summary(false));lanLine.setText(b.summary(true));
        toggle.setText(monitor.running()?L.text("Остановить проверку","Stop monitoring"):L.text("Проверять пинг","Start ping"));
        topState.setText(monitor.running()?"●  "+a.latest()+L.text(" мс"," ms"):L.text("○  Пауза","○  Paused"));
        String msg;
        if(!monitor.running())msg=a.points.isEmpty()?L.text("Пока нет замеров","No readings yet"):L.text("Замеры остановлены","Monitoring stopped");
        else if(a.points.isEmpty())msg=L.text("Ожидание первого ответа…","Waiting for the first reply…");
        else if(a.last()==Latency.UNAVAILABLE)msg=L.text("Нет сети или телефон не может проверить пинг.","No network or ping unavailable.");
        else if(a.received==0)msg=L.text("Нет ответов. Попробуйте проверить отклик во вкладке «Тесты».","No replies. Try the response test under Tests.");
        else if(a.points.size()<10)msg=L.text("Собираем данные  ·  ","Collecting samples  ·  ")+a.points.size()+" / 10";
        else if(b.unstable())msg=L.text("Скачки до роутера. Проверьте сигнал и занятость эфира.","Router ping fluctuates. Check signal strength and channel usage.");
        else if(a.unstable())msg=b.received>=8?L.text("Задержка до интернета нестабильна. До роутера ровнее.","Internet ping fluctuates. Router ping is steadier."):L.text("Задержка до интернета нестабильна","Internet ping fluctuates");
        else if(a.pairs<4)msg=L.text("Мало последовательных ответов","Too few consecutive replies");
        else msg=a.average>100?L.text("Отклик ровный, но медленный","Steady but slow response"):L.text("Время отклика стабильное","Response time is stable");
        boolean data=!a.points.isEmpty();
        graph.setVisibility(data?View.VISIBLE:View.GONE);
        graphLegend.setVisibility(data?View.VISIBLE:View.GONE);
        diagnosis.setVisibility(data?View.VISIBLE:View.GONE);
        diagnosis.setText(msg);
        graph.invalidate();
    }
    private void readAirtime(){
        utilization=-1;
        if(Build.VERSION.SDK_INT>=30 && permitted()){
            try{
                WifiInfo info=wifi.getConnectionInfo();
                if(info!=null)for(ScanResult r:snapshot){
                    if(r.BSSID==null||!r.BSSID.equalsIgnoreCase(info.getBSSID()))continue;
                    for(ScanResult.InformationElement element:r.getInformationElements()){
                        if(element.getId()!=11)continue;
                        java.nio.ByteBuffer bytes=element.getBytes();
                        if(bytes.remaining()>=5){
                            utilization=Latency.busyPercent(bytes.get(bytes.position()+2));
                            utilizationAP=r.BSSID;
                            busyTime=r.timestamp/1000;
                            break;
                        }
                    }
                }
            }catch(SecurityException ignored){}
        }
        showAirtime();
    }
    private void showAirtime(){
        long age=Math.max(0,(SystemClock.elapsedRealtime()-busyTime)/1000);
        if(utilization<0)airtime.setText(snapshot.isEmpty()?L.text("Запустите поиск сетей для проверки.","Scan for networks to check."):L.text("Нет данных о загрузке от текущей точки доступа.","No channel usage data from this access point."));
        else airtime.setText(L.text("Канал занят на ","Channel usage ")+utilization+"%  ·  "+Quality.busy(utilization)+"\n"+(age>60?L.text("Данные устарели, обновите поиск","Outdated reading. Scan again."):L.text("Измерено ","Measured ")+age+L.text(" с назад"," s ago")));
    }
    private void renderTab(int index,boolean active){
        Button b=tabs[index];
        b.setBackground(null);b.setPadding(0,0,0,0);
        b.setSelected(active);
        int color=active?0xffffbf88:0xffe5e5e5;
        b.setTextColor(color);
        b.setCompoundDrawables(null,new TabIcon(index==5?7:index,color,dp(25)),null,null);
        b.setCompoundDrawablePadding(dp(2));
    }

    private void cancelTest() {
        if(job!=null) {
            abortTest.setVisibility(View.GONE);
            download.setVisibility(View.GONE);
            job.stop();
            job=null;
            testResult.setText(L.text("Тест остановлен","Test stopped"));
        }
    }
    private void startTest(boolean full) {
        if(job!=null) return;
        android.net.Network network=cm.getActiveNetwork();
        if(network==null){ testResult.setText(L.text("Нет активной сети","No active network"));return; }
        abortTest.setVisibility(View.VISIBLE);
        download.setProgress(0);
        download.setVisibility(full?View.VISIBLE:View.GONE);
        SpeedTest task=job=new SpeedTest();
        testResult.setText(L.text("Идёт измерение…","Measuring…"));
        new Thread(()->{
            String value=task.run(network,full,percent->handler.post(()->{
                if(job==task){
                    download.setProgress(percent,true);
                    testResult.setText(L.text("Загрузка   ","Downloading   ")+percent+"%");
                }
            }));
            handler.post(()->{if(job==task){job=null;download.setVisibility(View.GONE);abortTest.setVisibility(View.GONE);testResult.setText(value);}});
        }).start();
    }
    private final Runnable tick=new Runnable() {
        public void run() {
            update();
            handler.postDelayed(this,1000);
        }
    };
    private void update() {
        if(shown==3)routerStatus();
        nav.refreshGlass();
        long now=SystemClock.elapsedRealtime(),r=android.net.TrafficStats.getTotalRxBytes(),t=android.net.TrafficStats.getTotalTxBytes();
        traffic.setText(rx>=0 && tx>=0 && r>=rx && t>=tx && now>lastTime ?
            String.format(Locale.getDefault(),L.text("↓  %.2f Мбит/с     ↑  %.2f Мбит/с","↓  %.2f Mbps     ↑  %.2f Mbps"),(r-rx)*0.008/(now-lastTime),(t-tx)*0.008/(now-lastTime)):L.text("Ожидание данных…","Waiting for data…"));
        rx=r;tx=t;lastTime=now;
        android.net.Network net=cm.getActiveNetwork();
        android.net.NetworkCapabilities cap=net==null?null:cm.getNetworkCapabilities(net);
        android.net.LinkProperties lp=net==null?null:cm.getLinkProperties(net);
        String mode=cap==null?L.text("Нет сети","Offline"):cap.hasTransport(TRANSPORT_VPN)?"VPN":cap.hasTransport(TRANSPORT_WIFI)?"Wi-Fi":cap.hasTransport(TRANSPORT_CELLULAR)?L.text("Мобильная сеть","Mobile data"):cap.hasTransport(TRANSPORT_ETHERNET)?"Ethernet":L.text("Другая сеть","Other network");
        connection.setText(mode+(cap==null?"":cap.hasCapability(NET_CAPABILITY_VALIDATED)?L.text("  ·  Интернет доступен","  ·  Online"):cap.hasCapability(NET_CAPABILITY_CAPTIVE_PORTAL)?L.text("  ·  Требуется вход","  ·  Sign-in needed"):L.text("  ·  Интернет не подтверждён","  ·  Internet unconfirmed")));
        StringBuilder s=new StringBuilder(L.text("Активная сеть   ","Active network   ")+mode);
        if(cap!=null) s.append(cap.hasCapability(NET_CAPABILITY_NOT_METERED)?L.text("\nСеть без тарификации по данным ОС","\nUnmetered network"):L.text("\nВозможна тарификация","\nData charges may apply"));
        if(lp!=null) {
            s.append(L.text("\nИнтерфейс   ","\nInterface   ")).append(lp.getInterfaceName());
            for(android.net.LinkAddress a:lp.getLinkAddresses()) s.append("\nIP   ").append(a);
            for(android.net.RouteInfo route:lp.getRoutes()) if(route.isDefaultRoute() && route.getGateway()!=null) s.append(L.text("\nАдрес роутера   ","\nRouter address   ")).append(route.getGateway().getHostAddress());
            for(java.net.InetAddress a:lp.getDnsServers()) s.append("\nDNS   ").append(a.getHostAddress());
            s.append(L.text("\nЧастный DNS   ","\nPrivate DNS   ")).append(lp.isPrivateDnsActive()?L.text("включён","on"):L.text("выключен","off"));
            if(lp.getMtu()>0) s.append("\nMTU   ").append(lp.getMtu());
        }
        WifiInfo info=null;
        try { if(wifi!=null && wifi.isWifiEnabled()) info=wifi.getConnectionInfo(); }
        catch(SecurityException ignored) {}
        currentSignal=info==null || info.getSupplicantState()!=SupplicantState.COMPLETED ? -127 : info.getRssi();
        dial.setSignal(currentSignal<0?currentSignal:-127);
        if(currentSignal>-127 && currentSignal<0) {
            String id=info.getSSID()+"/"+info.getFrequency();
            if(!id.equals(previous)) chart.clear();
            previous=id;
            chart.record(currentSignal);
            signalNow.setText(L.text("Сигнал Wi-Fi  ·  ","Wi-Fi signal  ·  ")+Quality.signal(currentSignal));
            if(!"<unknown ssid>".equals(info.getSSID())) s.append("\nWi-Fi   ").append(info.getSSID());
            s.append("\n").append(Metrics.radio(info.getFrequency()));
            if(info.getLinkSpeed()>0) s.append(L.text("\nСвязь с роутером   ","\nRouter link   ")).append(info.getLinkSpeed()).append(L.text(" Мбит/с  ·  "," Mbps  ·  ")).append(Quality.speed(info.getLinkSpeed()));
        } else {
            currentSignal=-127;
            signalNow.setText(L.text("Нет данных Wi-Fi","No Wi-Fi data"));
            chart.clear();
        }
        if(utilization>=0 && (info==null || !utilizationAP.equalsIgnoreCase(info.getBSSID())))utilization=-1;
        showAirtime();
        if(shown==4) pushSample(currentSignal);
        range.setText(chart.range());
        if(!details.getText().toString().equals(s.toString())) details.setText(s);
    }

    private boolean permitted() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
    }

    private void settings(String message,String action) {
        status.setText(message);
        results.removeAllViews();
        button(results,L.text("Открыть настройки","Open settings"),ACCENT,v -> {
            Intent i = new Intent(action);
            if (action.equals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS))
                i.setData(android.net.Uri.parse("package:"+getPackageName()));
            try { startActivity(i); }
            catch (ActivityNotFoundException e) { status.setText(L.text("Откройте настройки телефона вручную.","Open your phone settings manually.")); }
        });
    }

    private void scan() {
        results.removeAllViews();
        if (wifi==null || !wifi.isWifiEnabled()) {
            settings(L.text("Включите Wi-Fi и повторите поиск.","Turn on Wi-Fi and scan again."),Settings.ACTION_WIFI_SETTINGS);
            return;
        }
        if (!permitted()) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},1);
            return;
        }
        if (!getSystemService(LocationManager.class).isLocationEnabled()) {
            settings(L.text("Включите геолокацию и повторите поиск.","Turn on location and scan again."),Settings.ACTION_LOCATION_SOURCE_SETTINGS);
            return;
        }
        status.setText(L.text("Идёт поиск сетей…","Scanning for networks…"));
        waiting=true;
        refresh.setEnabled(false);
        try {
            if (wifi.startScan()) handler.postDelayed(timeout,12000);
            else showResults(false);
        } catch (SecurityException e) { denied(); }
    }

    @Override public void onRequestPermissionsResult(int code,String[] names,int[] grants) {
        super.onRequestPermissionsResult(code,names,grants);
        if (code==1) {
            if (permitted()) scan();
            else denied();
        }
    }

    private void finishScan() {
        waiting=false;
        handler.removeCallbacks(timeout);
        refresh.setEnabled(true);
        refresh.setText(L.text("Обновить список","Refresh list"));
    }

    private void denied() {
        finishScan();
        settings(L.text("Для поиска разрешите точное местоположение в настройках приложения.","Allow precise location in app settings to scan for Wi-Fi."),Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
    }

    private void showResults(boolean updated) {
        finishScan();
        results.removeAllViews();
        try {
            List<ScanResult> list = new ArrayList<>(wifi.getScanResults());
            list.sort((a,b) -> Integer.compare(b.level,a.level));
            status.setText((updated ? L.text("Точек доступа рядом: ","Access points nearby: ") : L.text("Прошлый поиск · сетей: ","Previous scan · networks: "))+list.size()+
                (updated ? "" : L.text(". Повторите поиск позже.",". Try again later.")));
            snapshot=list;
            readAirtime();
            filter=0;
            render();
        } catch (SecurityException e) { denied(); }
    }
    private void render() {
        results.removeAllViews();
        String[] bands={L.text("Все диапазоны","All bands"),L.text("2,4","2.4"),"5","6"};
        button(results,L.text("Диапазон  ·  ","Band  ·  ")+bands[filter]+(filter==0?"":L.text(" ГГц"," GHz"))+"  ›",0xffbcbcbc,v->{filter=(filter+1)%bands.length;render();});
        button(results,byFrequency?L.text("Порядок  ·  по частоте  ›","Sort by frequency  ›"):L.text("Порядок  ·  по сигналу  ›","Sort by signal  ›"),0xffbcbcbc,v->{byFrequency=!byFrequency;render();});
        ArrayList<ScanResult> list=new ArrayList<>();
        TreeMap<Integer,Integer> counts=new TreeMap<>();
        for(ScanResult r:snapshot) {
            if(filter!=0 && !bands[filter].equals(Metrics.band(r.frequency))) continue;
            list.add(r);
            counts.put(r.frequency,counts.getOrDefault(r.frequency,0)+1);
        }
        list.sort((a,b)->byFrequency?Integer.compare(a.frequency,b.frequency):Integer.compare(b.level,a.level));
        if(list.isEmpty()) label(results,L.text("В этом диапазоне нет результатов.","No results for this band."),15,MUTED,12);
        else {
            LinearLayout channels=column(results,12);
            style(channels,HEADER,18,16);
            label(channels,L.text("Основные каналы","Primary channels"),19,INK,0);
            label(channels,L.text("Сколько точек Wi-Fi используют каждый канал. Их количество не показывает, насколько занят канал.","Number of access points on each channel. This count does not measure channel usage."),14,MUTED,4);
            for(int f:counts.keySet()) {
                int ch=Metrics.channel(f);
                label(channels,Metrics.band(f)+L.text(" ГГц    ·    "," GHz    ·    ")+(ch<0?f+L.text(" МГц"," MHz"):L.text("Канал ","Channel ")+ch)+"    ×    "+counts.get(f),15,ACCENT,6);
            }
            label(results,L.text("Точки доступа  ·  ","Access points  ·  ")+list.size(),20,INK,16);
        }
            for (ScanResult r:list) {
                LinearLayout item = column(results,10);
                style(item,SURFACE,16,16);
                label(item,TextUtils.isEmpty(r.SSID) ? L.text("Скрытая сеть","Hidden network") : r.SSID,18,INK,0);
                label(item,Quality.signal(r.level)+"  ·  "+r.level+L.text(" дБм\n"," dBm\n")+Diagnostics.security(r.capabilities)+"  ·  "+Metrics.radio(r.frequency),14,MUTED,5);
                ProgressBar signal = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
                signal.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff393939));
                signal.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
                signal.setProgress(WifiManager.calculateSignalLevel(r.level,101));
                add(item,signal,8);
            }
    }
    @Override protected void onStart() {
        super.onStart();
        sky.play(true);
        if(enabled)monitor.start();
        rx=-1; handler.post(tick);
        IntentFilter filter = new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
        if (Build.VERSION.SDK_INT>=33) registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver,filter);
    }

    @Override protected void onStop() {
        pushSample(-127);
        monitor.stop();
        unregisterReceiver(receiver);
        handler.removeCallbacks(tick); cancelTest(); chart.clear();
        sky.play(false);
        if (waiting) {
            finishScan();
            status.setText(L.text("Поиск прерван. Нажмите «Обновить список».","Scan interrupted. Tap Refresh list."));
        }
        super.onStop();
    }
}




