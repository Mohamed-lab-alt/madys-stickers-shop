package com.mady.stickersshop;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    static final String REPO="Mohamed-lab-alt/madys-stickers-shop";
    static final String VERSION="v4.2.0";
    static final int READY=15, CUSTOM=20;
    static final int PINK=0xFFFF2D78, PURPLE=0xFF7A4FD0, GOLD=0xFFFFC531, GREEN=0xFF25D366, TEAL=0xFF00C2A8, CORAL=0xFFFF6B4A;
    // theme (dark default, light toggle)
    boolean dark=true;
    int BG,CARD,INK,MUT,SURF,CHIP;
    void applyTheme(){ if(dark){BG=0xFF160B2E;CARD=0xFFFFFFFF;INK=0xFF241547;MUT=0xFFD8CCFF;SURF=0xFF241547;CHIP=0xFF3A2470;}
        else{BG=0xFFF6F1FF;CARD=0xFFFFFFFF;INK=0xFF241547;MUT=0xFF6B5B9E;SURF=0xFFFFFFFF;CHIP=0xFFE7DEFF;} }
    LinearLayout content, bottomNav, root;
    JSONArray items=new JSONArray();
    Map<Integer,Integer> cart=new LinkedHashMap<>();
    Set<Integer> favs=new HashSet<>();
    String query="", category="الكل", sort="الافتراضي", coupon="", screen="splash";
    JSONObject detailObj=null; String chatCode=""; boolean chatAsAdmin=false; ScrollView scrollView=null; Bitmap heroBmp=null;
    static boolean cartNotified=false, updateChecked=false, permAsked=false;
    int tab=0, onboardPage=0;
    SharedPreferences prefs;
    Map<String,Bitmap> bmpCache=new HashMap<>();

    int accentGold(){return dark?GOLD:0xFFB45309;}
    void scrollTop(){if(scrollView!=null)scrollView.post(()->scrollView.scrollTo(0,0));}
    LinearLayout.LayoutParams gridLP(){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));return lp;}
    int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
    GradientDrawable round(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
    GradientDrawable grad(int a,int b,int r){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});g.setCornerRadius(dp(r));return g;}
    TextView tv(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);t.setLineSpacing(0,1.05f);return t;}
    Button btn(String s,int bg){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setBackground(grad(bg,bg==PINK?0xFF7C3AED:bg==PURPLE?PINK:bg,16));b.setElevation(dp(3));b.setAllCaps(false);b.setTextSize(14);b.setTypeface(Typeface.DEFAULT_BOLD);b.setPadding(dp(10),dp(6),dp(10),dp(6));b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);pressFx(b);return b;}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);return l;}
    void add(View parent,View v,int w,int h,int m){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(w,h);lp.setMargins(dp(m),dp(m),dp(m),dp(m));((LinearLayout)parent).addView(v,lp);}
    // animations
    void pressFx(View v){v.setOnTouchListener((view,ev)->{ if(ev.getAction()==MotionEvent.ACTION_DOWN)view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start();
        else if(ev.getAction()==MotionEvent.ACTION_UP||ev.getAction()==MotionEvent.ACTION_CANCEL)view.animate().scaleX(1f).scaleY(1f).setDuration(140).setInterpolator(new OvershootInterpolator(2f)).start();
        return false;});}
    void fadeIn(View v,int delay){v.setAlpha(0f);v.setTranslationY(dp(24));
        v.animate().alpha(1f).translationY(0).setStartDelay(delay).setDuration(380).setInterpolator(new DecelerateInterpolator()).start();}
    void pop(View v){v.animate().scaleX(1.35f).scaleY(1.35f).setDuration(120).withEndAction(()->
        v.animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(new OvershootInterpolator(3f)).start()).start();}

    protected void onCreate(Bundle b){super.onCreate(b);
        prefs=getSharedPreferences("shop",MODE_PRIVATE);
        dark=prefs.getBoolean("dark",true); applyTheme();
        loadState(); loadCatalog(); setupNotifications();
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if(b!=null){ tab=b.getInt("tab",0); category=b.getString("category","الكل"); query=b.getString("query","");
            sort=b.getString("sort","الافتراضي"); if(sort.equals("الأحدث"))sort="الافتراضي"; if(sort.equals("الأقدم"))sort="عكسي";
            screen=b.getString("screen","splash"); onboardPage=b.getInt("onboardPage",0);
            int did=b.getInt("detailId",0);
            for(int i=0;i<items.length();i++){JSONObject x=items.optJSONObject(i);if(x!=null&&x.optInt("id")==did)detailObj=x;}
            if(screen.equals("onboard")){showOnboarding();return;}
            if(!screen.equals("splash")&&prefs.getBoolean("onboarded",false)){buildMain();return;} }
        showSplash();
    }
    protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);
        b.putInt("tab",tab);b.putString("category",category);b.putString("query",query);b.putString("sort",sort);
        b.putString("screen",screen);b.putInt("onboardPage",onboardPage);
        b.putInt("detailId",detailObj!=null?detailObj.optInt("id"):0);}
    public void onBackPressed(){
        if(screen.equals("chat")){if(chatAsAdmin)showAdmin();else{tab=4;buildNav();showOrders();}scrollTop();}
        else if(screen.equals("detail")||screen.equals("admin")||tab!=0){tab=0;buildNav();showHome();scrollTop();}
        else super.onBackPressed();}
    void showSplash(){ LinearLayout s=col(); s.setGravity(Gravity.CENTER); s.setBackground(grad(0xFF2A1065,PINK,0));
        TextView logo=tv("⭐",84,Color.WHITE,false); logo.setGravity(Gravity.CENTER);
        TextView name=tv("Mady's stickers SL",30,Color.WHITE,true); name.setGravity(Gravity.CENTER);
        TextView sub=tv("ستيكراتك المفضلة • 4 سم",16,0xFFFFE3EF,false); sub.setGravity(Gravity.CENTER);
        ProgressBar pb=new ProgressBar(this); pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        s.addView(logo); s.addView(name); s.addView(sub);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(46),dp(46)); lp.setMargins(0,dp(26),0,0); lp.gravity=Gravity.CENTER; s.addView(pb,lp);
        setContentView(s);
        logo.setScaleX(0f); logo.setScaleY(0f);
        logo.animate().scaleX(1f).scaleY(1f).rotation(360f).setDuration(750).setInterpolator(new OvershootInterpolator(1.6f)).start();
        fadeIn(name,250); fadeIn(sub,420);
        new Handler(Looper.getMainLooper()).postDelayed(()->{
            if(isFinishing()||isDestroyed())return;
            if(!prefs.getBoolean("onboarded",false)) showOnboarding(); else buildMain();
        },1500);
    }
    void showOnboarding(){ screen="onboard"; int count=items.length()>0?items.length():23; String[][] pages={
        {"🛍️","أهلًا بيك في Mady's stickers SL",count+" تصميم جاهز بـ15 جنيه، مقاس 4 سم، واستلام قريب منك."},
        {"🎨","صمم ستيكرك الخاص","أي شخصية أو صورة أو اسم — طلب خاص بـ20 جنيه بس."},
        {"💬","اطلب واتساب وتتبع طلبك","أكد الطلب من التطبيق، وتابع حالته خطوة بخطوة لحد الاستلام."}};
        String[] p=pages[onboardPage];
        LinearLayout s=col(); s.setBackgroundColor(BG); s.setPadding(dp(26),dp(40),dp(26),dp(26)); s.setGravity(Gravity.CENTER);
        TextView icon=tv(p[0],92,Color.WHITE,false); icon.setGravity(Gravity.CENTER);
        TextView title=tv(p[1],25,dark?Color.WHITE:INK,true); title.setGravity(Gravity.CENTER);
        TextView body=tv(p[2],16,MUT,false); body.setGravity(Gravity.CENTER);
        LinearLayout dots=row(); dots.setGravity(Gravity.CENTER);
        for(int i=0;i<pages.length;i++){TextView d=tv(i==onboardPage?"●":"○",18,i==onboardPage?PINK:MUT,true);dots.addView(d);}
        Button next=btn(onboardPage==pages.length-1?"يلا نبدأ 🚀":"التالي ›",PINK);
        next.setOnClickListener(v->{ if(onboardPage<pages.length-1){onboardPage++;showOnboarding();}
            else{prefs.edit().putBoolean("onboarded",true).apply();buildMain();} });
        Button skip=btn("تخطي",CHIP); if(!dark)skip.setTextColor(INK);
        skip.setOnClickListener(v->{prefs.edit().putBoolean("onboarded",true).apply();buildMain();});
        s.addView(icon); s.addView(title); s.addView(body);
        LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(-2,-2); dl.setMargins(0,dp(22),0,dp(10)); dl.gravity=Gravity.CENTER; s.addView(dots,dl);
        add(s,next,-1,dp(56),4); add(s,skip,-1,dp(48),4);
        setContentView(s); fadeIn(icon,0); fadeIn(title,120); fadeIn(body,220);
        icon.animate().translationY(-dp(10)).setDuration(650).setInterpolator(new AccelerateDecelerateInterpolator())
            .withEndAction(()->icon.animate().translationY(0).setDuration(650).start()).start();
    }
    void buildMain(){ root=col(); root.setBackgroundColor(BG);
        scrollView=new ScrollView(this); content=col(); content.setPadding(dp(10),dp(8),dp(10),dp(20));
        scrollView.addView(content); root.addView(scrollView,new LinearLayout.LayoutParams(-1,0,1));
        bottomNav=row(); bottomNav.setBackgroundColor(SURF); bottomNav.setPadding(dp(2),dp(4),dp(2),dp(6)); bottomNav.setElevation(dp(10));
        root.addView(bottomNav,new LinearLayout.LayoutParams(-1,dp(68)));
        setContentView(root); buildNav();
        if(screen.equals("detail")&&detailObj!=null)showDetail(detailObj);
        else if(screen.equals("chat")&&!chatCode.isEmpty())showChat(chatCode,chatAsAdmin);
        else if(screen.equals("admin")&&isAdminDevice())showAdmin();
        else if(screen.equals("categories")||screen.equals("favorites")||screen.equals("cart")||screen.equals("orders")||screen.equals("custom"))route(tab);
        else showHome();
        checkUpdate();
        if(!permAsked){permAsked=true;
            if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},1);}
        if(!cartNotified&&cartCount()>0){cartNotified=true;notifyUser(7,"سلتك مستنياك 🛒","عندك "+cartCount()+" ستيكر في السلة = "+cartTotal()+" جنيه. أكمل الطلب واتساب!");}
    }
    // notifications
    void setupNotifications(){ NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26){ NotificationChannel ch=new NotificationChannel("shop","Mady's stickers SL",NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("طلبات وعروض الستيكرات"); nm.createNotificationChannel(ch); }
    }
    void notifyUser(int id,String title,String body){ try{
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
        if(id==0||id==Integer.MIN_VALUE)id=1; else id=Math.abs(id);
        Intent open=new Intent(this,MainActivity.class); open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi=PendingIntent.getActivity(this,id,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder nb=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"shop"):new Notification.Builder(this);
        nb.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(body)
          .setStyle(new Notification.BigTextStyle().bigText(body)).setContentIntent(pi).setAutoCancel(true);
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(id,nb.build());
    }catch(Exception ignored){} }
    void loadState(){try{JSONObject o=new JSONObject(prefs.getString("cart","{}"));Iterator<String> k=o.keys();while(k.hasNext()){String s=k.next();
            int id=Integer.parseInt(s),q=o.getInt(s);if(id>0&&q>0)cart.put(id,Math.min(q,99));}}catch(Exception ignored){}
        for(String s:prefs.getString("favs","").split(","))try{if(!s.isEmpty()){int id=Integer.parseInt(s);if(id>0&&favs.size()<500)favs.add(id);}}catch(Exception ignored){}
        coupon=prefs.getString("coupon","");
        if(!coupon.equals("MADY10")&&!coupon.equals("SL20")&&!coupon.equals("FIRST5"))coupon="";}
    void saveState(){try{JSONObject o=new JSONObject();for(Map.Entry<Integer,Integer> e:cart.entrySet())o.put(""+e.getKey(),e.getValue());
        StringBuilder f=new StringBuilder();for(int i:favs)f.append(i).append(",");
        prefs.edit().putString("cart",o.toString()).putString("favs",f.toString()).putString("coupon",coupon).apply();}catch(Exception ignored){} buildNav();}
    int cartCount(){int n=0;for(int v:cart.values())n+=v;return n;}
    int discountPct(){ if(coupon.equals("MADY10"))return 10; if(coupon.equals("SL20"))return 20; if(coupon.equals("FIRST5"))return 5; return 0; }
    int priceOf(JSONObject o){int pr=o!=null?o.optInt("price",READY):READY;return Math.max(1,Math.min(pr,500));}
    int priceOfId(int id){for(int i=0;i<items.length();i++){JSONObject x=items.optJSONObject(i);if(x!=null&&x.optInt("id")==id)return priceOf(x);}return READY;}
    boolean addToCart(int id){int q=cart.getOrDefault(id,0);if(q>=99){Toast.makeText(this,"ده أقصى عدد للتصميم الواحد (99)",Toast.LENGTH_SHORT).show();return false;}
        cart.put(id,q+1);saveState();return true;}
    int cartSubtotal(){int t=0;for(Map.Entry<Integer,Integer> e:cart.entrySet())t+=e.getValue()*priceOfId(e.getKey());return t;}
    int cartTotal(){return cartSubtotal()-(cartSubtotal()*discountPct()/100);}

    void buildNav(){if(bottomNav==null)return;bottomNav.removeAllViews();
        String[] icons={"🏠","🧭","❤️","🛒","📦","✨"};String[] names={"الرئيسية","تصنيفات","المفضلة","السلة","طلباتي","خاص"};
        for(int i=0;i<6;i++){final int idx=i;LinearLayout cell=col();cell.setGravity(Gravity.CENTER);pressFx(cell);
            String label=icons[i]+"\n"+names[i]+(i==3&&cartCount()>0?" ("+cartCount()+")":"");
            TextView t=tv(label,10,tab==i?accentGold():(dark?MUT:INK),tab==i);cell.setContentDescription(names[i]);t.setGravity(Gravity.CENTER);cell.addView(t);
            if(tab==i)cell.setBackground(round(CHIP,14));
            cell.setOnClickListener(v->{tab=idx;buildNav();route(idx);});
            bottomNav.addView(cell,new LinearLayout.LayoutParams(0,-1,1));}
    }
    void route(int idx){ tab=idx; if(idx==0)showHome();else if(idx==1)showCategories();else if(idx==2)showFavorites();
        else if(idx==3)showCart();else if(idx==4)showOrders();else showCustom(); scrollTop(); }
    JSONArray cleanItems(JSONArray a){JSONArray out=new JSONArray();Set<Integer> seen=new HashSet<>();
        for(int i=0;i<a.length()&&out.length()<200;i++){JSONObject o=a.optJSONObject(i);
            if(o==null||o.optInt("id")<=0||o.optString("img").isEmpty()||!seen.add(o.optInt("id")))continue;out.put(o);}return out;}
    void loadCatalog(){try{items=cleanItems(new JSONObject(readAsset("catalog.json")).getJSONArray("items"));}catch(Exception ignored){}
        new Thread(()->{try{JSONArray a=cleanItems(new JSONObject(http("https://raw.githubusercontent.com/"+REPO+"/main/catalog.json")).getJSONArray("items"));
            if(a.length()>0)runOnUiThread(()->{if(isFinishing()||isDestroyed())return;items=a;
                if(content!=null&&(screen.equals("home")||screen.equals("favorites")||screen.equals("categories")))route(tab);});}catch(Exception ignored){}}).start();}
    String readAsset(String n)throws Exception{ByteArrayOutputStream o=new ByteArrayOutputStream();
        try(InputStream i=getAssets().open(n)){byte[] buf=new byte[8192];int r;while((r=i.read(buf))>0)o.write(buf,0,r);}return o.toString("UTF-8");}
    String http(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();
        c.setConnectTimeout(6000);c.setReadTimeout(6000);c.setRequestProperty("User-Agent","MadysStickersSL");
        try{int code=c.getResponseCode();if(code<200||code>=300)throw new IOException("HTTP "+code);
            ByteArrayOutputStream o=new ByteArrayOutputStream();
            try(InputStream i=c.getInputStream()){byte[] buf=new byte[8192];int r;while((r=i.read(buf))>0){o.write(buf,0,r);if(o.size()>2000000)throw new IOException("too big");}}
            return o.toString("UTF-8");}finally{c.disconnect();}}
    Bitmap decodeAsset(String p,int maxDim){try{
        byte[] raw=android.util.Base64.decode(readAsset(p).trim(),android.util.Base64.DEFAULT);
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(raw,0,raw.length,bounds);
        int sample=1;while(bounds.outWidth/(sample*2)>=maxDim||bounds.outHeight/(sample*2)>=maxDim)sample*=2;
        BitmapFactory.Options opt=new BitmapFactory.Options();opt.inSampleSize=sample;
        return BitmapFactory.decodeByteArray(raw,0,raw.length,opt);}catch(Exception e){return null;}}
    Bitmap bitmap(JSONObject o){try{int id=o.getInt("id");String p=o.getString("img");
        if(p.contains("..")||p.startsWith("/")||p.contains("://"))return null;
        if(p.endsWith(".jpg"))p=p.substring(0,p.length()-4)+".b64";
        String key=id+"|"+p;Bitmap cached=bmpCache.get(key);if(cached!=null)return cached;
        Bitmap bm=decodeAsset(p,512);if(bm!=null)bmpCache.put(key,bm);return bm;}catch(Exception e){return null;}}
    String catOf(int id){if(id<=6)return "الأكثر طلبًا";if(id<=12)return "أنمي";if(id<=18)return "كيوت";return "مميز ⭐";}
    String norm(String s){if(s==null)return "";StringBuilder b=new StringBuilder();
        for(char ch:s.toLowerCase(Locale.ROOT).toCharArray()){
            if(ch>='٠'&&ch<='٩')ch=(char)('0'+(ch-'٠'));
            else if(ch>='۰'&&ch<='۹')ch=(char)('0'+(ch-'۰'));
            else if(ch=='ة')ch='ه'; else if(ch=='ى'||ch=='ئ')ch='ي';
            else if(ch=='إ'||ch=='أ'||ch=='آ')ch='ا'; else if(ch=='ؤ')ch='و';
            else if(ch=='ـ'||(ch>='ً'&&ch<='ٟ'))continue;
            b.append(ch);}
        return b.toString().replaceAll("\\s+"," ").trim();}
    List<JSONObject> filtered(){List<JSONObject> out=new ArrayList<>();String q=norm(query);
        for(int i=0;i<items.length();i++){try{JSONObject o=items.getJSONObject(i);
            if(!category.equals("الكل")&&!catOf(o.getInt("id")).equals(category))continue;
            if(!q.isEmpty()&&!norm(o.optString("name")+" "+o.getInt("id")+" "+catOf(o.getInt("id"))).contains(q))continue;
            out.add(o);}catch(Exception ignored){}}
        if(sort.equals("عكسي"))Collections.reverse(out);
        if(sort.equals("المفضلة أولًا"))out.sort((a,b)->Boolean.compare(favs.contains(b.optInt("id")),favs.contains(a.optInt("id"))));
        return out;}
    // reviews (local, placeholder seeds clearly labelled)
    JSONArray reviewsFor(int id){ try{return new JSONArray(prefs.getString("reviews_"+id,"[]"));}catch(Exception e){return new JSONArray();} }
    float ratingFor(int id){ JSONArray r=reviewsFor(id); if(r.length()==0)return 4.5f+(id%5)*0.1f;
        float s=0;int n=0;for(int i=0;i<r.length();i++){JSONObject x=r.optJSONObject(i);if(x!=null){s+=Math.max(1,Math.min(5,x.optInt("stars",5)));n++;}}return n==0?4.5f:s/n; }
    String stars(float r){int f=Math.max(0,Math.min(5,Math.round(r)));StringBuilder s=new StringBuilder();for(int i=0;i<5;i++)s.append(i<f?"★":"☆");return s.toString();}

    void header(){LinearLayout h=row();h.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles=col();TextView shopTitle=tv("Mady's stickers SL ⭐",20,dark?Color.WHITE:INK,true);shopTitle.setOnLongClickListener(v->{claimAdmin();return true;});titles.addView(shopTitle);
        titles.addView(tv("ستيكراتك المفضلة • 4 سم • استلام قريب",11,MUT,false));
        h.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
        Button theme=btn(dark?"☀️":"🌙",CHIP); if(!dark)theme.setTextColor(INK);
        theme.setOnClickListener(v->{dark=!dark;prefs.edit().putBoolean("dark",dark).apply();applyTheme();buildMain();});
        if(isAdminDevice()){Button adm=btn("🔐",CHIP);adm.setOnClickListener(v->showAdmin());h.addView(adm,new LinearLayout.LayoutParams(dp(48),dp(48)));}
        h.addView(theme,new LinearLayout.LayoutParams(dp(48),dp(48)));
        Button cartB=btn("🛒 "+cartCount(),PINK);cartB.setOnClickListener(v->{tab=3;buildNav();showCart();scrollTop();});
        LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(dp(68),dp(48));cl.setMargins(dp(6),0,0,0);h.addView(cartB,cl);
        content.addView(h);
        if(!screen.equals("home"))return;
        EditText search=new EditText(this);search.setHint("🔍 دور على ستيكر أو رقم أو تصنيف…");search.setText(query);
        search.setTextColor(INK);search.setHintTextColor(0xFF8A7BB8);search.setBackground(round(Color.WHITE,18));search.setPadding(dp(12),dp(8),dp(12),dp(8));search.setSingleLine(true);search.setSelection(query.length());
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable s){query=s.toString().trim();renderGridOnly();}});
        add(content,search,-1,dp(48),4);
    }
    LinearLayout gridHolder;
    void hero(){LinearLayout hero=col();hero.setBackground(grad(0xFF5B21B6,PINK,20));hero.setPadding(dp(6),dp(6),dp(6),dp(8));hero.setElevation(dp(6));
        if(heroBmp==null){heroBmp=decodeAsset("promo-canva.b64",1024);if(heroBmp==null)heroBmp=decodeAsset("banner.b64",1024);}
        try{Bitmap bm=heroBmp;if(bm==null)throw new Exception("no banner");
            ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);iv.setImageBitmap(bm);iv.setContentDescription("عرض Mady's stickers SL");
            iv.setBackground(round(Color.WHITE,16));hero.addView(iv,new LinearLayout.LayoutParams(-1,dp(170)));}catch(Exception ignored){
            hero.addView(tv("✨ كوليكشن الستيكرات وصل",19,Color.WHITE,true));}
        Button b=btn("اطلب تصميمك الخاص 🎨 • كوبون MADY10 خصم 10%",0xFF241547);b.setOnClickListener(v->{tab=5;buildNav();showCustom();scrollTop();});
        add(hero,b,-1,dp(44),3);add(content,hero,-1,-2,4);fadeIn(hero,60);}
    void chips(){HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r=row();String[] cats={"الكل","الأكثر طلبًا","أنمي","كيوت","مميز ⭐"};
        for(String c:cats){Button b=btn(c,category.equals(c)?PINK:CHIP);if(!dark&&!category.equals(c))b.setTextColor(INK);
            b.setOnClickListener(v->{category=c;showHome();});
            b.setTextSize(13);b.setSingleLine(true);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(38));lp.setMargins(dp(3),dp(3),dp(3),dp(3));r.addView(b,lp);}
        r.setPadding(dp(2),0,dp(2),0);hs.setClipToPadding(false);hs.addView(r);content.addView(hs);
        LinearLayout sr=row();sr.setGravity(Gravity.CENTER_VERTICAL);
        sr.addView(tv("الترتيب:",14,MUT,true),new LinearLayout.LayoutParams(-2,-2));
        for(String s:new String[]{"الافتراضي","عكسي","المفضلة أولًا"}){Button b=btn(s,sort.equals(s)?PURPLE:CHIP);b.setTextSize(12);b.setSingleLine(true);
            if(!dark&&!sort.equals(s))b.setTextColor(INK);
            b.setOnClickListener(v->{sort=s;showHome();});LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(34));lp.setMargins(dp(2),dp(2),dp(2),dp(2));sr.addView(b,lp);}
        content.addView(sr);}
    void showHome(){tab=0;screen="home";content.removeAllViews();header();hero();
        LinearLayout perks=row();
        for(String p:new String[]{"💵 15 جنيه","📏 4 سم","🤝 استلام قريب","🎟️ MADY10"}){TextView t=tv(p,11,dark?Color.WHITE:INK,true);t.setGravity(Gravity.CENTER);t.setBackground(round(CHIP,14));t.setPadding(dp(2),dp(7),dp(2),dp(7));t.setSingleLine(true);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));perks.addView(t,lp);}
        content.addView(perks);
        LinearLayout promo=row();promo.setBackground(grad(CORAL,GOLD,18));promo.setPadding(dp(12),dp(10),dp(12),dp(10));promo.setGravity(Gravity.CENTER_VERTICAL);promo.setElevation(dp(5));
        LinearLayout pt=col();pt.addView(tv("🔥 عرض الإطلاق",16,Color.WHITE,true));pt.addView(tv("كوبون MADY10 = خصم 10% على الجاهز",13,Color.WHITE,false));
        promo.addView(pt,new LinearLayout.LayoutParams(0,-2,1));
        Button pb2=btn("استخدمه",0xFF241547);pb2.setOnClickListener(v->{coupon="MADY10";saveState();Toast.makeText(this,"اتفعّل MADY10 🎟️",Toast.LENGTH_SHORT).show();tab=3;buildNav();showCart();scrollTop();});
        promo.addView(pb2,new LinearLayout.LayoutParams(dp(96),dp(44)));add(content,promo,-1,-2,4);fadeIn(promo,120);
        chips();
        content.addView(tv("تسوق الستيكرات 🛍️",19,dark?Color.WHITE:INK,true));content.addView(tv("جاهز 15 جنيه • خاص 20 جنيه • الدفع عند الاستلام",12,accentGold(),true));
        gridHolder=col();content.addView(gridHolder);renderGridOnly();
        if(cartCount()>0){Button sticky=btn("🛒 أكمل الطلب • "+cartCount()+" ستيكر = "+cartTotal()+" جنيه",PINK);
            sticky.setOnClickListener(v->{tab=3;buildNav();showCart();scrollTop();});add(content,sticky,-1,dp(56),6);fadeIn(sticky,200);}}
    void renderGridOnly(){if(gridHolder==null)return;gridHolder.removeAllViews();List<JSONObject> list=filtered();
        if(list.isEmpty()){gridHolder.addView(tv(items.length()==0?"الكتالوج لسه بيتحمّل… جرّب تفتح التطبيق تاني لو طول":"مفيش نتائج لبحثك 😢 جرّب كلمة تانية",16,MUT,false));return;}
        int delay=0;
        for(int i=0;i<list.size();i+=2){LinearLayout r=row();
            for(int j=i;j<Math.min(i+2,list.size());j++){View c=card(list.get(j));r.addView(c,gridLP());if(query.isEmpty())fadeIn(c,Math.min(delay,420));delay+=55;}
            if(list.size()%2==1&&i==list.size()-1)r.addView(new Space(this),gridLP());
            gridHolder.addView(r);}}
    View card(JSONObject o){int id=o.optInt("id");
        LinearLayout card=col();card.setBackground(round(CARD,20));card.setPadding(dp(8),dp(8),dp(8),dp(8));card.setElevation(dp(5));pressFx(card);
        FrameLayout frame=new FrameLayout(this);
        ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);iv.setBackground(round(0xFFF3EFFF,16));
        Bitmap bm=bitmap(o);if(bm!=null)iv.setImageBitmap(bm);iv.setContentDescription(o.optString("name","ستيكر "+id));
        frame.addView(iv,new FrameLayout.LayoutParams(-1,dp(110)));
        TextView badge=tv(id<=6?"🔥 الأكثر طلبًا":"جديد ✨",10,Color.WHITE,true);badge.setBackground(round(PINK,10));badge.setPadding(dp(8),dp(3),dp(8),dp(3));
        FrameLayout.LayoutParams bl=new FrameLayout.LayoutParams(-2,-2);bl.gravity=Gravity.TOP|Gravity.START;bl.setMargins(dp(6),dp(6),dp(6),dp(6));frame.addView(badge,bl);
        Button heart=btn(favs.contains(id)?"❤️":"🤍",0xFFFFFFFF);heart.setTextColor(PINK);
        FrameLayout.LayoutParams hl=new FrameLayout.LayoutParams(dp(36),dp(36));hl.gravity=Gravity.TOP|Gravity.END;frame.addView(heart,hl);
        heart.setOnClickListener(v->{pop(heart);if(favs.contains(id))favs.remove(id);else favs.add(id);saveState();
            String at=screen;
            new Handler(Looper.getMainLooper()).postDelayed(()->{if(isFinishing()||isDestroyed()||!screen.equals(at))return;
                if(at.equals("favorites"))showFavorites();else if(at.equals("home"))showHome();},220);});
        card.addView(frame);
        TextView nm=tv(o.optString("name","ستيكر "+id),14,INK,true);nm.setSingleLine(true);nm.setEllipsize(android.text.TextUtils.TruncateAt.END);card.addView(nm);
        card.addView(tv(catOf(id)+" • 4 سم • جاهز",11,0xFF7A6AA8,false));
        card.addView(tv(stars(ratingFor(id))+" "+String.format(Locale.US,"%.1f",ratingFor(id)),11,0xFFF59E0B,true));
        LinearLayout pr=row();pr.setGravity(Gravity.CENTER_VERTICAL);
        TextView price=tv("💵 "+priceOf(o)+" جنيه",16,Color.WHITE,true);price.setBackground(grad(PINK,CORAL,10));price.setPadding(dp(8),dp(3),dp(8),dp(3));price.setGravity(Gravity.CENTER);pr.addView(price,new LinearLayout.LayoutParams(0,-2,1));
        pr.addView(tv("خاص "+CUSTOM,11,0xFF9A8BC4,false));card.addView(pr);
        Button addB=btn("ضيف للسلة 🛒",PINK);
        addB.setOnClickListener(v->{pop(addB);if(!addToCart(id))return;Toast.makeText(this,"اتضاف للسلة ✅",Toast.LENGTH_SHORT).show();
            String at=screen;
            new Handler(Looper.getMainLooper()).postDelayed(()->{if(isFinishing()||isDestroyed()||!screen.equals(at))return;
                if(at.equals("home"))showHome();else if(at.equals("favorites"))showFavorites();},240);});
        addB.setTextSize(13);add(card,addB,-1,dp(40),2);
        card.setOnClickListener(v->{showDetail(o);scrollTop();});
        return card;}

    // pinch-zoom image
    class ZoomView extends ImageView { float scale=1f,lastX,lastY,tx=0,ty=0; ScaleGestureDetector sgd; GestureDetector gd;
        ZoomView(Context c){super(c); sgd=new ScaleGestureDetector(c,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
            public boolean onScale(ScaleGestureDetector d){scale=Math.max(1f,Math.min(5f,scale*d.getScaleFactor()));apply();return true;}});
            gd=new GestureDetector(c,new GestureDetector.SimpleOnGestureListener(){
                public boolean onDoubleTap(MotionEvent e){scale=scale>1.01f?1f:2.5f;if(scale==1f){tx=0;ty=0;}apply();return true;}});}
        void apply(){float mx=getWidth()*(scale-1f)/2f,my=getHeight()*(scale-1f)/2f;
            tx=Math.max(-mx,Math.min(mx,tx));ty=Math.max(-my,Math.min(my,ty));
            setScaleX(scale);setScaleY(scale);setTranslationX(tx);setTranslationY(ty);}
        public boolean onTouchEvent(MotionEvent e){ sgd.onTouchEvent(e); gd.onTouchEvent(e);
            if(e.getPointerCount()==1){ if(e.getAction()==MotionEvent.ACTION_DOWN){lastX=e.getX();lastY=e.getY();}
                else if(e.getAction()==MotionEvent.ACTION_MOVE&&scale>1f){tx+=e.getX()-lastX;ty+=e.getY()-lastY;lastX=e.getX();lastY=e.getY();apply();}
                else if(e.getAction()==MotionEvent.ACTION_UP&&scale<=1.01f){tx=0;ty=0;apply();} }
            return true; } }
    void showZoom(JSONObject o){ if(isFinishing()||isDestroyed())return; Dialog d=new Dialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout f=new FrameLayout(this); f.setBackgroundColor(0xF20A0618);
        ZoomView zv=new ZoomView(this); zv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Bitmap bm=bitmap(o); if(bm!=null)zv.setImageBitmap(bm);
        f.addView(zv,new FrameLayout.LayoutParams(-1,-1));
        TextView hint=tv("قرّب بصابعين للتكبير 🔍 • دوس ✕ للإغلاق",14,Color.WHITE,true); hint.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams hl=new FrameLayout.LayoutParams(-1,-2); hl.gravity=Gravity.BOTTOM; hl.setMargins(0,0,0,dp(28)); f.addView(hint,hl);
        Button close=btn("✕",PINK); close.setOnClickListener(v->d.dismiss());
        FrameLayout.LayoutParams cl=new FrameLayout.LayoutParams(dp(52),dp(52)); cl.gravity=Gravity.TOP|Gravity.END; cl.setMargins(dp(14),dp(14),dp(14),dp(14)); f.addView(close,cl);
        d.setContentView(f); d.show(); fadeIn(zv,0); }
    void showDetail(JSONObject o){int id=o.optInt("id");screen="detail";detailObj=o;content.removeAllViews();header();
        Button back=btn("← رجوع للمتجر",CHIP);if(!dark)back.setTextColor(INK);back.setOnClickListener(v->{showHome();scrollTop();});add(content,back,-1,dp(46),4);
        LinearLayout box=col();box.setBackground(round(Color.WHITE,24));box.setPadding(dp(16),dp(16),dp(16),dp(16));box.setElevation(dp(6));
        FrameLayout frame=new FrameLayout(this);
        ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);Bitmap bm=bitmap(o);if(bm!=null)iv.setImageBitmap(bm);
        frame.addView(iv,new FrameLayout.LayoutParams(-1,dp(260)));
        Button zoom=btn("🔍 كبّر",PURPLE);
        FrameLayout.LayoutParams zl=new FrameLayout.LayoutParams(-2,dp(44));zl.gravity=Gravity.BOTTOM|Gravity.END;zl.setMargins(dp(8),dp(8),dp(8),dp(8));frame.addView(zoom,zl);
        zoom.setOnClickListener(v->showZoom(o)); iv.setOnClickListener(v->showZoom(o));
        box.addView(frame);
        box.addView(tv(o.optString("name"),24,INK,true));
        box.addView(tv(stars(ratingFor(id))+" "+String.format(Locale.US,"%.1f",ratingFor(id))+" • "+catOf(id)+" • 4 سم • طباعة ملونة لاصقة لامعة",14,0xFF7A6AA8,false));
        box.addView(tv(priceOf(o)+" جنيه",28,PINK,true));
        box.addView(tv("الاستلام من نقطة متفق عليها أو مقابلة قريبة في مكان عام. الدفع عند الاستلام.",14,INK,false));
        LinearLayout actions=row();
        Button fav=btn(favs.contains(id)?"❤️ في المفضلة":"🤍 ضيف للمفضلة",PURPLE);
        fav.setOnClickListener(v->{pop(fav);if(favs.contains(id))favs.remove(id);else favs.add(id);saveState();showDetail(o);});
        Button addB=btn("ضيف للسلة 🛒",PINK);
        addB.setOnClickListener(v->{pop(addB);if(!addToCart(id))return;Toast.makeText(this,"اتضاف ✅",Toast.LENGTH_SHORT).show();showDetail(o);});
        actions.addView(fav,new LinearLayout.LayoutParams(0,dp(52),1));actions.addView(addB,new LinearLayout.LayoutParams(0,dp(52),1));
        box.addView(actions);
        Button buy=btn("اشتري دلوقتي 💬",GREEN);
        buy.setOnClickListener(v->{if(!addToCart(id))return;tab=3;buildNav();showCart();scrollTop();});
        add(box,buy,-1,dp(54),4);add(content,box,-1,-2,6);fadeIn(box,0);
        // reviews
        content.addView(tv("آراء العملاء ⭐",19,dark?Color.WHITE:INK,true));
        JSONArray revs=reviewsFor(id);
        if(revs.length()==0){ LinearLayout ph=col();ph.setBackground(round(CHIP,18));ph.setPadding(dp(14),dp(12),dp(14),dp(12));
            ph.addView(tv("★★★★★ \"الجودة حلوة والألوان ثابتة\" — عميل سابق (مثال)",14,dark?Color.WHITE:INK,false));
            ph.addView(tv("لسه مفيش آراء حقيقية هنا — كن أول واحد يقيّم بعد الاستلام!",13,MUT,false));
            add(content,ph,-1,-2,5); }
        for(int i=revs.length()-1;i>=0;i--){JSONObject r=revs.optJSONObject(i);if(r==null)continue;
            LinearLayout ph=col();ph.setBackground(round(Color.WHITE,18));ph.setPadding(dp(14),dp(12),dp(14),dp(12));
            ph.addView(tv(stars(r.optInt("stars",5))+" "+r.optString("name","عميل"),14,INK,true));
            ph.addView(tv(r.optString("text",""),14,0xFF5B4A8A,false)); add(content,ph,-1,-2,5);}
        LinearLayout form=col();form.setBackground(round(CHIP,18));form.setPadding(dp(14),dp(12),dp(14),dp(12));
        form.addView(tv("قيّم الستيكر ده ✍️",16,dark?Color.WHITE:INK,true));
        final int[] chosen={5}; LinearLayout starRow=row();
        Button[] starBtns=new Button[5];
        for(int i=0;i<5;i++){final int s=i+1;Button sb=btn("★",0xFFF59E0B);sb.setTextSize(20);starBtns[i]=sb;
            sb.setOnClickListener(v->{chosen[0]=s;pop(sb);for(int j=0;j<5;j++)starBtns[j].setBackground(round(j<s?0xFFF59E0B:0xFF9A8BC4,14));});
            starRow.addView(sb,new LinearLayout.LayoutParams(0,dp(48),1));}
        form.addView(starRow);
        EditText rname=field("اسمك"); EditText rtext=field("رأيك في الستيكر…");
        add(form,rname,-1,-2,4); add(form,rtext,-1,-2,4);
        Button sendR=btn("انشر التقييم ⭐",PINK);
        sendR.setOnClickListener(v->{ if(rtext.getText().toString().trim().isEmpty()){Toast.makeText(this,"اكتب رأيك الأول",Toast.LENGTH_SHORT).show();return;}
            sendR.setEnabled(false);
            try{JSONArray a=reviewsFor(id);JSONObject r=new JSONObject();
                r.put("name",rname.getText().toString().trim().isEmpty()?"عميل":rname.getText().toString().trim());
                r.put("stars",chosen[0]);r.put("text",rtext.getText().toString().trim());a.put(r);
                prefs.edit().putString("reviews_"+id,a.toString()).apply();
                Toast.makeText(this,"شكرًا على تقييمك ⭐",Toast.LENGTH_SHORT).show();showDetail(o);}catch(Exception ignored){} });
        add(form,sendR,-1,dp(52),4); add(content,form,-1,-2,6);
        content.addView(tv("ممكن يعجبك كمان ✨",18,dark?Color.WHITE:INK,true));
        gridHolder=col();content.addView(gridHolder);
        List<JSONObject> rel=new ArrayList<>();for(int i=0;i<items.length()&&rel.size()<4;i++){JSONObject x=items.optJSONObject(i);if(x!=null&&x.optInt("id")!=id&&catOf(x.optInt("id")).equals(catOf(id)))rel.add(x);}
        for(int i=0;i<rel.size();i+=2){LinearLayout r=row();for(int j=i;j<Math.min(i+2,rel.size());j++)r.addView(card(rel.get(j)),gridLP());
            if(rel.size()%2==1&&i==rel.size()-1)r.addView(new Space(this),gridLP());gridHolder.addView(r);}}
    void showCategories(){screen="categories";content.removeAllViews();header();content.addView(tv("تصفح بالتصنيف 🧭",22,dark?Color.WHITE:INK,true));
        String[][] cats={{"🔥","الأكثر طلبًا","اللي الناس بتطلبه أكتر"},{"🌸","أنمي","شخصيات وستايل أنمي"},{"🧸","كيوت","لطيف وملون"},{"⭐","مميز ⭐","قطع مميزة من الكوليكشن"},{"🛍️","الكل","كل التصميمات ("+(items.length()>0?items.length():23)+")"}};
        int delay=0;
        for(String[] c:cats){LinearLayout box=row();box.setBackground(grad(new int[]{0xFF7A4FD0,0xFFFF2D78,0xFF00C2A8,0xFFFF8A00,0xFF5B21B6}[Math.abs(c[1].hashCode())%5],PINK,20));box.setPadding(dp(16),dp(14),dp(16),dp(14));box.setGravity(Gravity.CENTER_VERTICAL);pressFx(box);
            box.addView(tv(c[0],30,Color.WHITE,false));
            LinearLayout t=col();t.addView(tv(c[1],19,Color.WHITE,true));t.addView(tv(c[2],13,0xFFFFE3EF,false));
            box.addView(t,new LinearLayout.LayoutParams(0,-2,1));box.addView(tv("›",28,GOLD,true));
            box.setOnClickListener(v->{category=c[1];tab=0;buildNav();showHome();scrollTop();});add(content,box,-1,-2,5);fadeIn(box,delay);delay+=80;}}
    void showFavorites(){screen="favorites";content.removeAllViews();header();content.addView(tv("المفضلة ❤️",22,dark?Color.WHITE:INK,true));
        gridHolder=col();content.addView(gridHolder);
        List<JSONObject> list=new ArrayList<>();for(int i=0;i<items.length();i++){JSONObject o=items.optJSONObject(i);if(o!=null&&favs.contains(o.optInt("id")))list.add(o);}
        if(list.isEmpty()){gridHolder.addView(tv("لسه مفيش مفضلة. دوس 🤍 على أي ستيكر يعجبك",16,MUT,false));return;}
        for(int i=0;i<list.size();i+=2){LinearLayout r=row();for(int j=i;j<Math.min(i+2,list.size());j++)r.addView(card(list.get(j)),gridLP());
            if(list.size()%2==1&&i==list.size()-1)r.addView(new Space(this),gridLP());gridHolder.addView(r);}}
    EditText field(String hint){return field(hint,InputType.TYPE_CLASS_TEXT);}
    EditText field(String hint,int type){EditText e=new EditText(this);e.setHint(hint);e.setTextColor(INK);e.setHintTextColor(0xFF8A7BB8);
        e.setBackground(round(Color.WHITE,16));e.setPadding(dp(16),dp(13),dp(16),dp(13));e.setInputType(type);
        if((type&InputType.TYPE_TEXT_FLAG_MULTI_LINE)!=0){e.setMinLines(2);e.setGravity(Gravity.TOP|Gravity.START);}
        else e.setSingleLine(true);
        return e;}

    // local order tracking
    JSONArray orders(){ try{return new JSONArray(prefs.getString("orders","[]"));}catch(Exception e){return new JSONArray();} }
    String saveOrder(String summary,int total){return saveOrder(summary,total,"");}
    String saveOrder(String summary,int total,String details){ String code="SL-"+Long.toString(System.currentTimeMillis(),36).toUpperCase(Locale.US)+"-"+(100+new Random().nextInt(900));
        try{JSONArray a=orders();JSONObject o=new JSONObject();
            o.put("code",code);o.put("summary",summary);o.put("total",total);o.put("status",0);o.put("details",details);
            o.put("date",new SimpleDateFormat("dd/MM HH:mm",Locale.US).format(new Date()));a.put(o);
            prefs.edit().putString("orders",a.toString()).apply();}catch(Exception ignored){}
        notifyUser(code.hashCode(),"تم استلام طلبك 📦","طلب "+code+" اتسجل. تابع حالته من تبويب طلباتي.");
        return code; }
    String[] STATUS={"تم الاستلام 📥","بيتجهز 🎨","جاهز للاستلام ✅","تم التسليم 🎉","اترفض ❌","اتلغى 🚫"};
    void showOrders(){screen="orders";content.removeAllViews();header();content.addView(tv("طلباتي 📦",22,dark?Color.WHITE:INK,true));
        JSONArray a=orders();
        if(a.length()==0){content.addView(tv("لسه معملتش طلبات. أول طلب هيظهر هنا وتقدر تتبعه خطوة بخطوة.",16,MUT,false));
            Button b=btn("ابدأ التسوق 🛍️",PINK);b.setOnClickListener(v->{tab=0;buildNav();showHome();});add(content,b,-1,dp(54),6);return;}
        for(int i=a.length()-1;i>=0;i--){final int idx=i;JSONObject o=a.optJSONObject(i);if(o==null)continue;
            int st=o.optInt("status",0);
            LinearLayout box=col();box.setBackground(round(Color.WHITE,20));box.setPadding(dp(16),dp(14),dp(16),dp(14));box.setElevation(dp(4));
            LinearLayout top=row();top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(tv("طلب "+o.optString("code"),18,INK,true),new LinearLayout.LayoutParams(0,-2,1));
            top.addView(tv(o.optString("date"),12,0xFF9A8BC4,false));box.addView(top);
            box.addView(tv(o.optString("summary"),14,0xFF5B4A8A,false));
            box.addView(tv("الإجمالي: "+o.optInt("total")+" جنيه • الدفع عند الاستلام",15,PINK,true));
            // timeline
            LinearLayout tl=row();tl.setGravity(Gravity.CENTER_VERTICAL);
            int stc=Math.min(st,3);for(int s=0;s<4;s++){
                int dotColor=st>=4?(s==0?0xFFB91C1C:0xFFD8CEF5):(s<=stc?PINK:0xFFD8CEF5);
                TextView dot=tv(st>=4?(s==0?"●":"○"):(s<=stc?"●":"○"),20,dotColor,true);dot.setGravity(Gravity.CENTER);
                tl.addView(dot,new LinearLayout.LayoutParams(0,-2,1));
                if(s<3){View line=new View(this);line.setBackgroundColor(st<4&&s<stc?PINK:0xFFD8CEF5);tl.addView(line,new LinearLayout.LayoutParams(0,dp(3),1));}}
            box.addView(tl);
            LinearLayout labels=row();
            for(int s=0;s<4;s++){TextView l=tv(STATUS[s],10,st<4&&s==stc?PINK:0xFF9A8BC4,st<4&&s==stc);l.setGravity(Gravity.CENTER);labels.addView(l,new LinearLayout.LayoutParams(0,-2,1));}
            box.addView(labels);
            if(st>=4){box.addView(tv(st==4?"الطلب ده اترفض من مادي ❌":"الطلب ده اتلغى 🚫",15,0xFFB91C1C,true));}
            else if(isAdminDevice()&&st<3){Button adv=btn("✔ تأكيد تحديث الحالة: "+STATUS[st+1],PURPLE);
                adv.setOnClickListener(v->confirmStatus(o.optString("code"),st+1,()->showOrders()));
                add(box,adv,-1,dp(48),4);}
            else if(st<3){box.addView(tv("🔒 حالة الطلب بيأكدها مادي بس — هتتحدث هنا أول ما يأكدها",12,0xFF9A8BC4,false));}
            Button chatB=btn("💬 محادثة الطلب"+lastMsgPreview(o),TEAL);chatB.setTextSize(13);
            chatB.setOnClickListener(v->showChat(o.optString("code"),false));add(box,chatB,-1,dp(46),4);
            add(content,box,-1,-2,6);fadeIn(box,Math.min((a.length()-1-i)*90,450));}}

    // Mady admin mode: no PIN. First-claim lock to Mady's device only.
    // Devices that had set a PIN in older versions are auto-claimed as Mady's and the PIN is removed.
    // Fresh installs show no admin button; Mady claims a new phone by long-pressing the shop title once.
    boolean isAdminDevice(){
        if(prefs.getBoolean("admin_owner_device",false))return true;
        if(prefs.contains("admin_pin")){prefs.edit().putBoolean("admin_owner_device",true).remove("admin_pin").apply();return true;}
        return false;
    }
    void claimAdmin(){
        if(isFinishing()||isDestroyed())return;
        if(isAdminDevice()){showAdmin();scrollTop();return;}
        new AlertDialog.Builder(this).setTitle("👑 ده تليفون مادي؟")
            .setMessage("هيتثبت وضع الإدارة على الجهاز ده بس، من غير PIN. لو ده تليفون عميل دوس إلغاء.")
            .setPositiveButton("أيوه، أنا مادي",(d,w)->{prefs.edit().putBoolean("admin_owner_device",true).remove("admin_pin").apply();
                Toast.makeText(this,"اتثبت وضع مادي على الجهاز ده 👑",Toast.LENGTH_SHORT).show();showAdmin();})
            .setNegativeButton("إلغاء",null).show();
    }
    void confirmStatus(String code,int newSt,Runnable after){
        if(isFinishing()||isDestroyed()||newSt<0||newSt>=STATUS.length)return;
        new AlertDialog.Builder(this).setTitle("تأكيد تحديث الحالة ✔")
            .setMessage("طلب "+code+" هيبقى: "+STATUS[newSt]+"\nمتأكد يا مادي؟")
            .setPositiveButton("أيوه، أكّد",(d,w)->{try{JSONArray all=orders();boolean found=false;
                for(int j=0;j<all.length();j++)if(all.getJSONObject(j).optString("code").equals(code)){all.getJSONObject(j).put("status",newSt);found=true;break;}
                if(!found){Toast.makeText(this,"الطلب ده مش موجود خلاص",Toast.LENGTH_SHORT).show();after.run();return;}
                prefs.edit().putString("orders",all.toString()).apply();
                notifyUser(code.hashCode(),"طلبك اتحرك 📦","طلب "+code+" بقى: "+STATUS[newSt]);
                Toast.makeText(this,"اتأكدت الحالة ✔",Toast.LENGTH_SHORT).show();after.run();}catch(Exception ignored){}})
            .setNegativeButton("لأ، استنى",null).show();}
    void showAdmin(){screen="admin";content.removeAllViews();header();
        content.addView(tv("🔐 صندوق طلبات مادي",22,dark?Color.WHITE:INK,true));
        JSONArray a=orders();int revenue=0,pending=0;
        for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o==null)continue;if(o.optInt("status",0)<4)revenue+=o.optInt("total");if(o.optInt("status",0)<3)pending++;}
        LinearLayout stats=row();
        for(String t:new String[]{"📦 "+a.length()+" طلب","⏳ "+pending+" شغال","💵 "+revenue+" جنيه"}){
            TextView tv2=tv(t,13,Color.WHITE,true);tv2.setGravity(Gravity.CENTER);tv2.setBackground(grad(PURPLE,PINK,14));tv2.setPadding(dp(4),dp(10),dp(4),dp(10));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),dp(4),dp(3),dp(4));stats.addView(tv2,lp);}
        content.addView(stats);
        // add received WhatsApp order manually
        LinearLayout addBox=col();addBox.setBackground(round(CHIP,18));addBox.setPadding(dp(12),dp(10),dp(12),dp(10));
        addBox.addView(tv("➕ ضيف طلب وصلك واتساب",16,dark?Color.WHITE:INK,true));
        EditText cust=field("اسم العميل");EditText det=field("تفاصيل الطلب (الصق رسالة الواتساب)",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        EditText tot=field("الإجمالي بالجنيه",InputType.TYPE_CLASS_NUMBER);
        add(addBox,cust,-1,-2,3);add(addBox,det,-1,-2,3);add(addBox,tot,-1,-2,3);
        Button addB=btn("ضيف للصندوق 📥",GREEN);
        addB.setOnClickListener(v->{int t;try{t=Integer.parseInt(tot.getText().toString().trim());}catch(Exception e){t=-1;}
            if(cust.getText().toString().trim().isEmpty()){Toast.makeText(this,"اكتب اسم العميل",Toast.LENGTH_SHORT).show();cust.requestFocus();return;}
            if(det.getText().toString().trim().isEmpty()){Toast.makeText(this,"اكتب تفاصيل الطلب",Toast.LENGTH_SHORT).show();det.requestFocus();return;}
            if(t<=0||t>100000){Toast.makeText(this,"اكتب إجمالي صحيح بالجنيه",Toast.LENGTH_SHORT).show();tot.requestFocus();return;}
            saveOrder("طلب واتساب — "+cust.getText().toString().trim(),t,det.getText().toString().trim());showAdmin();});
        add(addBox,addB,-1,dp(48),3);add(content,addBox,-1,-2,4);
        LinearLayout sbBox=col();sbBox.setBackground(round(Color.WHITE,18));sbBox.setPadding(dp(12),dp(10),dp(12),dp(10));sbBox.setElevation(dp(3));
        sbBox.addView(tv("☁️ مزامنة المحادثات (Supabase)",15,INK,true));
        sbBox.addView(tv(prefs.getString("sb_url","").isEmpty()?"مش مربوط — المحادثة محلية على الجهاز":"مربوط ✅ الرسائل هتتزامن",12,0xFF8A7BB8,false));
        EditText sbU=field("Supabase URL");sbU.setText(prefs.getString("sb_url",""));sbU.setTextSize(12);
        EditText sbK=field("Anon key");sbK.setText(prefs.getString("sb_key",""));sbK.setTextSize(12);
        add(sbBox,sbU,-1,-2,3);add(sbBox,sbK,-1,-2,3);
        Button sbSave=btn("احفظ الربط 💾",PURPLE);sbSave.setOnClickListener(v->{String u=sbU.getText().toString().trim();
            if(!u.isEmpty()&&!u.startsWith("https://")){Toast.makeText(this,"الرابط لازم يبدأ بـ https://",Toast.LENGTH_SHORT).show();return;}
            prefs.edit().putString("sb_url",u).putString("sb_key",sbK.getText().toString().trim()).apply();
            Toast.makeText(this,"اتحفظ الربط ✔",Toast.LENGTH_SHORT).show();showAdmin();});
        add(sbBox,sbSave,-1,dp(44),3);add(content,sbBox,-1,-2,4);
        if(a.length()==0)content.addView(tv("الصندوق فاضي لسه 📭 أول طلب هيظهر هنا",15,MUT,false));
        for(int i=a.length()-1;i>=0;i--){final int idx=i;JSONObject o=a.optJSONObject(i);if(o==null)continue;int st=o.optInt("status",0);
            LinearLayout box=col();box.setBackground(round(Color.WHITE,18));box.setPadding(dp(12),dp(10),dp(12),dp(10));box.setElevation(dp(4));
            LinearLayout top=row();top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(tv("📦 "+o.optString("code")+" • "+o.optString("date"),15,INK,true),new LinearLayout.LayoutParams(0,-2,1));
            TextView stb=tv(STATUS[Math.min(st,5)],11,Color.WHITE,true);stb.setBackground(round(st>=4?0xFFB91C1C:st<3?PINK:GREEN,10));stb.setPadding(dp(8),dp(3),dp(8),dp(3));top.addView(stb);
            box.addView(top);
            box.addView(tv(o.optString("summary"),14,0xFF5B4A8A,true));
            if(!o.optString("details").isEmpty())box.addView(tv(o.optString("details"),13,0xFF5B4A8A,false));
            box.addView(tv("💵 "+o.optInt("total")+" جنيه • عند الاستلام",15,PINK,true));
            LinearLayout acts=row();
            if(st<3){Button adv=btn(st==0?"✔ اقبل وابدأ":"▶ "+STATUS[st+1],GREEN);adv.setTextSize(12);
                adv.setOnClickListener(v->confirmStatus(o.optString("code"),st+1,()->showAdmin()));
                acts.addView(adv,new LinearLayout.LayoutParams(0,dp(42),1));
                Button rej=btn("❌ ارفض",0xFFB91C1C);rej.setTextSize(12);
                rej.setOnClickListener(v->confirmStatus(o.optString("code"),4,()->showAdmin()));
                LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(0,dp(42),1);rlp.setMargins(dp(4),0,0,0);acts.addView(rej,rlp);
                Button can=btn("🚫 إلغاء",0xFF6B7280);can.setTextSize(12);
                can.setOnClickListener(v->confirmStatus(o.optString("code"),5,()->showAdmin()));
                LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(0,dp(42),1);clp.setMargins(dp(4),0,0,0);acts.addView(can,clp);}
            Button del=btn("🗑️ امسح",0xFFB91C1C);del.setTextSize(12);
            del.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("امسح الطلب؟").setMessage(o.optString("code"))
                .setPositiveButton("امسح",(d,w)->{try{JSONArray all=orders();JSONArray keep=new JSONArray();
                    for(int j=0;j<all.length();j++)if(!all.getJSONObject(j).optString("code").equals(o.optString("code")))keep.put(all.getJSONObject(j));
                    prefs.edit().putString("orders",keep.toString()).apply();showAdmin();}catch(Exception ignored){}})
                .setNegativeButton("لأ",null).show());
            LinearLayout.LayoutParams dl2=new LinearLayout.LayoutParams(0,dp(42),1);dl2.setMargins(dp(4),0,0,0);acts.addView(del,dl2);
            box.addView(acts);
            Button chatA=btn("💬 محادثة العميل"+lastMsgPreview(o),TEAL);chatA.setTextSize(13);
            chatA.setOnClickListener(v->showChat(o.optString("code"),true));add(box,chatA,-1,dp(44),4);add(content,box,-1,-2,4);fadeIn(box,Math.min((a.length()-1-i)*70,450));}
        Button lock=btn("🏠 ارجع للمتجر",CHIP);if(!dark)lock.setTextColor(INK);
        lock.setOnClickListener(v->{tab=0;buildNav();showHome();scrollTop();});
        add(content,lock,-1,dp(48),4); }

    // ===== in-app order chat (local + Supabase-ready messages table) =====
    String lastMsgPreview(JSONObject o){JSONArray m=o.optJSONArray("messages");if(m==null||m.length()==0)return "";
        String t=m.optJSONObject(m.length()-1).optString("text");if(t.length()>28)t=t.substring(0,28)+"…";
        return " • "+m.length()+" رسالة: "+t;}
    JSONObject findOrder(JSONArray a,String code){for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);
        if(o!=null&&code.equals(o.optString("code")))return o;}return null;}
    void addMessage(String code,String from,String text,long ts){
        try{JSONArray a=orders();JSONObject o=findOrder(a,code);if(o==null)return;
            JSONArray m=o.optJSONArray("messages");if(m==null){m=new JSONArray();o.put("messages",m);}
            for(int i=0;i<m.length();i++){JSONObject x=m.optJSONObject(i);
                if(x!=null&&x.optLong("ts")==ts&&x.optString("text").equals(text)&&x.optString("from").equals(from))return;}
            JSONObject msg=new JSONObject();msg.put("from",from);msg.put("text",text);msg.put("ts",ts);m.put(msg);
            // keep sorted by ts
            List<JSONObject> l=new ArrayList<>();for(int i=0;i<m.length();i++)l.add(m.optJSONObject(i));
            Collections.sort(l,(x,y)->Long.compare(x.optLong("ts"),y.optLong("ts")));
            JSONArray sorted=new JSONArray();for(JSONObject x:l)sorted.put(x);o.put("messages",sorted);
            prefs.edit().putString("orders",a.toString()).apply();}catch(Exception ignored){}}
    String sbUrl(){return prefs.getString("sb_url","").trim().replaceAll("/+$","").replaceAll("/rest/v1$","");}
    HttpURLConnection sbConn(String path,String method)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(sbUrl()+path).openConnection();
        c.setConnectTimeout(10000);c.setReadTimeout(10000);c.setRequestMethod(method);
        c.setRequestProperty("apikey",prefs.getString("sb_key",""));
        c.setRequestProperty("Authorization","Bearer "+prefs.getString("sb_key",""));return c;}
    void pushMessage(String code,String from,String text,long ts){if(sbUrl().isEmpty())return;
        new Thread(()->{try{HttpURLConnection c=sbConn("/rest/v1/messages","POST");c.setDoOutput(true);
            c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Prefer","return=minimal");
            JSONObject b=new JSONObject();b.put("order_code",code);b.put("sender",from);b.put("text",text);b.put("ts",ts);
            OutputStream os=c.getOutputStream();os.write(b.toString().getBytes("UTF-8"));os.close();
            c.getResponseCode();c.disconnect();}catch(Exception ignored){}}).start();}
    void pullMessages(String code){if(sbUrl().isEmpty())return;
        new Thread(()->{try{HttpURLConnection c=sbConn("/rest/v1/messages?order_code=eq."+URLEncoder.encode(code,"UTF-8")+"&order=ts.asc","GET");
            int rc=c.getResponseCode();if(rc<200||rc>=300)return;
            BufferedReader br=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));
            StringBuilder sb=new StringBuilder();String l;while((l=br.readLine())!=null)sb.append(l);br.close();
            JSONArray remote=new JSONArray(sb.toString());boolean changed=false;
            JSONArray before=orders();JSONObject bo=findOrder(before,code);
            int beforeN=bo!=null&&bo.optJSONArray("messages")!=null?bo.optJSONArray("messages").length():0;
            for(int i=0;i<remote.length();i++){JSONObject r=remote.optJSONObject(i);if(r==null)continue;
                addMessage(code,r.optString("sender","customer"),r.optString("text"),r.optLong("ts",System.currentTimeMillis()));}
            JSONArray after=orders();JSONObject ao=findOrder(after,code);
            int afterN=ao!=null&&ao.optJSONArray("messages")!=null?ao.optJSONArray("messages").length():0;
            if(afterN>beforeN)runOnUiThread(()->{if(screen.equals("chat")&&chatCode.equals(code))showChat(code,chatAsAdmin);});
        }catch(Exception ignored){}}).start();}
    void showChat(String code,boolean asAdmin){screen="chat";chatCode=code;chatAsAdmin=asAdmin;content.removeAllViews();header();
        JSONArray a=orders();JSONObject o=findOrder(a,code);
        LinearLayout head=col();head.setBackground(grad(PURPLE,PINK,22));head.setPadding(dp(16),dp(13),dp(16),dp(13));
        head.addView(tv("💬 محادثة طلب "+code,19,Color.WHITE,true));
        head.addView(tv(o!=null?o.optString("summary")+" • "+o.optInt("total")+" جنيه":"",13,0xFFFFE3EF,false));
        head.addView(tv(sbUrl().isEmpty()?"المحادثة محفوظة على الجهاز ده — فعّل ربط Supabase للمزامنة بين الأجهزة":"مزامنة أونلاين شغالة ☁️",11,0xFFFFE3EF,false));
        add(content,head,-1,-2,4);
        JSONArray m=o!=null?o.optJSONArray("messages"):null;
        if(m==null||m.length()==0){TextView e=tv(asAdmin?"لسه مفيش رسائل. ابعت أول رد للعميل 👇":"لسه مفيش رسائل. اسأل مادي عن طلبك هنا 👇",15,MUT,false);
            e.setGravity(Gravity.CENTER);e.setPadding(dp(8),dp(22),dp(8),dp(22));content.addView(e);}
        else for(int i=0;i<m.length();i++){JSONObject msg=m.optJSONObject(i);if(msg==null)continue;
            boolean mine=msg.optString("from").equals(asAdmin?"mady":"customer");
            LinearLayout wrap=row();wrap.setGravity(mine?Gravity.START:Gravity.END);
            LinearLayout bubble=col();bubble.setBackground(mine?grad(PINK,PURPLE,18):round(Color.WHITE,18));
            bubble.setPadding(dp(13),dp(9),dp(13),dp(9));bubble.setElevation(dp(2));
            bubble.addView(tv(msg.optString("from").equals("mady")?"👑 مادي":"🙋 العميل",10,mine?0xFFFFE3EF:0xFF9A8BC4,true));
            TextView body=tv(msg.optString("text"),15,mine?Color.WHITE:INK,false);body.setTextIsSelectable(true);bubble.addView(body);
            bubble.addView(tv(new SimpleDateFormat("dd/MM HH:mm",Locale.US).format(new Date(msg.optLong("ts"))),10,mine?0xFFFFE3EF:0xFF9A8BC4,false));
            LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-2,-2);bl.setMargins(dp(6),dp(4),dp(6),dp(4));
            wrap.addView(bubble,bl);content.addView(wrap);fadeIn(wrap,Math.min(i*50,350));}
        if(asAdmin){LinearLayout quick=row();
            for(String q:new String[]{"طلبك بيتحضر 🎨","جاهز للاستلام ✅","تمام، استلمت طلبك 📥"}){
                Button qb=btn(q,CHIP);if(!dark)qb.setTextColor(INK);qb.setTextSize(11);
                qb.setOnClickListener(v->sendChat(code,true,q));quick.addView(qb,new LinearLayout.LayoutParams(0,dp(42),1));}
            add(content,quick,-1,-2,4);}
        LinearLayout composer=row();composer.setGravity(Gravity.CENTER_VERTICAL);
        EditText input=field(asAdmin?"رد على العميل…":"اكتب رسالتك لمادي…",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        composer.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        Button send=btn("ابعت ➤",GREEN);send.setOnClickListener(v->{String t=input.getText().toString().trim();
            if(t.isEmpty()){Toast.makeText(this,"اكتب رسالة الأول",Toast.LENGTH_SHORT).show();return;}
            if(t.length()>1000)t=t.substring(0,1000);sendChat(code,asAdmin,t);});
        LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(dp(84),dp(52));sl.setMargins(dp(6),0,0,0);composer.addView(send,sl);
        add(content,composer,-1,-2,4);
        Button back=btn(asAdmin?"↩ ارجع لصندوق الطلبات":"↩ ارجع لطلباتي",CHIP);if(!dark)back.setTextColor(INK);
        back.setOnClickListener(v->{if(asAdmin)showAdmin();else{tab=4;buildNav();showOrders();}scrollTop();});
        add(content,back,-1,dp(46),4);
        if(scrollView!=null)scrollView.post(()->scrollView.fullScroll(View.FOCUS_DOWN));
        pullMessages(code);}
    void sendChat(String code,boolean asAdmin,String text){long ts=System.currentTimeMillis();
        String from=asAdmin?"mady":"customer";addMessage(code,from,text,ts);pushMessage(code,from,text,ts);
        notifyUser((code+"chat").hashCode(),"💬 رسالة في طلب "+code,text);
        showChat(code,asAdmin);}
    void showCustom(){screen="custom";content.removeAllViews();header();
        LinearLayout hero=col();hero.setBackground(grad(PURPLE,PINK,24));hero.setPadding(dp(18),dp(16),dp(18),dp(16));
        hero.addView(tv("🎨 صمم ستيكرك الخاص",23,Color.WHITE,true));
        hero.addView(tv("شخصية، صورة، اسم، أو أي فكرة — بـ"+CUSTOM+" جنيه ومقاس 4 سم",15,Color.WHITE,false));add(content,hero,-1,-2,6);fadeIn(hero,0);
        EditText name=field("اسمك");
        EditText desc=field("وصف التصميم / الشخصية / الكلام اللي عليه",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        EditText qty=field("العدد",InputType.TYPE_CLASS_NUMBER);qty.setText("1");
        EditText place=field("مكان الاستلام القريب منك");
        EditText notes=field("ملاحظات (اختياري)",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        for(EditText e:new EditText[]{name,desc,qty,place,notes})add(content,e,-1,-2,5);
        TextView total=tv("الإجمالي: "+CUSTOM+" جنيه",18,accentGold(),true);content.addView(total);
        qty.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable s){int q=0;try{q=Integer.parseInt(s.toString().trim());}catch(Exception ignored){}q=Math.max(0,Math.min(q,100));total.setText("الإجمالي: "+(q*CUSTOM)+" جنيه"+(q==0?" (اكتب العدد من 1 لـ100)":""));}});
        Button send=btn("ابعت الطلب واتساب 💬",GREEN);
        send.setOnClickListener(v->{
            if(name.getText().toString().trim().isEmpty()){Toast.makeText(this,"اكتب اسمك الأول",Toast.LENGTH_SHORT).show();name.requestFocus();return;}
            if(desc.getText().toString().trim().isEmpty()){Toast.makeText(this,"اكتب وصف التصميم الأول",Toast.LENGTH_SHORT).show();desc.requestFocus();return;}
            if(place.getText().toString().trim().isEmpty()){Toast.makeText(this,"اكتب مكان الاستلام",Toast.LENGTH_SHORT).show();place.requestFocus();return;}
            int q;try{q=Integer.parseInt(qty.getText().toString().trim());}catch(Exception e){q=0;}
            if(q<1||q>100){Toast.makeText(this,"العدد من 1 لـ100",Toast.LENGTH_SHORT).show();qty.requestFocus();return;}
            send.setEnabled(false);
            String summary="ستيكر خاص × "+q+" — "+desc.getText().toString().trim();
            String code=saveOrder(summary,q*CUSTOM,"الاسم: "+name.getText()+"\nالوصف: "+desc.getText()+"\nالعدد: "+q+"\nالاستلام: "+place.getText()+"\nملاحظات: "+notes.getText());
            shareWhatsApp("طلب ستيكر خاص من Mady's stickers SL ⭐\nرقم الطلب: "+code+"\nالاسم: "+name.getText()+"\nالوصف: "+desc.getText()+"\nالعدد: "+q+"\nالمقاس: 4 سم\nالسعر: "+(q*CUSTOM)+" جنيه ("+CUSTOM+" للواحد)\nالاستلام: "+place.getText()+"\nملاحظات: "+notes.getText());});
        add(content,send,-1,dp(56),6);}
    void showCart(){screen="cart";content.removeAllViews();header();content.addView(tv("سلة الطلب 🛒",22,dark?Color.WHITE:INK,true));
        if(cart.isEmpty()){content.addView(tv("السلة فاضية 😢",18,MUT,false));
            Button b=btn("ابدأ التسوق 🛍️",PINK);b.setOnClickListener(v->{tab=0;buildNav();showHome();});add(content,b,-1,dp(54),6);return;}
        for(Map.Entry<Integer,Integer> e:new ArrayList<>(cart.entrySet())){
            JSONObject o=null;for(int i=0;i<items.length();i++){JSONObject x=items.optJSONObject(i);if(x!=null&&x.optInt("id")==e.getKey())o=x;}
            LinearLayout r=row();r.setBackground(round(Color.WHITE,18));r.setPadding(dp(10),dp(10),dp(10),dp(10));r.setGravity(Gravity.CENTER_VERTICAL);r.setElevation(dp(3));
            ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);if(o!=null){Bitmap bm=bitmap(o);if(bm!=null)iv.setImageBitmap(bm);}
            r.addView(iv,new LinearLayout.LayoutParams(dp(64),dp(64)));
            LinearLayout t=col();t.addView(tv(o!=null?o.optString("name","ستيكر "+e.getKey()):"ستيكر "+e.getKey(),16,INK,true));
            t.addView(tv((e.getValue()*priceOfId(e.getKey()))+" جنيه • 4 سم",14,PINK,true));
            r.addView(t,new LinearLayout.LayoutParams(0,-2,1));
            Button minus=btn("−",PURPLE),plus=btn("+",PINK);
            minus.setOnClickListener(v->{int q=cart.getOrDefault(e.getKey(),0)-1;if(q<=0)cart.remove(e.getKey());else cart.put(e.getKey(),q);saveState();showCart();});
            plus.setOnClickListener(v->{pop(plus);if(addToCart(e.getKey()))showCart();});
            r.addView(minus,new LinearLayout.LayoutParams(dp(46),dp(46)));r.addView(plus,new LinearLayout.LayoutParams(dp(46),dp(46)));
            add(content,r,-1,-2,5);}
        // coupon
        LinearLayout cp=row();cp.setGravity(Gravity.CENTER_VERTICAL);
        EditText code=field("🎟️ كود خصم (جرّب MADY10)");code.setText(coupon);code.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);code.setTextDirection(View.TEXT_DIRECTION_LTR);
        Button apply=btn("طبّق",PURPLE);
        apply.setOnClickListener(v->{String c=code.getText().toString().trim().toUpperCase(Locale.US);
            if(c.isEmpty()){Toast.makeText(this,"اكتب كود الخصم الأول",Toast.LENGTH_SHORT).show();return;}
            if(c.equals("MADY10")||c.equals("SL20")||c.equals("FIRST5")){coupon=c;saveState();pop(apply);
                Toast.makeText(this,"اتطبق خصم "+discountPct()+"% 🎉",Toast.LENGTH_SHORT).show();
                notifyUser(9,"كوبون اتفعل 🎟️","خصم "+discountPct()+"% على طلبك بكود "+c);}
            else{coupon="";saveState();Toast.makeText(this,"الكود مش صحيح 😢",Toast.LENGTH_SHORT).show();}
            showCart();});
        cp.addView(code,new LinearLayout.LayoutParams(0,dp(52),1));
        LinearLayout.LayoutParams apl=new LinearLayout.LayoutParams(dp(84),dp(52));apl.setMargins(dp(6),0,0,0);cp.addView(apply,apl);
        add(content,cp,-1,-2,5);
        LinearLayout summary=col();summary.setBackground(round(CHIP,20));summary.setPadding(dp(16),dp(14),dp(16),dp(14));
        summary.addView(tv("ملخص الطلب",18,dark?Color.WHITE:INK,true));
        String sum="عدد الستيكرات: "+cartCount()+"\nالمجموع: "+cartSubtotal()+" جنيه";
        if(discountPct()>0)sum+="\nخصم "+coupon+" ("+discountPct()+"%): −"+(cartSubtotal()*discountPct()/100)+" جنيه";
        sum+="\nالاستلام: نقطة متفق عليها / مقابلة عامة قريبة\nالدفع: عند الاستلام";
        summary.addView(tv(sum,15,MUT,false));
        summary.addView(tv("الإجمالي: "+cartTotal()+" جنيه",22,accentGold(),true));add(content,summary,-1,-2,6);
        EditText name=field("اسمك");
        EditText place=field("مكان الاستلام القريب منك");
        add(content,name,-1,-2,5);add(content,place,-1,-2,5);
        Button send=btn("أكد الطلب واتساب 💬",GREEN);
        send.setOnClickListener(v->{
            if(cart.isEmpty()){showCart();return;}
            if(name.getText().toString().trim().isEmpty()){Toast.makeText(this,"اكتب اسمك الأول",Toast.LENGTH_SHORT).show();name.requestFocus();return;}
            if(place.getText().toString().trim().isEmpty()){Toast.makeText(this,"اكتب مكان الاستلام",Toast.LENGTH_SHORT).show();place.requestFocus();return;}
            send.setEnabled(false);
            StringBuilder sb=new StringBuilder();StringBuilder lines=new StringBuilder();
            for(Map.Entry<Integer,Integer> e:cart.entrySet())lines.append("• ستيكر ").append(e.getKey()).append(" × ").append(e.getValue()).append(" = ").append(e.getValue()*priceOfId(e.getKey())).append(" جنيه\n");
            String code2=saveOrder(cartCount()+" ستيكر جاهز"+(discountPct()>0?" • كوبون "+coupon:""),cartTotal(),"الاسم: "+name.getText().toString().trim()+"\n"+lines+"الاستلام: "+place.getText().toString().trim());
            sb.append("طلب ستيكرات من Mady's stickers SL ⭐\nرقم الطلب: ").append(code2).append("\nالاسم: ").append(name.getText().toString().trim()).append("\n").append(lines);
            if(discountPct()>0)sb.append("خصم ").append(coupon).append(" (").append(discountPct()).append("%): −").append(cartSubtotal()*discountPct()/100).append(" جنيه\n");
            sb.append("المقاس: 4 سم\nالإجمالي: ").append(cartTotal()).append(" جنيه\nالاستلام: ").append(place.getText().toString().trim());
            cart.clear();coupon="";saveState();shareWhatsApp(sb.toString());
            tab=4;buildNav();showOrders();});
        add(content,send,-1,dp(56),6);
        Button clear=btn("فضي السلة",CHIP);if(!dark)clear.setTextColor(INK);clear.setOnClickListener(v->{cart.clear();coupon="";saveState();showCart();});add(content,clear,-1,dp(48),4);}
    void shareWhatsApp(String msg){Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,msg);i.setPackage("com.whatsapp");
        try{startActivity(i);}catch(Exception e){try{i.setPackage(null);startActivity(Intent.createChooser(i,"ابعت الطلب"));}
            catch(Exception e2){try{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("order",msg));
                Toast.makeText(this,"مفيش تطبيق إرسال — نسخنا الطلب، الصقه في واتساب 📋",Toast.LENGTH_LONG).show();}
                catch(Exception ignored){}}}}
    int[] semver(String v){try{String[] p=v.replace("v","").split("\\.");int[] out=new int[3];
        for(int i=0;i<Math.min(3,p.length);i++)out[i]=Integer.parseInt(p[i].replaceAll("[^0-9]",""));return out;}
        catch(Exception e){return new int[]{0,0,0};}}
    void checkUpdate(){if(updateChecked)return;updateChecked=true;
        new Thread(()->{try{JSONObject o=new JSONObject(http("https://api.github.com/repos/"+REPO+"/releases/latest"));
        String tag=o.optString("tag_name","");int[] mine=semver(VERSION),theirs=semver(tag);boolean newer=false;
        for(int i=0;i<3;i++){if(theirs[i]!=mine[i]){newer=theirs[i]>mine[i];break;}}
        if(newer){
            JSONArray a=o.optJSONArray("assets");String url=o.optString("html_url","");
            if(a!=null)for(int i=0;i<a.length();i++){JSONObject as=a.optJSONObject(i);
                if(as!=null&&as.optString("name").toLowerCase(Locale.US).endsWith(".apk")){url=as.optString("browser_download_url",url);break;}}
            final String dl=url;
            runOnUiThread(()->{if(isFinishing()||isDestroyed()||dl.isEmpty())return;
                new AlertDialog.Builder(this).setTitle("في تحديث جديد ⭐").setMessage("إصدار "+tag+" جاهز. تحدث من جوه التطبيق؟")
                .setPositiveButton("حدث دلوقتي",(d,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(dl)));}
                    catch(Exception e){Toast.makeText(this,"مش قادر أفتح رابط التحديث",Toast.LENGTH_SHORT).show();}})
                .setNegativeButton("بعدين",null).show();});}}catch(Exception ignored){}}).start();}
}
