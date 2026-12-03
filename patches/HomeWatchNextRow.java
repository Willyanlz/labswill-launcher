package com.gathin.tvhome;

import android.app.Activity;
import android.content.Intent;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.tv.TvContract;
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
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Optional home rail. Provider notifications replace polling; RecyclerView loads visible artwork only. */
final class HomeWatchNextRow extends LinearLayout {
    private static final ExecutorService QUERY = Executors.newSingleThreadExecutor();
    private static final ExecutorService ART = Executors.newFixedThreadPool(2);
    private final Activity activity;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final RecyclerView cards;
    private final RailAdapter adapter = new RailAdapter();
    private volatile boolean active;
    private volatile int generation,lifecycle;
    private final boolean reducedMotion;
    private final Runnable refresh = this::load;
    private final ContentObserver observer = new ContentObserver(main) {
        @Override public void onChange(boolean selfChange) {
            if (active) { main.removeCallbacks(refresh); main.postDelayed(refresh, 400); }
        }
    };
    HomeWatchNextRow(Activity activity,boolean reducedMotion) {
        super(activity); this.activity=activity;
        this.reducedMotion=reducedMotion;
        setId(R.id.home_watch_next);setOrientation(VERTICAL);setVisibility(GONE);
        setPadding(dp(8),dp(8),dp(8),dp(6));setClipChildren(false);setClipToPadding(false);
        TextView heading=new TextView(activity);heading.setText(R.string.fs_watch_next);heading.setTextSize(18);heading.setTextColor(Color.WHITE);
        heading.setTypeface(UiFont.family(activity,"sans-serif-medium",R.string.font_medium));addView(heading,new LayoutParams(-1,dp(28)));
        cards=new RecyclerView(activity);cards.setLayoutManager(new LinearLayoutManager(activity,RecyclerView.HORIZONTAL,false));
        cards.setItemAnimator(null);cards.setClipToPadding(false);cards.setPadding(dp(4),dp(5),dp(4),dp(5));cards.setAdapter(adapter);
        addView(cards,new LayoutParams(-1,dp(134)));PointerSupport.install(this);
    }
    private int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }
    void start() {
        stop();
        if (!FeaturePrefs.isHomeWatchNextEnabled(activity)||!FeaturePrefs.isWatchNextEnabled(activity)||!WatchNextRepository.hasPermission(activity)) {setVisibility(GONE);return;}
        active=true;
        try {
            activity.getContentResolver().registerContentObserver(TvContract.WatchNextPrograms.CONTENT_URI,true,observer);
            activity.getContentResolver().registerContentObserver(TvContract.PreviewPrograms.CONTENT_URI,true,observer);
        } catch (SecurityException denied) {stop();setVisibility(GONE);return;}
        load();
    }
    void stop() {
        active=false;generation++;lifecycle++;main.removeCallbacksAndMessages(null);
        try {activity.getContentResolver().unregisterContentObserver(observer);} catch (RuntimeException ignored) { }
    }
    private void load() {
        if(!active)return;
        int request=++generation;
        QUERY.execute(()->{
            if(!active||request!=generation)return;
            List<WatchNextRepository.Item> result=WatchNextRepository.load(activity);
            main.post(()->{if(active&&request==generation&&!activity.isDestroyed()){
                adapter.submit(result);setVisibility(result.isEmpty()?GONE:VISIBLE);
            }});
        });
    }
    boolean navigate(KeyEvent event,RecyclerView grid,int columns,View topButtons) {
        if(!isShown()||event.getAction()!=KeyEvent.ACTION_DOWN)return false;
        int code=event.getKeyCode();View focus=activity.getCurrentFocus();
        if(hasFocus()&&code==KeyEvent.KEYCODE_DPAD_UP){if(topButtons!=null){ArrayList<View> targets=new ArrayList<>();topButtons.addFocusables(targets,View.FOCUS_UP);for(View target:targets)if(target.isShown())return target.requestFocus();}return true;}
        if(hasFocus()&&code==KeyEvent.KEYCODE_DPAD_DOWN){grid.scrollToPosition(0);grid.post(()->{View first=grid.getLayoutManager().findViewByPosition(0);if(first!=null)first.requestFocus();else grid.requestFocus();});return true;}
        boolean fromHeader=topButtons!=null&&focus!=null&&FocusRingController.isDescendantOf(focus,topButtons)&&code==KeyEvent.KEYCODE_DPAD_DOWN;
        RecyclerView.ViewHolder holder=focus==null?null:grid.findContainingViewHolder(focus);
        boolean fromFirstRow=holder!=null&&holder.getBindingAdapterPosition()>=0&&holder.getBindingAdapterPosition()<columns&&code==KeyEvent.KEYCODE_DPAD_UP;
        if(fromHeader||fromFirstRow){View first=cards.getLayoutManager().findViewByPosition(0);if(first!=null)first.requestFocus();else cards.requestFocus();return true;}
        return false;
    }
    private static String key(WatchNextRepository.Item item) {return item.pkg+"|"+(item.intentUri==null?item.title:item.intentUri);}
    private final class RailAdapter extends RecyclerView.Adapter<Card> {
        private List<WatchNextRepository.Item> items=Collections.emptyList();
        RailAdapter(){setHasStableIds(true);}
        void submit(List<WatchNextRepository.Item> next) {
            List<WatchNextRepository.Item> old=items;
            DiffUtil.DiffResult diff=DiffUtil.calculateDiff(new DiffUtil.Callback(){
                public int getOldListSize(){return old.size();}public int getNewListSize(){return next.size();}
                public boolean areItemsTheSame(int a,int b){return key(old.get(a)).equals(key(next.get(b)));}
                public boolean areContentsTheSame(int a,int b){WatchNextRepository.Item x=old.get(a),y=next.get(b);return x.title.equals(y.title)&&Objects.equals(x.episode,y.episode)&&x.positionMs==y.positionMs&&x.durationMs==y.durationMs&&Objects.equals(x.artworkUri,y.artworkUri);}
            });items=new ArrayList<>(next);diff.dispatchUpdatesTo(this);
        }
        public int getItemCount(){return items.size();}
        public long getItemId(int position){long hash=0xcbf29ce484222325L;for(char c:key(items.get(position)).toCharArray()){hash^=c;hash*=0x100000001b3L;}return hash;}
        @NonNull public Card onCreateViewHolder(@NonNull ViewGroup parent,int type){return new Card();}
        public void onBindViewHolder(@NonNull Card card,int position){card.bind(items.get(position));}
        public void onViewRecycled(@NonNull Card card){card.art.setTag(null);card.art.setImageDrawable(null);}
    }
    private final class Card extends RecyclerView.ViewHolder {
        final ImageView art=new ImageView(activity);
        final TextView title=new TextView(activity),subtitle=new TextView(activity);
        final ProgressBar progress=new ProgressBar(activity,null,android.R.attr.progressBarStyleHorizontal);
        Card(){super(new FrameLayout(activity));FrameLayout card=(FrameLayout)itemView;
            RecyclerView.LayoutParams size=new RecyclerView.LayoutParams(dp(200),dp(120));size.setMargins(dp(4),0,dp(8),0);card.setLayoutParams(size);
            card.setFocusable(true);card.setClickable(true);card.setId(View.generateViewId());card.setClipToOutline(true);
            GradientDrawable background=new GradientDrawable();background.setColor(0xff20212a);background.setCornerRadius(dp(12));card.setBackground(background);
            art.setScaleType(ImageView.ScaleType.CENTER_CROP);card.addView(art,new FrameLayout.LayoutParams(-1,-1));
            View scrim=new View(activity);scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x00101420,0xf0080a10}));card.addView(scrim,new FrameLayout.LayoutParams(-1,dp(75),Gravity.BOTTOM));
            LinearLayout meta=new LinearLayout(activity);meta.setOrientation(VERTICAL);meta.setPadding(dp(10),0,dp(10),dp(7));
            for(TextView label:new TextView[]{title,subtitle}){label.setSingleLine(true);label.setEllipsize(TextUtils.TruncateAt.END);label.setTextColor(Color.WHITE);label.setTypeface(UiFont.family(activity,"sans-serif-medium",R.string.font_medium));meta.addView(label);}
            title.setTextSize(14);subtitle.setTextSize(11);subtitle.setTextColor(0xffdddddd);progress.setMax(1000);progress.setFocusable(false);meta.addView(progress,new LayoutParams(-1,dp(4)));
            card.addView(meta,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
            Motion.attachPillFocus(card,1.04f,1f,getResources().getDisplayMetrics().density,reducedMotion);FocusRingController.configure(card,1.04f,1f,12f,0);UiClickSound.attachFocusSound(card);
        }
        void bind(WatchNextRepository.Item item){
            title.setText(item.title);subtitle.setText(item.episode==null?item.appName:item.episode+" · "+item.appName);
            float amount=item.progress();progress.setVisibility(amount<0?INVISIBLE:VISIBLE);progress.setProgress(Math.round(Math.max(0,amount)*1000));
            itemView.setContentDescription(item.title+", "+subtitle.getText()+(amount>0?", "+Math.round(amount*100)+"%":""));
            itemView.setOnClickListener(v->{Intent intent=WatchNextRepository.buildLaunchIntent(activity,item);if(intent!=null)try{activity.startActivity(intent);}catch(RuntimeException error){Toast.makeText(activity,R.string.not_available,Toast.LENGTH_SHORT).show();}});
            itemView.setOnLongClickListener(v->{FeaturePrefs.hideWatchNextItem(activity,item.hideKey());load();return true;});
            String url=item.artworkUri==null?"":item.artworkUri.toString();
            if(url.equals(art.getTag())&&art.getDrawable()!=null)return;art.setTag(url);art.setImageDrawable(null);int version=lifecycle;
            if(item.artworkUri==null)return;
            ART.execute(()->{if(!active||version!=lifecycle)return;Bitmap bitmap=null;try{
                if("https".equalsIgnoreCase(item.artworkUri.getScheme()))bitmap=TrendingPicksRepository.loadCachedBitmap(activity,url,dp(210));
                else {BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;try(InputStream input=activity.getContentResolver().openInputStream(item.artworkUri)){BitmapFactory.decodeStream(input,null,options);}options.inSampleSize=1;while(options.outWidth/options.inSampleSize>dp(420))options.inSampleSize*=2;options.inJustDecodeBounds=false;try(InputStream input=activity.getContentResolver().openInputStream(item.artworkUri)){bitmap=BitmapFactory.decodeStream(input,null,options);}}
            }catch(Exception ignored){}Bitmap ready=bitmap;main.post(()->{if(active&&version==lifecycle&&url.equals(art.getTag())&&ready!=null)art.setImageBitmap(ready);});});
        }
    }
}
