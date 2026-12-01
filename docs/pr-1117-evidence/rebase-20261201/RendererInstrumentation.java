package org.example.tgx.pr1117test;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;

/** External instrumentation: executes the production widget without changing app sources. */
public final class RendererInstrumentation extends Instrumentation {
  ClassLoader loader;
  Activity activity;
  int checks;
  StringBuilder report = new StringBuilder();
  int colorId(String name) throws Exception { return cls("theme.ColorId").getField(name).getInt(null); }
  Class<?> cls(String name) throws Exception { return loader.loadClass("org.thunderdog.challegram." + name); }
  Object call(Object o, String name, Class<?>[] types, Object... args) throws Exception { return o.getClass().getMethod(name, types).invoke(o, args); }
  int color(String name) throws Exception { return (Integer) cls("theme.Theme").getMethod("getColor", int.class).invoke(null, colorId(name)); }
  void check(boolean condition, String label) { if (!condition) throw new AssertionError(label); checks++; report.append("PASS ").append(label).append('\n'); }
  Bitmap render(View view, int background) {
    view.measure(View.MeasureSpec.makeMeasureSpec(440, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(154, View.MeasureSpec.EXACTLY));
    view.layout(0, 0, 440, 154);
    Bitmap bitmap = Bitmap.createBitmap(440,154,Bitmap.Config.ARGB_8888);
    Canvas canvas = new Canvas(bitmap); canvas.drawColor(background); view.draw(canvas); return bitmap;
  }
  int count(Bitmap bitmap, int color, Rect rect) {
    int n=0;
    for(int y=rect.top;y<rect.bottom;y++) for(int x=rect.left;x<rect.right;x++) if(bitmap.getPixel(x,y)==color) n++;
    return n;
  }
  Rect bounds(Bitmap bitmap, int color) {
    Rect r=new Rect(bitmap.getWidth(),bitmap.getHeight(),0,0);
    for(int y=0;y<bitmap.getHeight();y++) for(int x=0;x<bitmap.getWidth();x++) if(bitmap.getPixel(x,y)==color) {r.left=Math.min(r.left,x);r.top=Math.min(r.top,y);r.right=Math.max(r.right,x+1);r.bottom=Math.max(r.bottom,y+1);}
    return r;
  }
  int hash(Bitmap bitmap) {
    int[] pixels=new int[bitmap.getWidth()*bitmap.getHeight()];bitmap.getPixels(pixels,0,bitmap.getWidth(),0,0,bitmap.getWidth(),bitmap.getHeight());return Arrays.hashCode(pixels);
  }
  void execute() throws Exception {
    loader=getTargetContext().getClassLoader();
    Class<?> itemClass=cls("navigation.ViewPagerTopView$Item"), counterClass=cls("util.text.Counter");
    int icon=cls("R$drawable").getField("baseline_folder_24").getInt(null);
    Bitmap sheet=Bitmap.createBitmap(1320,8*188+60,Bitmap.Config.ARGB_8888);
    Canvas out=new Canvas(sheet);out.drawColor(Color.WHITE);
    Paint caption=new Paint(Paint.ANTI_ALIAS_FLAG);caption.setColor(Color.BLACK);caption.setTextSize(23);
    out.drawText("PR #1117: native renderer fixtures (green / violet / reset)",12,32,caption);
    Rect whole=new Rect(0,0,440,154);
    int row=0;
    for(boolean bottom:new boolean[]{false,true}) for(int path=0;path<4;path++) {
      View view=(View)cls("navigation.ViewPagerTopView").getConstructor(Context.class).newInstance(activity);
      view.setLayoutParams(new ViewGroup.LayoutParams(440,154));
      call(view,"setUseDarkBackground",new Class[]{boolean.class},bottom);
      call(view,"setDrawSelectionAtTop",new Class[]{boolean.class},bottom);
      String fallback=bottom?"headerLightText":"headerTabActiveText";
      call(view,"setTextFromToColorId",new Class[]{int.class,int.class},colorId(bottom?"headerLightText":"headerTabInactiveText"),colorId(fallback));
      Object counter=null;
      if(path<2) {
        Object builder=cls("util.text.Counter$Builder").getConstructor().newInstance();
        call(builder,"callback",new Class[]{View.class},view);
        call(builder,"noBackground",new Class[]{});
        call(builder,"textColor",new Class[]{int.class},colorId(fallback));
        counter=call(builder,"build",new Class[]{});
        call(counter,"setCount",new Class[]{int.class,boolean.class},2,false);
      }
      String label=(path==0||path==2)?"Folder":null;
      Constructor<?> constructor=itemClass.getConstructor(CharSequence.class,int.class,counterClass);
      Object previous=null;Rect iconBounds=null;
      Bitmap cached=(Bitmap)cls("tool.Icons").getMethod("getBitmap",int.class).invoke(null,icon);
      int originalHash=hash(cached);
      String name=(bottom?"bottom":"top")+" / "+new String[]{"label+counter","counter","label","icon"}[path];
      out.drawText(name,12,60+row*188+24,caption);
      for(int stage=0;stage<3;stage++) {
        Object item=constructor.newInstance(label,icon,counter);
        call(item,"setIconColorId",new Class[]{int.class},colorId(new String[]{"avatarGreen","avatarViolet","NONE"}[stage]));
        if(previous!=null) check(!previous.equals(item),name+" color-only item update "+stage);
        call(view,"setItems",new Class[]{List.class},Collections.singletonList(item));
        call(view,"setSelectionFactor",new Class[]{float.class},0f);
        Bitmap frame=render(view,color(bottom?"headerLightBackground":"headerBackground"));
        if(stage==0) {iconBounds=bounds(frame,color("avatarGreen"));check(count(frame,color("avatarGreen"),whole)>20,name+" green visible");}
        if(stage==1) {check(count(frame,color("avatarViolet"),whole)>20,name+" violet visible");check(count(frame,color("avatarGreen"),whole)==0,name+" green removed");}
        if(stage==2) {check(count(frame,color(fallback),iconBounds)>20,name+" reset fallback inside icon bounds");check(count(frame,color("avatarGreen"),whole)==0&&count(frame,color("avatarViolet"),whole)==0,name+" custom tint removed");}
        out.drawBitmap(frame,stage*440,60+row*188+34,null);previous=item;
      }
      check(hash(cached)==originalHash,name+" shared icon bitmap unchanged");
      call(view,"performDestroy",new Class[]{});row++;
    }
    try(FileOutputStream stream=getTargetContext().openFileOutput("pr1117-renderer.png",0)){sheet.compress(Bitmap.CompressFormat.PNG,100,stream);}
    report.append("TOTAL ").append(checks).append(" checks; 24 production-widget renders; 8 paths/placements\n");
    try(FileOutputStream stream=getTargetContext().openFileOutput("pr1117-renderer.txt",0)){stream.write(report.toString().getBytes("UTF-8"));}
  }
  @Override public void onCreate(Bundle args) {super.onCreate(args);start();}
  @Override public void onStart() {
    Bundle result=new Bundle();
    try {
      Intent intent=getTargetContext().getPackageManager().getLaunchIntentForPackage(getTargetContext().getPackageName());intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      activity=startActivitySync(intent);
      final Throwable[] failure={null};
      runOnMainSync(()->{try{execute();}catch(Throwable t){failure[0]=t;}});
      if(failure[0]!=null) throw new RuntimeException(failure[0]);
      result.putString("stream",report.toString());finish(Activity.RESULT_OK,result);
    }catch(Throwable t){StringWriter sw=new StringWriter();t.printStackTrace(new PrintWriter(sw));result.putString("stream",sw.toString());finish(Activity.RESULT_CANCELED,result);}
  }
}
