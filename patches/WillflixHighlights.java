package com.gathin.tvhome;

import android.app.Activity;
import android.content.Intent;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Private-build integration. Reads signed, local IPC snapshots; no account credentials or API polling. */
final class WillflixHighlights extends FrameLayout {
    private static final Uri FEED=Uri.parse("content://com.willyanlz.willflixtv.featured/featured");
    private static final String APP="com.willyanlz.willflixtv";
    private static final long ROTATION_INTERVAL_MS = 12_000L;
    private final Activity activity;
    private final RecyclerView grid;
    private final View continueRow;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final java.util.concurrent.ThreadPoolExecutor artIo=new java.util.concurrent.ThreadPoolExecutor(1,1,0,java.util.concurrent.TimeUnit.SECONDS,new java.util.concurrent.ArrayBlockingQueue<>(2),new java.util.concurrent.ThreadPoolExecutor.DiscardOldestPolicy());
    private final ImageView image;
    private final TextView title,description;
    private final android.util.LruCache<String,Bitmap> artwork=new android.util.LruCache<String,Bitmap>(8*1024*1024){protected int sizeOf(String key,Bitmap bitmap){return bitmap.getByteCount();}};
    private final List<Highlight> entries=new ArrayList<>();
    private volatile boolean active;
    private volatile int revision;
    private volatile String wantedArtUrl;
    private int index;
    private boolean hiddenShelf;
    private int previousShelfVisibility;
    private final Runnable rotate = this::advanceAutomatically;
    private final Runnable refresh=this::load;
    private final ContentObserver observer=new ContentObserver(main){public void onChange(boolean selfChange){if(active){main.removeCallbacks(refresh);main.postDelayed(refresh,300);}}};
    private static final class Highlight {
        String title,description,image,fallback,intent;
    }
    WillflixHighlights(Activity activity,RecyclerView grid,View continueRow,boolean reducedMotion){
        super(activity);this.activity=activity;this.grid=grid;this.continueRow=continueRow;
        setVisibility(GONE);setFocusable(true);setClickable(true);setId(R.id.willflix_highlights);setClipToOutline(true);
        GradientDrawable background=new GradientDrawable();background.setColor(0xff171923);background.setCornerRadius(dp(18));setBackground(background);
        image=new ImageView(activity);image.setScaleType(ImageView.ScaleType.CENTER_CROP);addView(image,new LayoutParams(-1,-1));
        View scrim=new View(activity);scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xf0080b12,0xdd080b12,0x33080b12}));addView(scrim,new LayoutParams(-1,-1));
        LinearLayout copy=new LinearLayout(activity);copy.setOrientation(LinearLayout.VERTICAL);copy.setGravity(Gravity.CENTER_VERTICAL);copy.setPadding(dp(24),dp(12),dp(24),dp(12));
        TextView eyebrow=label(10,0xccffffff);eyebrow.setText(R.string.fs_willflix_highlights);eyebrow.setLetterSpacing(0.08f);eyebrow.setSingleLine(true);
        title=label(30,Color.WHITE);title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);
        description=label(14,0xffeeeeee);description.setMaxLines(2);description.setEllipsize(TextUtils.TruncateAt.END);
        copy.addView(eyebrow);
        LinearLayout.LayoutParams titleParams=new LinearLayout.LayoutParams(-1,-2);titleParams.topMargin=dp(5);copy.addView(title,titleParams);
        LinearLayout.LayoutParams descriptionParams=new LinearLayout.LayoutParams(-1,-2);descriptionParams.topMargin=dp(5);copy.addView(description,descriptionParams);
        LinearLayout action=new LinearLayout(activity);action.setGravity(Gravity.CENTER_VERTICAL);
        ImageView play=new ImageView(activity);play.setImageResource(R.drawable.ic_media_play);action.addView(play,new LinearLayout.LayoutParams(dp(20),dp(20)));
        TextView actionLabel=label(12,Color.WHITE);actionLabel.setText(R.string.fs_willflix_open);action.addView(actionLabel,new LinearLayout.LayoutParams(-2,-2));
        LinearLayout.LayoutParams actionParams=new LinearLayout.LayoutParams(-1,dp(24));actionParams.topMargin=dp(8);copy.addView(action,actionParams);addView(copy,new LayoutParams(-1,-1));
        Motion.attachPillFocus(this,1.015f,1f,getResources().getDisplayMetrics().density,reducedMotion);FocusRingController.configure(this,1.015f,1f,18f,0);UiClickSound.attachFocusSound(this);
        setOnClickListener(v->open());
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private TextView label(int size,int color){TextView view=new TextView(activity);view.setTextSize(size);view.setTextColor(color);view.setTypeface(UiFont.family(activity,"sans-serif-medium",R.string.font_medium));return view;}
    void start(){
        stop();if(!FeaturePrefs.isWillflixHighlightsEnabled(activity)){entries.clear();updateVisibility();return;}
        active=true;
        try{activity.getContentResolver().registerContentObserver(FEED,true,observer);}catch(SecurityException ignored){}
        load();
        scheduleRotation();
    }

    private void advanceAutomatically() {
        if (!active) return;
        if (entries.size() > 1) moveHighlight(1);
        scheduleRotation();
    }

    private void scheduleRotation() {
        main.removeCallbacks(rotate);
        main.postDelayed(rotate, ROTATION_INTERVAL_MS);
    }

    private void moveHighlight(int direction) {
        index = (index + direction + entries.size()) % entries.size();
        bind();
    }
    void stop(){active=false;revision++;main.removeCallbacksAndMessages(null);artIo.getQueue().clear();try{activity.getContentResolver().unregisterContentObserver(observer);}catch(RuntimeException ignored){}}
    void close(){stop();io.shutdownNow();artIo.shutdownNow();artwork.evictAll();}
    private void load(){
        int request=++revision;
        io.execute(()->{List<Highlight> result=new ArrayList<>();try(Cursor cursor=activity.getContentResolver().query(FEED,new String[]{"title","description","poster","backdrop","intent_uri"},null,null,null)){
            if(cursor!=null)while(cursor.moveToNext()&&result.size()<10){Highlight item=new Highlight();item.title=cursor.getString(0);item.description=cursor.getString(1);item.fallback=cursor.getString(2);item.image=cursor.getString(3);item.intent=cursor.getString(4);if(item.description!=null&&!item.description.trim().isEmpty())result.add(item);}
        }catch(RuntimeException ignored){}
            main.post(()->{if(active&&request==revision){entries.clear();entries.addAll(result);index=0;bind();updateVisibility();}});
        });
    }
    private void bind(){
        if(entries.isEmpty()){image.setImageDrawable(null);return;}
        Highlight item=entries.get(index);title.setText(item.title);description.setText(item.description==null?"":item.description.replaceFirst("(?is)^.*?sinopse\\s*:\\s*", "").trim());setContentDescription(item.title+", "+activity.getString(R.string.fs_willflix_open));
        String url=item.image==null||item.image.isEmpty()?item.fallback:item.image;
        wantedArtUrl=url;image.setTag(url);Bitmap cached=url==null?null:artwork.get(url);image.setImageBitmap(cached);
        int request=revision;
        artIo.getQueue().clear();
        if(cached==null)artIo.execute(()->{
            if(!active||request!=revision||!java.util.Objects.equals(wantedArtUrl,url))return;
            Bitmap bitmap=loadArt(url);
            if(bitmap==null&&item.fallback!=null&&!item.fallback.equals(url))bitmap=loadArt(item.fallback);
            if(bitmap!=null&&url!=null)artwork.put(url,bitmap);Bitmap ready=bitmap;
            main.post(()->{if(active&&request==revision&&java.util.Objects.equals(image.getTag(),url))image.setImageBitmap(ready);});
        });
        Highlight next=entries.get((index+1)%entries.size());String nextUrl=next.image==null||next.image.isEmpty()?next.fallback:next.image;
        if(nextUrl!=null&&artwork.get(nextUrl)==null)artIo.execute(()->{if(active&&request==revision){Bitmap bitmap=loadArt(nextUrl);if(bitmap!=null)artwork.put(nextUrl,bitmap);}});
    }
    private Bitmap loadArt(String url){if(url==null||!url.startsWith("https://"))return null;return TrendingPicksRepository.loadCachedBitmap(activity,url,Math.min(1280,getResources().getDisplayMetrics().widthPixels));}
    private void updateVisibility(){
        boolean show=active&&!entries.isEmpty();
        boolean wasShown=getVisibility()==VISIBLE;
        setVisibility(show?VISIBLE:GONE);
        View shelf=activity.findViewById(R.id.hero);
        if(shelf!=null){if(show){if(!hiddenShelf)previousShelfVisibility=shelf.getVisibility();shelf.setVisibility(INVISIBLE);hiddenShelf=true;}else if(hiddenShelf){shelf.setVisibility(previousShelfVisibility);hiddenShelf=false;}}
        // Complete an explicit Home landing if the user has not started navigating.
        if(show&&!wasShown){
            main.post(()->{
                if(activity instanceof MainActivity){
                    ((MainActivity)activity).landAtFeaturedTop();
                }
            });
        }
    }
    private void open(){
        if(entries.isEmpty())return;
        try{Intent intent=Intent.parseUri(entries.get(index).intent,Intent.URI_INTENT_SCHEME);if(intent.getComponent()==null||!APP.equals(intent.getComponent().getPackageName()))throw new SecurityException();intent.setPackage(APP);intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);activity.startActivity(intent);}
        catch(Exception unavailable){Toast.makeText(activity,R.string.not_available,Toast.LENGTH_SHORT).show();}
    }
    boolean navigate(KeyEvent event,View topButtons,int columns){
        if(!isShown()||event.getAction()!=KeyEvent.ACTION_DOWN)return false;
        int key=event.getKeyCode();View focus=activity.getCurrentFocus();
        if(hasFocus()){
            if(key==KeyEvent.KEYCODE_DPAD_DOWN){
                if(continueRow!=null&&continueRow.isShown())return continueRow.requestFocus(View.FOCUS_DOWN);
                grid.scrollToPosition(0);grid.post(()->{View first=grid.getLayoutManager().findViewByPosition(0);if(first!=null)first.requestFocus();});return true;
            }
            if(key==KeyEvent.KEYCODE_DPAD_UP){if(topButtons!=null)return topButtons.requestFocus(View.FOCUS_UP);return true;}
            if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (!entries.isEmpty()) moveHighlight(key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1);
                scheduleRotation();
                return true;
            }
        }
        if(continueRow!=null&&continueRow.hasFocus()&&key==KeyEvent.KEYCODE_DPAD_UP)return requestFocus();
        RecyclerView.ViewHolder holder=focus==null?null:grid.findContainingViewHolder(focus);
        if(holder!=null&&holder.getBindingAdapterPosition()>=0&&holder.getBindingAdapterPosition()<columns&&key==KeyEvent.KEYCODE_DPAD_UP
                &&(continueRow==null||!continueRow.isShown()))return requestFocus();
        if(topButtons!=null&&focus!=null&&FocusRingController.isDescendantOf(focus,topButtons)&&key==KeyEvent.KEYCODE_DPAD_DOWN)return requestFocus();
        return false;
    }
}
