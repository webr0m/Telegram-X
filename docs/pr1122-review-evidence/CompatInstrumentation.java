package org.example.tgx.comptest;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.Callable;

public final class CompatInstrumentation extends Instrumentation {
  ClassLoader loader;
  Activity activity;
  Object navigation, bar;
  int checks;
  StringBuilder report=new StringBuilder();
  Class<?> cls(String name)throws Exception{return loader.loadClass("org.thunderdog.challegram."+name);}
  Object call(Object target,String name,Class<?>[] types,Object...args)throws Exception{return target.getClass().getMethod(name,types).invoke(target,args);}
  Object stat(String className,String name,Class<?>[] types,Object...args)throws Exception{return cls(className).getMethod(name,types).invoke(null,args);}
  Object field(Object target,String name)throws Exception{Class<?> type=target.getClass();for(;;){try{Field f=type.getDeclaredField(name);f.setAccessible(true);return f.get(target);}catch(NoSuchFieldException e){type=type.getSuperclass();if(type==null)throw e;}}}
  void check(boolean pass,String message){if(!pass)throw new AssertionError(message);checks++;report.append("PASS ").append(message).append('\n');}
  void ui(Runnable action)throws Exception{final Throwable[] error={null};runOnMainSync(()->{try{action.run();}catch(Throwable t){error[0]=t;}});if(error[0]!=null)throw new RuntimeException(error[0]);}
  interface Checked{void run()throws Exception;}
  void uiChecked(Checked action)throws Exception{final Throwable[] error={null};runOnMainSync(()->{try{action.run();}catch(Throwable t){error[0]=t;}});if(error[0]!=null)throw new RuntimeException(error[0]);}
  Object current()throws Exception{return call(navigation,"getCurrentStackItem",new Class[]{});}
  void waitFor(Callable<Boolean> condition,String label,int seconds)throws Exception{long end=SystemClock.uptimeMillis()+seconds*1000;while(SystemClock.uptimeMillis()<end){final boolean[] done={false};uiChecked(()->done[0]=condition.call());if(done[0]){check(true,label);return;}Thread.sleep(100);}throw new AssertionError("Timed out: "+label);}
  void tab(int id,String expected)throws Exception{
    uiChecked(()->{LinearLayout tabs=(LinearLayout)field(bar,"tabs");boolean clicked=false;for(int i=0;i<tabs.getChildCount();i++){View child=tabs.getChildAt(i);if(Integer.valueOf(id).equals(child.getTag())){child.performClick();clicked=true;break;}}check(clicked,"tab "+id+" actionable");});
    waitFor(()->current()!=null&&current().getClass().getSimpleName().equals(expected)&&!(Boolean)call(navigation,"isAnimating",new Class[]{}),"opened "+expected,25);
    Thread.sleep(250);
  }
  Object preference(String name,Class<?>[] types,Object...args)throws Exception{return stat("unsorted.BottomNavigationPreferences",name,types,args);}
  List<?> parse(String xml)throws Exception{return (List<?>)stat("data.NewsRssReader","parse",new Class[]{byte[].class,String.class},xml.getBytes("UTF-8"),"https://example.org/feeds/main.xml");}
  void parser()throws Exception{
    List<?> rss=parse("<rss version='2.0'><channel><title>Example</title><item><title><![CDATA[Alfa &amp; Beta]]></title><link>/post?a=1&amp;b=2#story</link><description><![CDATA[<b>Resumen</b>]]></description><pubDate>Wed, 02 Dec 2026 10:00:00 +0000</pubDate></item></channel></rss>");
    check(rss.size()==1,"RSS item parsed");Object first=rss.get(0);
    check(field(first,"title").equals("Alfa & Beta"),"CDATA and entities decoded");
    check(field(first,"summary").equals("Resumen"),"RSS HTML converted to text");
    check(field(first,"link").equals("https://example.org/post?a=1&b=2#story"),"relative article URL and fragment preserved");
    long timestamp=(Long)field(first,"date");check(timestamp>0,"RSS publication date parsed");
    List<?> atom=parse("<feed xmlns='http://www.w3.org/2005/Atom'><title>Atom source</title><entry><title>Atom title</title><link rel='self' href='/ignored'/><link rel='alternate' href='../article'/><summary>Atom text</summary><updated>2026-12-02T11:00:00+01:00</updated></entry></feed>");
    check(atom.size()==1,"namespaced Atom parsed");
    check(field(atom.get(0),"link").equals("https://example.org/article"),"Atom alternate URL resolved");
    check((Long)field(atom.get(0),"date")==timestamp,"RFC822 and ISO8601 timezone normalization");
    check(parse("<rss><channel><title>Empty</title></channel></rss>").isEmpty(),"valid empty feed accepted");
    check(parse("<rss><channel><item><title>Blocked</title><link>javascript:alert(1)</link></item></channel></rss>").isEmpty(),"non-web article URLs rejected");
    for(String invalid:new String[]{"<html><body>Not a feed</body></html>","<rss><broken>","<!DOCTYPE rss [<!ENTITY x SYSTEM 'file:///data/local/tmp/secret'>]><rss><channel><title>&x;</title></channel></rss>"}){
      boolean rejected=false;try{parse(invalid);}catch(Exception e){rejected=true;}check(rejected,"invalid or DTD XML rejected");
    }
    boolean oversized=false;try{stat("data.NewsRssReader","parse",new Class[]{byte[].class,String.class},new byte[2097153],"https://example.org/feed");}catch(Exception e){oversized=true;}check(oversized,"oversized feed rejected");
    check(stat("unsorted.NewsSources","feedUrl",new Class[]{String.class},"HTTPS://Example.org/feed%2Fpath?a=x%2Fy#discard").equals("https://example.org/feed%2Fpath?a=x%2Fy"),"encoded feed path and query retained");
    for(String invalid:new String[]{"file:///feed.xml","javascript:feed()","https://name:password@example.org/feed","not a url"})check(stat("unsorted.NewsSources","feedUrl",new Class[]{String.class},invalid)==null,"invalid source URL rejected");
    List<?> media=parse("<rss xmlns:media='http://search.yahoo.com/mrss/'><channel><item><title>Media</title><link>https://example.org/article</link><description>Keep summary</description><media:content url='image.jpg'/></item></channel></rss>");
    check(field(media.get(0),"summary").equals("Keep summary"),"media metadata does not erase summary");
    report.append("PARSER_OK\n");
  }
  void sources()throws Exception{
    long testAccount=-991117;
    Class<?> sourceClass=cls("unsorted.NewsSources$Source");
    Object source=sourceClass.getConstructor(String.class,String.class,boolean.class,boolean.class).newInstance("https://example.org/feed","Fixture",false,true);
    stat("unsorted.NewsSources","save",new Class[]{long.class,List.class},testAccount,new ArrayList<>());
    check((Boolean)stat("unsorted.NewsSources","add",new Class[]{long.class,sourceClass},testAccount,source),"custom source saved");
    check(!(Boolean)stat("unsorted.NewsSources","add",new Class[]{long.class,sourceClass},testAccount,source),"duplicate source rejected");
    check(((List<?>)stat("unsorted.NewsSources","get",new Class[]{long.class},testAccount)).size()==1,"custom source persisted");
    check(((List<?>)stat("unsorted.NewsSources","get",new Class[]{long.class},testAccount-1)).isEmpty(),"source settings isolated by account");
    stat("unsorted.NewsSources","setFollowing",new Class[]{long.class,boolean.class},testAccount,false);
    check(!(Boolean)stat("unsorted.NewsSources","following",new Class[]{long.class},testAccount),"following feed configurable");
    Object settings=stat("unsorted.Settings","instance",new Class[]{});
    call(settings,"remove",new Class[]{String.class},"news_sources_"+testAccount);
    call(settings,"remove",new Class[]{String.class},"news_sources_"+testAccount+"_following");
  }

  String mode;
  FrameLayout fixture;
  Object fixtureNavigation,fixtureMain;
  void set(Object object,String name,Object value)throws Exception {Field member=object.getClass().getDeclaredField(name);member.setAccessible(true);member.set(object,value);}
  Object invokePrivate(Object object,String name,Class<?>[] types,Object...args)throws Exception {Method method=object.getClass().getDeclaredMethod(name,types);method.setAccessible(true);return method.invoke(object,args);}
  void createFixture()throws Exception {
    Object realNavigation=call(activity,"navigation",new Class[]{});
    Object current=call(realNavigation,"getCurrentStackItem",new Class[]{});
    Object tdlib=current!=null?call(current,"tdlib",new Class[]{}):call(stat("telegram.TdlibManager","instance",new Class[]{}),"current",new Class[]{});
    fixtureNavigation=cls("navigation.NavigationController").getConstructor(Context.class).newInstance(activity);
    fixtureMain=cls("ui.MainController").getConstructor(Context.class,cls("telegram.Tdlib")).newInstance(activity,tdlib);
    fixture=new FrameLayout(activity);
    View background=new View(activity) {
      final Paint paint=new Paint();
      @Override protected void onDraw(Canvas canvas){
        for(int i=0;i<8;i++){paint.setColor(new int[]{0xffceeaff,0xffd6f5e6,0xffffdacb,0xffe8defc}[i%4]);canvas.drawRect(i*getWidth()/8f,0,(i+1)*getWidth()/8f,getHeight(),paint);}
      }
    };
    fixture.addView(background,new FrameLayout.LayoutParams(-1,-1));
    bar=cls("navigation.HomeNavigationBar").getConstructor(Context.class,cls("navigation.NavigationController"),View.class).newInstance(activity,fixtureNavigation,background);
    set(bar,"main",fixtureMain);set(bar,"items",new int[]{10,1,2,3,4});set(bar,"selected",1);
    invokePrivate(bar,"rebuildTabs",new Class[]{});
    ((View)bar).setVisibility(View.VISIBLE);
    FrameLayout.LayoutParams layout=new FrameLayout.LayoutParams(-1,(Integer)stat("tool.Screen","dp",new Class[]{float.class},72f));layout.gravity=Gravity.BOTTOM;
    fixture.addView((View)bar,layout);
    if(Build.VERSION.SDK_INT<18&& !"bench".equals(mode))check(((View)bar).getLayerType()==View.LAYER_TYPE_SOFTWARE,"API 16 rounded clipping uses software layer");
    activity.addContentView(fixture,new ViewGroup.LayoutParams(-1,-1));
  }
  void renderMatrix()throws Exception {
    Object manager=stat("theme.ThemeManager","instance",new Class[]{});
    Object oldTheme=field(manager,"_currentTheme");
    Field rtl=cls("core.Lang").getDeclaredField("languageRtl");rtl.setAccessible(true);
    stat("core.Lang","rtl",new Class[]{});boolean oldRtl=rtl.getBoolean(null);
    boolean oldGlass=(Boolean)preference("glass",new Class[]{});
    int[] ids={1,2,3,5,6,10};
    int[] themes={cls("theme.ThemeId").getField("BLUE").getInt(null),cls("theme.ThemeId").getField("NIGHT_BLACK").getInt(null)};
    try {
      for(int theme:themes)for(boolean direction:new boolean[]{false,true})for(boolean glass:new boolean[]{false,true})for(int count=2;count<=6;count++)for(int width:new int[]{320,600}){
        set(manager,"_currentTheme",call(manager,"getTheme",new Class[]{int.class},theme));rtl.setBoolean(null,direction);preference("setGlass",new Class[]{boolean.class},glass);
        if(Build.VERSION.SDK_INT>=17)((View)bar).setLayoutDirection(direction?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
        set(bar,"items",Arrays.copyOf(ids,count));invokePrivate(bar,"rebuildTabs",new Class[]{});call(bar,"refreshColors",new Class[]{});
        View view=(View)bar;int pixels=(Integer)stat("tool.Screen","dp",new Class[]{float.class},(float)width);
        view.measure(View.MeasureSpec.makeMeasureSpec(pixels,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));view.layout(0,0,view.getMeasuredWidth(),view.getMeasuredHeight());
        LinearLayout tabs=(LinearLayout)field(bar,"tabs");check(tabs.getChildCount()==count,"matrix tab count");
        check(tabs.getChildAt(0).getTag().equals(direction&&Build.VERSION.SDK_INT<17?ids[count-1]:ids[0]),"matrix LTR/RTL reading order");
        check((tabs.getChildAt(0).getLeft()>tabs.getChildAt(count-1).getLeft())==(direction&&Build.VERSION.SDK_INT>=17),"physical LTR/RTL placement without double mirroring");
        for(int i=0;i<count;i++){
          View tab=tabs.getChildAt(i);tab.setSelected(Integer.valueOf(1).equals(tab.getTag()));int minimum=(Integer)stat("tool.Screen","dp",new Class[]{float.class},48f);
          check(tab.getWidth()>=minimum-1&&tab.getHeight()>=minimum,"48dp minimum touch target");
          check(tab.isFocusable()&&tab.isClickable()&&tab.getContentDescription()!=null&&tab.getContentDescription().length()>0,"focusable labeled actionable tab");
          android.view.accessibility.AccessibilityNodeInfo node=android.view.accessibility.AccessibilityNodeInfo.obtain();tab.onInitializeAccessibilityNodeInfo(node);
          check(node.getClassName().equals("android.widget.Button"),"accessibility button role");
          check(node.isSelected()==Integer.valueOf(1).equals(tab.getTag()),"accessible selected state");node.recycle();
        }
        Bitmap bitmap=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);view.draw(new Canvas(bitmap));bitmap.recycle();check(true,"production matrix draw");
      }
    } finally {set(manager,"_currentTheme",oldTheme);rtl.setBoolean(null,oldRtl);preference("setGlass",new Class[]{boolean.class},oldGlass);}
    report.append("MATRIX 80 combinations: 2 themes, 2 directions, glass/solid, 2..6 tabs, 320/600dp\n");
  }
  void benchmark()throws Exception {
    View view=(View)bar;int width=(Integer)stat("tool.Screen","dp",new Class[]{float.class},360f);
    view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));view.layout(0,0,view.getMeasuredWidth(),view.getMeasuredHeight());
    Bitmap bitmap=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);
    Method draw=bar.getClass().getDeclaredMethod("onDraw",Canvas.class);draw.setAccessible(true);Object[] args={canvas};
    for(int i=0;i<200;i++)draw.invoke(bar,args);
    Debug.startAllocCounting();int before=Debug.getThreadAllocCount();long start=System.nanoTime();
    for(int i=0;i<2000;i++)draw.invoke(bar,args);
    long elapsed=System.nanoTime()-start;int after=Debug.getThreadAllocCount();Debug.stopAllocCounting();
    report.append("BENCH draws=2000 thread_allocations=").append(after-before).append(" nanos=").append(elapsed).append(" counter_before=").append(before).append(" counter_after=").append(after).append('\n');
    bitmap.recycle();
  }
  long usedHeap(){Runtime r=Runtime.getRuntime();return r.totalMemory()-r.freeMemory();}
  long soakBefore;
  void soak()throws Exception {
    int[] items={1,2,3,5,6,10};
    for(int i=0;i<40;i++){set(bar,"items",items);invokePrivate(bar,"rebuildTabs",new Class[]{});}
    System.gc();System.runFinalization();System.gc();soakBefore=usedHeap();
    for(int i=0;i<300;i++){
      set(bar,"items",Arrays.copyOf(items,2+i%5));invokePrivate(bar,"rebuildTabs",new Class[]{});
      LinearLayout tabs=(LinearLayout)field(bar,"tabs");tabs.getChildAt(0).setSelected(i%2==0);
      if(i%30==0){invokePrivate(bar,"showMenu",new Class[]{View.class,int.class},tabs.getChildAt(0),1);invokePrivate(bar,"dismissPopup",new Class[]{});}
    }
  }
  void finishSoak()throws Exception {
    System.gc();System.runFinalization();System.gc();long after=usedHeap();
    report.append("SOAK 300 rebuilds + 10 menu cycles after looper drain heap_before=").append(soakBefore).append(" heap_after=").append(after).append(" delta=").append(after-soakBefore).append('\n');
    check(after-soakBefore<4*1024*1024,"bounded retained heap after renderer/menu soak and looper drain");
  }
  @Override public void onCreate(Bundle arguments){super.onCreate(arguments);mode=arguments.getString("mode");start();}
  @Override public void onStart(){Bundle result=new Bundle();try {
    loader=getTargetContext().getClassLoader();Intent launch=getTargetContext().getPackageManager().getLaunchIntentForPackage(getTargetContext().getPackageName());launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(launch);Thread.sleep(2000);
    if("network".equals(mode)){
      List<?> articles=(List<?>)stat("data.NewsRssReader","fetch",new Class[]{String.class},"https://feeds.bbci.co.uk/news/rss.xml");check(!articles.isEmpty(),"live HTTPS RSS on this Android runtime");report.append("TOTAL ").append(checks).append(" checks API ").append(Build.VERSION.SDK_INT).append('\n');result.putString("stream",report.toString());finish(Activity.RESULT_OK,result);return;
    }
    if("native".equals(mode)){
      boolean available=cls("BuildConfig").getField("CALLS_AVAILABLE").getBoolean(null);String[] versions=(String[])stat("voip.VoIP","getAvailableVersions",new Class[]{boolean.class},false);check(available?versions.length>0:versions.length==0,"calls JNI versions agree with flavor availability");Object protocol=stat("voip.VoIP","getProtocol",new Class[]{});check(protocol!=null,"calls protocol created without starting a call");report.append("TOTAL ").append(checks).append(" checks API ").append(Build.VERSION.SDK_INT).append('\n');result.putString("stream",report.toString());finish(Activity.RESULT_OK,result);return;
    }
    if(!"bench".equals(mode)){parser();uiChecked(()->sources());}
    uiChecked(()->createFixture());Thread.sleep(1200);
    if(!"bench".equals(mode))uiChecked(()->renderMatrix());
    uiChecked(()->benchmark());
    if(!"bench".equals(mode))for(int i=0;i<3;i++){uiChecked(()->soak());Thread.sleep(1500);uiChecked(()->finishSoak());}
    report.append("TOTAL ").append(checks).append(" checks API ").append(Build.VERSION.SDK_INT).append('\n');
    try(FileOutputStream out=getTargetContext().openFileOutput("compat-validation.txt",0)){out.write(report.toString().getBytes("UTF-8"));}
    result.putString("stream",report.toString());finish(Activity.RESULT_OK,result);
  }catch(Throwable t){StringWriter error=new StringWriter();t.printStackTrace(new PrintWriter(error));result.putString("stream",report.toString()+error);finish(Activity.RESULT_CANCELED,result);
  }finally{try{uiChecked(()->{if(bar!=null)call(bar,"destroy",new Class[]{});if(fixture!=null)((ViewGroup)fixture.getParent()).removeView(fixture);});}catch(Exception ignored){}}}
}
