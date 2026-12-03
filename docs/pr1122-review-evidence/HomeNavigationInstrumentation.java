package org.example.tgx.homebartest;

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

public final class HomeNavigationInstrumentation extends Instrumentation {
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
  void screenshot(String name)throws Exception{uiChecked(()->{View view=(View)bar;Bitmap bitmap=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);view.draw(new Canvas(bitmap));try(FileOutputStream out=getTargetContext().openFileOutput(name,0)){bitmap.compress(Bitmap.CompressFormat.PNG,100,out);}});}
  void sourceEditor()throws Exception{
    uiChecked(()->{View view=(View)call(current(),"getValue",new Class[]{});View button=view.findViewById(cls("R$id").getField("btn_tgxNewsSources").getInt(null));check(button!=null&&button.performClick(),"open source editor from news");});
    waitFor(()->current().getClass().getSimpleName().equals("SettingsNewsSourcesController")&&!(Boolean)call(navigation,"isAnimating",new Class[]{}),"source editor ready",10);
  }
  void customFeed()throws Exception{
    long account=(Long)field(current(),"account");
    Map<?,?> followed=(Map<?,?>)field(current(),"channels");
    String excluded=followed.isEmpty()?null:(String)followed.keySet().iterator().next();
    List<?> previous=(List<?>)stat("unsorted.NewsSources","get",new Class[]{long.class},account);
    boolean following=(Boolean)stat("unsorted.NewsSources","following",new Class[]{long.class},account);
    Class<?> sourceType=cls("unsorted.NewsSources$Source");
    Object source=sourceType.getConstructor(String.class,String.class,boolean.class,boolean.class).newInstance("https://feeds.bbci.co.uk/news/rss.xml","Temporary RSS validation",false,true);
    try{
      uiChecked(()->{stat("unsorted.NewsSources","save",new Class[]{long.class,List.class},account,Collections.singletonList(source));stat("unsorted.NewsSources","setFollowing",new Class[]{long.class,boolean.class},account,false);});
      sourceEditor();
      Thread.sleep(400);image("news-sources.png",getUiAutomation().takeScreenshot());
      uiChecked(()->call(navigation,"navigateBack",new Class[]{}));
      waitFor(()->current().getClass().getSimpleName().equals("NewsController")&&!(Boolean)call(navigation,"isAnimating",new Class[]{}),"return to custom feed",10);
      waitFor(()->!(Boolean)field(current(),"loading"),"configured RSS load completed",25);
      uiChecked(()->{check(((List<?>)field(current(),"errors")).isEmpty(),"configured RSS source has no errors");List<?> entries=(List<?>)field(current(),"entries");check(!entries.isEmpty(),"configured feed displays articles in news");check(field(entries.get(0),"article")!=null,"RSS article rendered in shared timeline");});
      sourceEditor();
      uiChecked(()->{Object disabled=sourceType.getConstructor(String.class,String.class,boolean.class,boolean.class).newInstance("https://feeds.bbci.co.uk/news/rss.xml","Temporary RSS validation",false,false);stat("unsorted.NewsSources","save",new Class[]{long.class,List.class},account,Collections.singletonList(disabled));call(navigation,"navigateBack",new Class[]{});});
      waitFor(()->current().getClass().getSimpleName().equals("NewsController")&&!(Boolean)call(navigation,"isAnimating",new Class[]{}),"return after disabling source",10);
      uiChecked(()->check(((List<?>)field(current(),"entries")).isEmpty(),"disabled source removed from timeline"));
      if(excluded!=null){
        uiChecked(()->{Object disabled=sourceType.getConstructor(String.class,String.class,boolean.class,boolean.class).newInstance(excluded,"Excluded channel fixture",true,false);stat("unsorted.NewsSources","save",new Class[]{long.class,List.class},account,Collections.singletonList(disabled));stat("unsorted.NewsSources","setFollowing",new Class[]{long.class,boolean.class},account,true);});
        sourceEditor();uiChecked(()->call(navigation,"navigateBack",new Class[]{}));
        waitFor(()->current().getClass().getSimpleName().equals("NewsController")&&!(Boolean)call(navigation,"isAnimating",new Class[]{}),"return after excluding followed channel",10);
        waitFor(()->!(Boolean)field(current(),"loading"),"followed channel exclusion loaded",40);
        uiChecked(()->check(!((Map<?,?>)field(current(),"channels")).containsKey(excluded),"explicitly disabled channel stays excluded from followed feed"));
      }
    }finally{
      uiChecked(()->{stat("unsorted.NewsSources","save",new Class[]{long.class,List.class},account,previous);stat("unsorted.NewsSources","setFollowing",new Class[]{long.class,boolean.class},account,following);});
    }
  }
  void navigation()throws Exception{
    waitFor(()->{navigation=call(activity,"navigation",new Class[]{});Object root=call(call(navigation,"getStack",new Class[]{}),"get",new Class[]{int.class},0);return root!=null&&root.getClass().getSimpleName().equals("MainController")&&(Boolean)call(call(root,"tdlib",new Class[]{}),"isAuthorized",new Class[]{});},"authorized main screen available",35);
    bar=field(navigation,"homeNavigationBar");
    Object originalMain=current();
    boolean oldEnabled=(Boolean)preference("enabled",new Class[]{}),oldGlass=(Boolean)preference("glass",new Class[]{});
    int[] oldItems=(int[])preference("items",new Class[]{});
    try{
      uiChecked(()->call(stat("unsorted.Settings","instance",new Class[]{}),"remove",new Class[]{String.class},"home_navigation_enabled"));
      check(!(Boolean)preference("enabled",new Class[]{}),"unset bottom navigation preference defaults to disabled");
      uiChecked(()->{preference("setEnabled",new Class[]{boolean.class},true);preference("setGlass",new Class[]{boolean.class},true);preference("setItems",new Class[]{int[].class},new int[]{10,1,2,3,4});});
      waitFor(()->((View)bar).isShown(),"bottom bar visible",10);
      Thread.sleep(1200);
      captureHome("after.png");
      screenshot("bottom-bar-default.png");
      uiChecked(()->check(((LinearLayout)field(bar,"tabs")).getChildCount()==5,"five configured tabs shown"));
      uiChecked(()->{LinearLayout buttons=(LinearLayout)field(bar,"tabs");View first=buttons.getChildAt(0);call(bar,"refreshColors",new Class[]{});check(buttons.getChildAt(0)==first,"theme refresh preserves tab views and avatar receivers");});
      tab(2,"PeopleController");
      tab(3,"SettingsController");
      uiChecked(()->check((Integer)call(navigation,"getStackSize",new Class[]{})==2,"switching tabs does not grow back stack"));
      tab(4,"ProfileController");
      tab(10,"NewsController");
      waitFor(()->!(Boolean)field(current(),"loading"),"channel feed finishes loading",40);
      uiChecked(()->check(((List<?>)field(current(),"errors")).isEmpty(),"followed-channel history requests succeed"));
      uiChecked(()->{Object controller=current();View view=(View)call(controller,"getValue",new Class[]{});int id=cls("R$id").getField("btn_tgxNewsSources").getInt(null);View button=view.findViewById(id);check(button!=null&&button.performClick(),"news source settings entry works");});
      waitFor(()->current().getClass().getSimpleName().equals("SettingsNewsSourcesController")&&!(Boolean)call(navigation,"isAnimating",new Class[]{}),"news source editor opened",10);
      uiChecked(()->check(((View)bar).getVisibility()==View.GONE,"bar hidden on nested settings"));
      uiChecked(()->call(navigation,"navigateBack",new Class[]{}));
      waitFor(()->current().getClass().getSimpleName().equals("NewsController")&&!(Boolean)call(navigation,"isAnimating",new Class[]{}),"return from sources retains news screen",10);
      customFeed();
      tab(1,"MainController");
      uiChecked(()->check(current()==originalMain,"original main controller retained"));
      uiChecked(()->{LinearLayout buttons=(LinearLayout)field(bar,"tabs");buttons.getChildAt(buttons.getChildCount()-1).performLongClick();PopupWindow popup=(PopupWindow)field(bar,"popup");check(popup!=null&&popup.isShowing(),"long-press menu opened");check(!(popup.getContentView().getBackground() instanceof android.graphics.drawable.GradientDrawable),"menu uses blurred translucent backdrop");popup.dismiss();});
      uiChecked(()->{preference("setItems",new Class[]{int[].class},new int[]{1,5,6,7,2,10});});
      waitFor(()->((LinearLayout)field(bar,"tabs")).getChildCount()==6,"six custom destinations shown",10);
      tab(5,"CallListController");
      tab(7,"ChatsController");
      tab(6,"MessagesController");
      tab(1,"MainController");
      uiChecked(()->{Object root=current();Object editor=cls("ui.SettingsBottomNavigationController").getConstructor(Context.class,cls("telegram.Tdlib")).newInstance(activity,call(root,"tdlib",new Class[]{}));call(navigation,"navigateTo",new Class[]{cls("navigation.ViewController")},editor);});
      waitFor(()->current().getClass().getSimpleName().equals("SettingsBottomNavigationController")&&!(Boolean)call(navigation,"isAnimating",new Class[]{}),"navigation settings opened",10);
      Thread.sleep(400);image("navigation-settings.png",getUiAutomation().takeScreenshot());
      uiChecked(()->{View view=(View)call(current(),"getValue",new Class[]{});View toggle=view.findViewById(cls("R$id").getField("btn_tgxBottomNavigationEnabled").getInt(null));check(toggle!=null&&toggle.performClick(),"settings switch actionable");check(!(Boolean)preference("enabled",new Class[]{}),"settings switch persisted disabled state");toggle=view.findViewById(cls("R$id").getField("btn_tgxBottomNavigationEnabled").getInt(null));check(toggle!=null&&toggle.performClick(),"settings switch can re-enable bar");call(navigation,"navigateBack",new Class[]{});});
      waitFor(()->current().getClass().getSimpleName().equals("MainController")&&!(Boolean)call(navigation,"isAnimating",new Class[]{}),"return after editing navigation",10);
      uiChecked(()->{preference("setEnabled",new Class[]{boolean.class},false);check(((View)bar).getVisibility()==View.GONE,"bar can be disabled");preference("setEnabled",new Class[]{boolean.class},true);check(((View)bar).getVisibility()==View.VISIBLE,"bar can be re-enabled");});
      uiChecked(()->{
        int safe=(Integer)field(navigation,"bottomInsetWithoutIme");Method set=navigation.getClass().getDeclaredMethod("setBottomInset",int.class,int.class);set.setAccessible(true);set.invoke(navigation,safe+600,safe);check(((View)bar).getVisibility()==View.GONE,"keyboard hides bar");set.invoke(navigation,safe,safe);check(((View)bar).getVisibility()==View.VISIBLE,"bar returns after keyboard closes");
      });
      uiChecked(()->{preference("setItems",new Class[]{int[].class},new int[]{10,1,2,3,4});preference("setGlass",new Class[]{boolean.class},false);});
      screenshot("bottom-bar-solid.png");
    }finally{
      uiChecked(()->{preference("setItems",new Class[]{int[].class},oldItems);preference("setGlass",new Class[]{boolean.class},oldGlass);preference("setEnabled",new Class[]{boolean.class},oldEnabled);});
    }
  }
  void recording()throws Exception {
    waitFor(()->{navigation=call(activity,"navigation",new Class[]{});return current()!=null&&current().getClass().getSimpleName().equals("MainController");},"recording main available",35);
    bar=field(navigation,"homeNavigationBar");boolean oldEnabled=(Boolean)preference("enabled",new Class[]{});int[] oldItems=(int[])preference("items",new Class[]{});
    Object root=current();View content=(View)call(root,"getValue",new Class[]{});int oldFlags=activity.getWindow().getAttributes().flags;
    try {
      uiChecked(()->{preference("setItems",new Class[]{int[].class},new int[]{10,1,2,3,4});preference("setEnabled",new Class[]{boolean.class},true);});
      waitFor(()->((View)bar).isShown(),"recording bar available",10);
      captureHome("recording-home.png");
      ui(()->{content.setAlpha(0);activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);});Thread.sleep(400);
      try(FileOutputStream out=getTargetContext().openFileOutput("recording-ready",0)){out.write(1);}
      Thread.sleep(3500);
      uiChecked(()->{LinearLayout buttons=(LinearLayout)field(bar,"tabs");buttons.getChildAt(buttons.getChildCount()-1).performLongClick();});
      Thread.sleep(1400);
      uiChecked(()->{PopupWindow popup=(PopupWindow)field(bar,"popup");check(popup!=null&&popup.isShowing(),"recorded menu visible");popup.dismiss();});
      Thread.sleep(2200);
    } finally {uiChecked(()->{content.setAlpha(1);activity.getWindow().setFlags(oldFlags,WindowManager.LayoutParams.FLAG_SECURE);preference("setItems",new Class[]{int[].class},oldItems);preference("setEnabled",new Class[]{boolean.class},oldEnabled);});}
  }
  String mode;
  void image(String name,Bitmap bitmap)throws Exception {try(FileOutputStream out=getTargetContext().openFileOutput(name,0)){bitmap.compress(Bitmap.CompressFormat.PNG,100,out);}bitmap.recycle();}
  void captureHome(String name)throws Exception {
    Object root=current();View content=(View)call(root,"getValue",new Class[]{});float alpha=content.getAlpha();
    uiChecked(()->{content.setAlpha(0);if(bar!=null){LinearLayout buttons=(LinearLayout)field(bar,"tabs");for(int i=0;i<buttons.getChildCount();i++){ViewGroup tab=(ViewGroup)buttons.getChildAt(i);for(int j=0;j<tab.getChildCount();j++){View child=tab.getChildAt(j);if(child.getClass().getSimpleName().equals("AvatarView"))call(child,"setUser",new Class[]{cls("telegram.Tdlib"),long.class,boolean.class},call(root,"tdlib",new Class[]{}),0L,false);}}}});
    int previousFlags=activity.getWindow().getAttributes().flags;
    ui(()->activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE));
    Thread.sleep(600);image(name,getUiAutomation().takeScreenshot());
    ui(()->{content.setAlpha(alpha);activity.getWindow().setFlags(previousFlags,WindowManager.LayoutParams.FLAG_SECURE);});
  }
  void baseline()throws Exception {
    waitFor(()->{navigation=call(activity,"navigation",new Class[]{});Object root=current();return root!=null&&root.getClass().getSimpleName().equals("MainController");},"baseline main available",35);
    captureHome("before.png");
  }

  void navigationStress()throws Exception {
    waitFor(()->{navigation=call(activity,"navigation",new Class[]{});return current()!=null&&current().getClass().getSimpleName().equals("MainController");},"stress main available",35);
    bar=field(navigation,"homeNavigationBar");Object root=current();boolean oldEnabled=(Boolean)preference("enabled",new Class[]{});int[] oldItems=(int[])preference("items",new Class[]{});
    try {
      uiChecked(()->{preference("setItems",new Class[]{int[].class},new int[]{1,2,3});preference("setEnabled",new Class[]{boolean.class},true);});
      waitFor(()->((View)bar).isShown(),"stress navigation ready",10);
      for(int round=0;round<45;round++){
        tab(2,"PeopleController");tab(3,"SettingsController");
        uiChecked(()->check((Integer)call(navigation,"getStackSize",new Class[]{})==2,"stress stack stays bounded"));
        tab(1,"MainController");
        uiChecked(()->check(current()==root&&((Integer)call(navigation,"getStackSize",new Class[]{})==1),"stress main identity and stack retained"));
      }
      Thread.sleep(1500);
      report.append("STRESS 135 root transitions over 45 rounds\n");
    }finally{uiChecked(()->{preference("setItems",new Class[]{int[].class},oldItems);preference("setEnabled",new Class[]{boolean.class},oldEnabled);});}
  }
  @Override public void onCreate(Bundle arguments){super.onCreate(arguments);mode=arguments.getString("mode", "feature");start();}
  @Override public void onStart(){Bundle result=new Bundle();try{
    loader=getTargetContext().getClassLoader();Intent launch=getTargetContext().getPackageManager().getLaunchIntentForPackage(getTargetContext().getPackageName());launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(launch);
    if(mode.equals("baseline")){baseline();result.putString("stream",report.toString());finish(Activity.RESULT_OK,result);return;}
    if(mode.equals("record")){recording();result.putString("stream",report.toString());finish(Activity.RESULT_OK,result);return;}
    if(mode.equals("stress")){navigationStress();result.putString("stream",report.toString());finish(Activity.RESULT_OK,result);return;}
    parser();uiChecked(()->sources());navigation();
    List<?> external=(List<?>)stat("data.NewsRssReader","fetch",new Class[]{String.class},"https://feeds.bbci.co.uk/news/rss.xml");check(!external.isEmpty(),"live HTTPS RSS feed fetched and parsed");
    report.append("TOTAL ").append(checks).append(" checks\n");
    try(FileOutputStream out=getTargetContext().openFileOutput("homebar-validation.txt",0)){out.write(report.toString().getBytes("UTF-8"));}
    result.putString("stream",report.toString());finish(Activity.RESULT_OK,result);
  }catch(Throwable t){StringWriter error=new StringWriter();t.printStackTrace(new PrintWriter(error));result.putString("stream",report.toString()+error);finish(Activity.RESULT_CANCELED,result);}}
}
