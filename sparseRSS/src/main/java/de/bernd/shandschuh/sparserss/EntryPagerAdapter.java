package de.bernd.shandschuh.sparserss;

import android.animation.ObjectAnimator;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import androidx.preference.PreferenceManager;

import androidx.core.widget.NestedScrollView;
import androidx.viewpager.widget.PagerAdapter;

import android.text.format.DateFormat;
import android.util.Xml.Encoding;
import android.view.Choreographer;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.amulyakhare.textdrawable.TextDrawable;
import com.bumptech.glide.Glide;

import net.dankito.readability4j.Article;
import net.dankito.readability4j.Readability4J;
import net.dankito.readability4j.extended.Readability4JExtended;

import org.jsoup.Jsoup;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import de.bernd.shandschuh.sparserss.provider.FeedData;
import de.bernd.shandschuh.sparserss.provider.FeedDataContentProvider;
import de.bernd.shandschuh.sparserss.util.BackgroundTask;
import de.bernd.shandschuh.sparserss.util.Diagnostics;
import de.bernd.shandschuh.sparserss.util.EntryQueries;
import de.bernd.shandschuh.sparserss.util.FeedPictures;
import de.bernd.shandschuh.sparserss.util.HtmlUtils;
import de.bernd.shandschuh.sparserss.util.PdfCache;
import de.bernd.shandschuh.sparserss.util.PdfCacheDecision;
import de.bernd.shandschuh.sparserss.util.PdfCacheIdentity;
import de.bernd.shandschuh.sparserss.util.PdfDownloader;
import de.bernd.shandschuh.sparserss.util.PdfLinks;
import de.bernd.shandschuh.sparserss.util.PdfPageWindow;
import de.bernd.shandschuh.sparserss.util.PdfRenderGeneration;
import de.bernd.shandschuh.sparserss.util.PdfWidthWait;
import de.jetwick.snacktory.HtmlFetcher;
import de.jetwick.snacktory.JResult;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class EntryPagerAdapter extends PagerAdapter {

    final private EntryActivity mContext;
    private int mAktuellePosition = -1;
    private int mAnzahlFeedeintraege;

    private DtoEntry mDtoEntry;

    /**
     * content://de.bernd.shandschuh.sparserss.provider.FeedData/feeds/2/entries
     * /8242 alle:
     * content://de.bernd.shandschuh.sparserss.provider.FeedData/entries/458
     */
    Uri mUri;

    /**
     * content://de.bernd.shandschuh.sparserss.provider.FeedData/feeds/2/entries
     * alle: content://de.bernd.shandschuh.sparserss.provider.FeedData/entries
     */
    Uri mParentUri;

    private ArrayList<String> mListeIdsAsString = new ArrayList<String>();

    // private boolean showRead; // EntriesListActivity gelesene anzeigen
    private String sortOrder = "date DESC";
    private int startPosition = -1;
    private String mSelectionFilter = null;

    class DtoEntry {
        String id;
        String feedId;
        boolean showPics;
        String link;
        String linkGrafik;
        String titel;
        String text;
        boolean isRead;
        boolean isFulltext;
        TextView viewTitel;
        WebView viewWeb;
        ImageView viewImage;
        ProgressBar progressBar;
        LinearLayout pdfContainer;
        TextView pdfError;
        Button pdfOpenBrowser;
        LinearLayout pdfPages;
        View pdfPageLayout;
        AsyncPdfLoad pdfLoad;
        boolean pdfPageDestroyed;
        int pdfGeneration;
        PdfLazyState pdfLazy;
        View.OnLayoutChangeListener pdfWidthWaitListener;
        Runnable pdfWidthWaitStart;
        Runnable pdfWidthWaitTimeout;
        int pdfWidthWaitGeneration;
        boolean pdfMeasureStarted;
        boolean pdfWidthFallbackUsed;
        int pdfFallbackMeasuredWidth;
    }

    private static final ExecutorService PDF_EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final int PDF_WIDTH_WAIT_TIMEOUT_MS = 1000;

    private static final class PdfLazyState {
        final int generation;
        final File file;
        volatile int targetWidth;
        int[] heights;
        ImageView[] views;
        Bitmap[] bitmaps;
        boolean[] rendering;
        LinearLayout pdfPages;
        NestedScrollView scrollView;
        View.OnLayoutChangeListener layoutListener;
        PdfPageRenderer renderer;
        volatile boolean closed;
        volatile int firstVisible;
        volatile int lastVisible;
        boolean hasKnownVisibleRange;
        boolean remeasuring;
        int renderGeneration;

        PdfLazyState(int generation, File file, int targetWidth) {
            this.generation = generation;
            this.file = file;
            this.targetWidth = targetWidth;
        }
    }

    public EntryPagerAdapter(EntryActivity context, int position, int anzahlFeedeintraege) {
        mContext = context;
        //mAnzahlFeedeintraege = anzahlFeedeintraege; wird in ermittleAlleIds() überschrieben
        mUri = mContext.getIntent().getData();
        // showRead =
        // mContext.getIntent().getBooleanExtra(EntriesListActivity.EXTRA_SHOWREAD,
        // true);
        mSelectionFilter = mContext.getIntent().getStringExtra(EntriesListActivity.EXTRA_SELECTION_FILTER);
        startPosition = position;

        boolean bPriorize = PreferenceManager.getDefaultSharedPreferences(mContext)
                .getBoolean(Strings.SETTINGS_PRIORITIZE, false);
        if (bPriorize) {
            sortOrder = "length(readdate) ASC, date DESC";
        }

        mParentUri = FeedData.EntryColumns.PARENT_URI(mUri.getPath());

        ermittleAlleIds(); // setzt mAnzahlFeedeintraege auf
        // mListeIdsAsString.size()

        // Position immer aus DB neu ermitteln
        String id = mUri.getLastPathSegment();
        // int position2=ermittlePositionZuIdInDb(id); //oder aus Array ???
        int position2 = ermittlePositionZuIdInArray(id); // aus Array ! Faster
        if (position != position2) {
            position = position2;
        }
        setAktuellePosition(position);
    }

    @Override
    public Object instantiateItem(ViewGroup collection, int position) {

        LayoutInflater inflater = LayoutInflater.from(mContext);
        ViewGroup layout;
        layout = (ViewGroup) inflater.inflate(R.layout.entry_pager, collection, false);

        DtoEntry dtoEntry = ladeDtoEntry(position);
        if (dtoEntry == null) {
            dtoEntry = new DtoEntry();
            dtoEntry.titel = "No Entry on Position " + position;
            dtoEntry.link = "";
            dtoEntry.text = "";
        }
        if (getAktuellePosition() == position) {
            mDtoEntry = dtoEntry;
        }

        Drawable drawable = getDrawableForEntry(dtoEntry);
        androidx.appcompat.app.ActionBar actionBar7 = mContext.getSupportActionBar();
        actionBar7.setHomeAsUpIndicator(drawable);

        /** test
        NestedScrollView nNestedScrollView = layout.findViewById(R.id.nested_scroll_view);
        nNestedScrollView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                System.out.println("  ***** NESTED CLICK   " + event + " " + v.toString());
                return false;
            }
        });
         */
        NestedScrollView nNestedScrollView = layout.findViewById(R.id.nested_scroll_view);

        WebView wWebView = layout.findViewById(R.id.web_view);
        //wWebView.performClick()

        wWebView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if(MotionEvent.ACTION_UP == event.getAction()){
                    if(!mContext.isScrollPage()){
                        return true;
                    }
                    int screenHeight = mContext.getResources().getDisplayMetrics().heightPixels;
                    if (wWebView.getHeight() < screenHeight) {
                        return false;
                    }
                    int mitte = screenHeight/2;
                    int touch= (int) event.getY();
                    int[] arrLocation=new int[2];
                    wWebView.getLocationOnScreen(arrLocation); //neg
                    int y = touch + arrLocation[1];
                    int yDirection=screenHeight/10*9;
                    if( y < mitte){
                        yDirection=-yDirection;
                    }
                    //System.out.println(" ** POS " + wWebView.getHeight() + " touch " + touch + " loc " + arrLocation[1] + "  NH " + nNestedScrollView.getHeight() + " " + nNestedScrollView.getScrollY() + " YD " + yDirection);
                    //nNestedScrollView.smoothScrollBy(0, yDirection);
                    ObjectAnimator anim = ObjectAnimator.ofInt(nNestedScrollView, "scrollY",nNestedScrollView.getScrollY(), nNestedScrollView.getScrollY()+yDirection);
                    anim.setDuration(1000);
                    anim.start();
                    //v.performClick();
                    v.setPressed(false);
                    //return true;
                }
                return false;
            }
        });

        dtoEntry.pdfPageLayout = layout;
        layout.setTag(dtoEntry);
        refreshLayout(dtoEntry, layout);
        collection.addView(layout);
        return layout;
    }

    /**
     * ret NestedScrollView aus setPrimaryItem(... object )
     */
    public Object getCurrentView() {
        return currentView;
    }
    //NestedScrollView
    private Object currentView=null;

    // setzen der aktuell angezeigten Position
    @Override
    public void setPrimaryItem(ViewGroup container, int position, Object object) {

        currentView=object;
        int lastPosition = getAktuellePosition();
        if (getAktuellePosition() == position && startPosition != position) {
            // && startPosition!=position wegen startPosition gleich auf gelesen
            // setzen
            return;
        }
        setAktuellePosition(position);
        DtoEntry dto;
        if (lastPosition != position) {
            // erst ab dem 2. durchlauf/Entry
            dto = ladeDtoEntry(position);
            mDtoEntry = dto;
        } else {
            dto = mDtoEntry;
        }

        String id = dto.id;
        if (!dto.isRead) {
            //mark as read
            mContext.getContentResolver().update(ContentUris.withAppendedId(mParentUri, Long.parseLong(id)),
                    RSSOverview.getReadContentValues(), null, null);
        }
        Util.setLastEntryId(mContext, id);
    }

    /**
     * ermittelt position in allen entries und Anzahl Aller Entries
     */
    public int ermittlePositionZuIdInDb(String id) {
        if (id == null) {
            System.err.println("ermittlePositionZuId id is null");
            return -1;
        }
        Cursor entryCursor;

        // if(showRead){
        // entryCursor = mContext.getContentResolver().query(mParentUri, null,
        // null, null, sortOrder);
        // }else{
        // entryCursor = mContext.getContentResolver().query(mParentUri, null,
        // EntriesListAdapter.READDATEISNULL, null, sortOrder);
        // }
        entryCursor = mContext.getContentResolver().query(mParentUri, EntryQueries.ID_PROJECTION, mSelectionFilter, null, sortOrder);

        int position = -1;
        if (entryCursor.moveToFirst()) {
            // mAnzahlFeedeintraege=entryCursor.getCount();
            while (entryCursor.isAfterLast() == false) {
                ++position;
                final String idEntry = entryCursor.getString(0);
                if (id.equals(idEntry)) {
                    break;
                }
                entryCursor.moveToNext();
            }
            entryCursor.close();
        }
        return position;
    }

    public DtoEntry ladeDtoEntry(int position) {

        if (position < 0) {
            return null;
        }

        String id = ermittleIdZuPositionInArray(position);
        if (id == null) {
            return null;
        }
        Uri uri = ContentUris.withAppendedId(mParentUri, Long.parseLong(id));
        Cursor entryCursor = mContext.getContentResolver().query(uri, EntryQueries.ARTICLE_WITHOUT_FULLTEXT_PROJECTION, null, null, null);

        if (entryCursor != null && entryCursor.moveToFirst()) {
            final int linkPosition = entryCursor.getColumnIndex(FeedData.EntryColumns.LINK);
            final int abstractPosition = entryCursor.getColumnIndex(FeedData.EntryColumns.ABSTRACT);
            final int grafikPosition = entryCursor.getColumnIndex(FeedData.EntryColumns.GRAFIKLINK);
            final int datePosition = entryCursor.getColumnIndex(FeedData.EntryColumns.DATE);
            final int titlePosition = entryCursor.getColumnIndex(FeedData.EntryColumns.TITLE);
            final int readDatePosition = entryCursor.getColumnIndex(FeedData.EntryColumns.READDATE);
            final int readIdPosition = entryCursor.getColumnIndex(android.provider.BaseColumns._ID);

            DtoEntry dto = new DtoEntry();
            long _id = entryCursor.getLong(readIdPosition);
            dto.id = "" + _id;
            int feedIdPosition = entryCursor.getColumnIndex(FeedData.EntryColumns.FEED_ID);
            dto.feedId = entryCursor.getString(feedIdPosition);
            dto.showPics = Util.showPics(mContext, dto.feedId);
            String link = entryCursor.getString(linkPosition);
            link = EntryActivity.fixLink(link);
            dto.link = link;

            String abstractText = entryCursor.getString(abstractPosition);
            String fullText = PdfLinks.isPdfUrl(link) ? null : readFulltext(uri);

            String linkGrafik = entryCursor.getString(grafikPosition);
            dto.linkGrafik = linkGrafik;
            if (dto.linkGrafik == null && abstractText != null) {
                dto.linkGrafik = Util.takeFirstSrc(abstractText);
            }

            if (fullText != null) {
                // eigentlich reicht dann fullText
                if (abstractText == null || fullText.length() > abstractText.length()) {
                    dto.text = fullText;
                    dto.isFulltext = true;
                }
            } else {
                if (abstractText == null) {
                    dto.text = "";
                } else {
                    dto.text = abstractText;
                }
            }

            dto.text = FeedPictures.htmlForDisplay(dto.text, dto.showPics);

            if (entryCursor.isNull(readDatePosition)) {
                dto.isRead = false;
            } else {
                dto.isRead = true;
            }

            long timestamp = entryCursor.getLong(datePosition);
            String txtTitel = entryCursor.getString(titlePosition);
            Date date = new Date(timestamp);
            StringBuilder dateStringBuilder = new StringBuilder("");

            dateStringBuilder.append(mContext.getCSS(mContext)); // immer
            dateStringBuilder.append("<body>");
            dateStringBuilder.append("<b>" + txtTitel + "</b>");

            // + date align right
            if (!dto.isRead) {
                dateStringBuilder.append("<b>");
            }
            dateStringBuilder.append("<div style=\"text-align:right;\">");

            dateStringBuilder.append(DateFormat.getDateFormat(mContext).format(date)).append(' ')
                    .append(DateFormat.getTimeFormat(mContext).format(date));
            dateStringBuilder.append("</div>");
            if (!dto.isRead) {
                dateStringBuilder.append("</b>");
            }
            dto.titel = dateStringBuilder.toString();

            entryCursor.close();

            return dto;
        }
        if (entryCursor != null) {
            entryCursor.close();
        }
        return null;
    }

    private String readFulltext(Uri uri) {
        Cursor cursor = null;
        try {
            cursor = mContext.getContentResolver().query(uri, new String[] { FeedData.EntryColumns.FULLTEXT }, null, null, null);
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getString(0);
            }
            return null;
        } catch (RuntimeException e) {
            if (!isRowTooBig(e)) {
                throw e;
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        try {
            cursor = mContext.getContentResolver().query(uri, EntryQueries.TRUNCATED_FULLTEXT_PROJECTION, null, null, null);
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getString(0);
            }
        } catch (RuntimeException ignored) {
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return null;
    }

    private static boolean isRowTooBig(Throwable error) {
        while (error != null) {
            if (error instanceof android.database.sqlite.SQLiteBlobTooBigException) {
                return true;
            }
            String message = error.getMessage();
            if (message != null && message.contains("Row too big")) {
                return true;
            }
            error = error.getCause();
        }
        return false;
    }

    private void refreshLayout(DtoEntry dtoEntry, ViewGroup layout) {
        if (dtoEntry == null || dtoEntry == null) {
            System.err.println("" + dtoEntry + layout);
        }

        checkViews(dtoEntry, layout);

        if (PdfLinks.isPdfUrl(dtoEntry.link)) {
            showPdf(dtoEntry);
            return;
        }

        if (mContext.getmAufrufart() == EntryActivity.AUFRUFART_READABILITY) {
            new AsyncVeryNewReadability().execute(dtoEntry);
        } else if (mContext.getmAufrufart() == EntryActivity.AUFRUFART_READABILITY4J) {
            new AsyncReadability4J().execute(dtoEntry);
        } else {
            // Default: AUFRUFART_FEED
            reload(dtoEntry, layout);
        }

    }

    /**
     * Sucht ggf. nochmal den WebView, etc.
     */
    private void checkViews(DtoEntry dtoEntry, ViewGroup layout) {

        if (dtoEntry.viewWeb == null) {
            if (layout != null) {
                dtoEntry.viewWeb = (WebView) layout.findViewById(R.id.web_view);
            }
            if (dtoEntry.viewWeb == null) {
                dtoEntry.viewWeb = (WebView) mContext.findViewById(R.id.web_view);
            }
            mContext.setZoomsScale(dtoEntry.viewWeb);
            if (!dtoEntry.showPics) {
                dtoEntry.viewWeb.getSettings().setBlockNetworkImage(false);
            }
        }

        if (dtoEntry.viewImage == null) {
            if (layout != null) {
                dtoEntry.viewImage = (ImageView) layout.findViewById(R.id.backdrop);
            }
            if (dtoEntry.viewImage == null) {
                dtoEntry.viewImage = (ImageView) mContext.findViewById(R.id.backdrop);
            }
        }
        if (dtoEntry.viewImage != null) {
            // black / grey
            dtoEntry.viewImage.setBackgroundColor(Color.parseColor(EntryActivity.getBACKGROUND_COLOR(mContext)));
        }

        if (dtoEntry.progressBar == null) {
            if (layout != null) {
                dtoEntry.progressBar = (ProgressBar) layout.findViewById(R.id.progress_spinner);
            }
            if (dtoEntry.progressBar == null) {
                dtoEntry.progressBar = (ProgressBar) mContext.findViewById(R.id.progress_spinner);
            }
            dtoEntry.progressBar.setVisibility(View.VISIBLE);
        }

        if (layout != null) {
            dtoEntry.pdfContainer = (LinearLayout) layout.findViewById(R.id.pdf_container);
            dtoEntry.pdfError = (TextView) layout.findViewById(R.id.pdf_error);
            dtoEntry.pdfOpenBrowser = (Button) layout.findViewById(R.id.pdf_open_browser);
            dtoEntry.pdfPages = (LinearLayout) layout.findViewById(R.id.pdf_pages);
        } else {
            if (dtoEntry.pdfContainer == null) {
                dtoEntry.pdfContainer = (LinearLayout) mContext.findViewById(R.id.pdf_container);
            }
            if (dtoEntry.pdfError == null) {
                dtoEntry.pdfError = (TextView) mContext.findViewById(R.id.pdf_error);
            }
            if (dtoEntry.pdfOpenBrowser == null) {
                dtoEntry.pdfOpenBrowser = (Button) mContext.findViewById(R.id.pdf_open_browser);
            }
            if (dtoEntry.pdfPages == null) {
                dtoEntry.pdfPages = (LinearLayout) mContext.findViewById(R.id.pdf_pages);
            }
        }
    }

    private void showPdf(final DtoEntry dtoEntry) {
        if (dtoEntry.viewWeb != null) {
            dtoEntry.viewWeb.setVisibility(View.GONE);
        }
        if (dtoEntry.viewImage != null) {
            dtoEntry.viewImage.setVisibility(View.GONE);
        }
        if (dtoEntry.pdfContainer != null) {
            dtoEntry.pdfContainer.setVisibility(View.VISIBLE);
        }
        if (dtoEntry.pdfError != null) {
            dtoEntry.pdfError.setVisibility(View.GONE);
        }
        if (dtoEntry.pdfOpenBrowser != null) {
            dtoEntry.pdfOpenBrowser.setVisibility(View.GONE);
        }
        if (dtoEntry.pdfPages != null) {
            dtoEntry.pdfPages.removeAllViews();
        }
        if (dtoEntry.progressBar != null) {
            dtoEntry.progressBar.setVisibility(View.VISIBLE);
        }
        if (dtoEntry.pdfLoad != null) {
            dtoEntry.pdfLoad.cancel();
        }
        releasePdfPages(dtoEntry);
        dtoEntry.pdfPageDestroyed = false;
        dtoEntry.pdfMeasureStarted = false;
        dtoEntry.pdfWidthFallbackUsed = false;
        dtoEntry.pdfGeneration++;
        AsyncPdfLoad load = new AsyncPdfLoad();
        dtoEntry.pdfLoad = load;
        load.execute(dtoEntry);
    }

    private int pdfTargetWidth(DtoEntry dtoEntry) {
        int targetWidth = 0;
        if (dtoEntry.pdfPages != null) {
            targetWidth = dtoEntry.pdfPages.getWidth();
        }
        if (targetWidth <= 0 && dtoEntry.pdfContainer != null) {
            targetWidth = dtoEntry.pdfContainer.getWidth();
        }
        if (targetWidth <= 0) {
            targetWidth = mContext.getResources().getDisplayMetrics().widthPixels;
        }
        return Math.max(1, targetWidth);
    }

    private void startLazyPdfPages(final DtoEntry dtoEntry, final File pdfFile) throws IOException {
        if (dtoEntry.pdfPages == null) {
            throw new IOException("PDF page container is missing");
        }
        final int generation = dtoEntry.pdfGeneration;
        if (dtoEntry.pdfPages.getWidth() <= 0) {
            waitForPdfPagesWidth(dtoEntry, generation, pdfFile);
            return;
        }
        measurePdfPages(dtoEntry, generation, pdfFile);
    }

    private void waitForPdfPagesWidth(final DtoEntry dtoEntry, final int generation, final File pdfFile) {
        clearPdfWidthWait(dtoEntry);
        if (dtoEntry.pdfPages == null) {
            failPdfLoad(dtoEntry, generation, pdfFile, new IOException("PDF page container is missing"));
            return;
        }
        dtoEntry.pdfWidthWaitGeneration = generation;
        dtoEntry.pdfWidthWaitListener = new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                    int oldLeft, int oldTop, int oldRight, int oldBottom) {
                tryStartPdfMeasureWhenWidthReady(dtoEntry, generation, pdfFile);
            }
        };
        dtoEntry.pdfPages.addOnLayoutChangeListener(dtoEntry.pdfWidthWaitListener);
        dtoEntry.pdfWidthWaitStart = new Runnable() {
            @Override
            public void run() {
                tryStartPdfMeasureWhenWidthReady(dtoEntry, generation, pdfFile);
            }
        };
        dtoEntry.pdfPages.post(dtoEntry.pdfWidthWaitStart);
        dtoEntry.pdfWidthWaitTimeout = new Runnable() {
            @Override
            public void run() {
                fallbackPdfMeasureWhenWidthWaitTimesOut(dtoEntry, generation, pdfFile);
            }
        };
        dtoEntry.pdfPages.postDelayed(dtoEntry.pdfWidthWaitTimeout, PDF_WIDTH_WAIT_TIMEOUT_MS);
    }

    private void tryStartPdfMeasureWhenWidthReady(DtoEntry dtoEntry, int generation, File pdfFile) {
        int pagesWidth = dtoEntry != null && dtoEntry.pdfPages != null ? dtoEntry.pdfPages.getWidth() : 0;
        boolean waitActive = dtoEntry != null && dtoEntry.pdfWidthWaitListener != null;
        boolean currentLoad = isCurrentPdfLoad(dtoEntry, generation);
        if (dtoEntry != null && dtoEntry.pdfWidthFallbackUsed) {
            remeasurePdfAfterFallbackIfWidthReady(dtoEntry, generation);
            return;
        }
        if (!PdfWidthWait.shouldStartMeasure(waitActive, currentLoad, pagesWidth)) {
            if (PdfWidthWait.shouldClearStaleWait(waitActive, currentLoad, generation,
                    dtoEntry != null ? dtoEntry.pdfWidthWaitGeneration : -1)) {
                clearPdfWidthWait(dtoEntry);
            }
            return;
        }
        clearPdfWidthWait(dtoEntry);
        try {
            measurePdfPages(dtoEntry, generation, pdfFile);
        } catch (Throwable t) {
            failPdfLoad(dtoEntry, generation, pdfFile, t);
        }
    }

    private void fallbackPdfMeasureWhenWidthWaitTimesOut(DtoEntry dtoEntry, int generation, File pdfFile) {
        boolean waitActive = dtoEntry != null && dtoEntry.pdfWidthWaitListener != null;
        boolean currentLoad = isCurrentPdfLoad(dtoEntry, generation);
        if (!PdfWidthWait.shouldFallbackAfterTimeout(waitActive, currentLoad)) {
            if (PdfWidthWait.shouldClearStaleWait(waitActive, currentLoad, generation,
                    dtoEntry != null ? dtoEntry.pdfWidthWaitGeneration : -1)) {
                clearPdfWidthWait(dtoEntry);
            }
            return;
        }
        int pagesWidth = dtoEntry.pdfPages != null ? dtoEntry.pdfPages.getWidth() : 0;
        if (pagesWidth > 0) {
            clearPdfWidthWait(dtoEntry);
            try {
                measurePdfPages(dtoEntry, generation, pdfFile);
            } catch (Throwable t) {
                failPdfLoad(dtoEntry, generation, pdfFile, t);
            }
            return;
        }
        dtoEntry.pdfWidthFallbackUsed = true;
        dtoEntry.pdfFallbackMeasuredWidth = pdfTargetWidth(dtoEntry);
        if (dtoEntry.pdfWidthWaitTimeout != null && dtoEntry.pdfPages != null) {
            dtoEntry.pdfPages.removeCallbacks(dtoEntry.pdfWidthWaitTimeout);
        }
        dtoEntry.pdfWidthWaitTimeout = null;
        try {
            measurePdfPages(dtoEntry, generation, pdfFile);
        } catch (Throwable t) {
            failPdfLoad(dtoEntry, generation, pdfFile, t);
        }
    }

    private void remeasurePdfAfterFallbackIfWidthReady(DtoEntry dtoEntry, int generation) {
        int pagesWidth = dtoEntry != null && dtoEntry.pdfPages != null ? dtoEntry.pdfPages.getWidth() : 0;
        boolean currentLoad = isCurrentPdfLoad(dtoEntry, generation);
        boolean waitActive = dtoEntry != null && dtoEntry.pdfWidthWaitListener != null;
        if (PdfWidthWait.shouldClearStaleWait(waitActive, currentLoad, generation,
                dtoEntry != null ? dtoEntry.pdfWidthWaitGeneration : -1)) {
            clearPdfWidthWait(dtoEntry);
            return;
        }
        if (!currentLoad || pagesWidth <= 0) {
            return;
        }
        PdfLazyState state = dtoEntry.pdfLazy;
        if (state == null || state.closed) {
            return;
        }
        boolean remeasure = PdfWidthWait.shouldRemeasureWhenWidthReady(true, pagesWidth,
                dtoEntry.pdfFallbackMeasuredWidth);
        clearPdfWidthWait(dtoEntry);
        if (remeasure) {
            remeasurePdfPagesIfWidthChanged(dtoEntry, state);
        }
    }

    private void clearPdfWidthWait(DtoEntry dtoEntry) {
        if (dtoEntry == null) {
            return;
        }
        if (dtoEntry.pdfPages != null) {
            if (dtoEntry.pdfWidthWaitListener != null) {
                dtoEntry.pdfPages.removeOnLayoutChangeListener(dtoEntry.pdfWidthWaitListener);
            }
            if (dtoEntry.pdfWidthWaitStart != null) {
                dtoEntry.pdfPages.removeCallbacks(dtoEntry.pdfWidthWaitStart);
            }
            if (dtoEntry.pdfWidthWaitTimeout != null) {
                dtoEntry.pdfPages.removeCallbacks(dtoEntry.pdfWidthWaitTimeout);
            }
        }
        dtoEntry.pdfWidthWaitListener = null;
        dtoEntry.pdfWidthWaitStart = null;
        dtoEntry.pdfWidthWaitTimeout = null;
        dtoEntry.pdfWidthFallbackUsed = false;
    }

    private void measurePdfPages(final DtoEntry dtoEntry, final int generation, final File pdfFile)
            throws IOException {
        if (dtoEntry.pdfPages == null) {
            throw new IOException("PDF page container is missing");
        }
        boolean placeholdersReady = dtoEntry.pdfLazy != null && !dtoEntry.pdfLazy.closed;
        if (!PdfWidthWait.shouldBeginMeasure(dtoEntry.pdfMeasureStarted, placeholdersReady)) {
            return;
        }
        dtoEntry.pdfMeasureStarted = true;
        dtoEntry.pdfPages.removeAllViews();
        final int targetWidth = pdfTargetWidth(dtoEntry);
        PDF_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                PdfPageRenderer renderer = null;
                try {
                    renderer = new PdfPageRenderer(pdfFile);
                    int pageCount = renderer.getPageCount();
                    if (pageCount <= 0) {
                        throw new IOException("PDF has no pages");
                    }
                    final int[] heights = new int[pageCount];
                    for (int i = 0; i < pageCount; i++) {
                        int[] size = renderer.getPageSize(i);
                        heights[i] = PdfPageWindow.pageHeight(size[0], size[1], targetWidth);
                    }
                    renderer.close();
                    renderer = null;
                    MAIN_HANDLER.post(new Runnable() {
                        @Override
                        public void run() {
                            showPdfPlaceholders(dtoEntry, generation, pdfFile, targetWidth, heights);
                        }
                    });
                } catch (final Throwable t) {
                    if (renderer != null) {
                        renderer.close();
                    }
                    MAIN_HANDLER.post(new Runnable() {
                        @Override
                        public void run() {
                            failPdfLoad(dtoEntry, generation, pdfFile, t);
                        }
                    });
                }
            }
        });
    }

    private boolean isCurrentPdfLoad(DtoEntry dtoEntry, int generation) {
        return isPdfPageActive(dtoEntry) && dtoEntry.pdfGeneration == generation
                && (dtoEntry.pdfLoad == null || !dtoEntry.pdfLoad.isCancelled());
    }

    private void showPdfPlaceholders(final DtoEntry dtoEntry, int generation, File pdfFile,
            int targetWidth, int[] heights) {
        if (!isCurrentPdfLoad(dtoEntry, generation)) {
            return;
        }
        try {
            if (dtoEntry.pdfPages == null) {
                throw new IOException("PDF page container is missing");
            }
            if (dtoEntry.pdfLazy != null && !dtoEntry.pdfLazy.closed
                    && dtoEntry.pdfLazy.generation == generation) {
                return;
            }
            if (dtoEntry.pdfLazy != null) {
                releasePdfPages(dtoEntry);
            }
            dtoEntry.pdfPages.removeAllViews();
            PdfLazyState state = new PdfLazyState(generation, pdfFile, targetWidth);
            state.heights = heights;
            state.views = new ImageView[heights.length];
            state.bitmaps = new Bitmap[heights.length];
            state.rendering = new boolean[heights.length];
            for (int i = 0; i < heights.length; i++) {
                ImageView pageView = new ImageView(mContext);
                pageView.setScaleType(ImageView.ScaleType.FIT_XY);
                pageView.setBackgroundColor(Color.WHITE);
                pageView.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, heights[i]));
                dtoEntry.pdfPages.addView(pageView);
                state.views[i] = pageView;
            }
            dtoEntry.pdfLazy = state;
            state.pdfPages = dtoEntry.pdfPages;
            state.scrollView = findParentNestedScrollView(dtoEntry.pdfPages);
            if (state.scrollView != null) {
                state.scrollView.setOnScrollChangeListener(new NestedScrollView.OnScrollChangeListener() {
                    @Override
                    public void onScrollChange(NestedScrollView v, int scrollX, int scrollY,
                            int oldScrollX, int oldScrollY) {
                        updatePdfPageWindow(dtoEntry);
                    }
                });
            }
            state.layoutListener = new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View v, int left, int top, int right, int bottom,
                        int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    updatePdfPageWindow(dtoEntry);
                }
            };
            dtoEntry.pdfPages.addOnLayoutChangeListener(state.layoutListener);
            if (dtoEntry.pdfError != null) {
                dtoEntry.pdfError.setVisibility(View.GONE);
            }
            if (dtoEntry.pdfOpenBrowser != null) {
                dtoEntry.pdfOpenBrowser.setVisibility(View.GONE);
            }
            if (dtoEntry.progressBar != null) {
                dtoEntry.progressBar.setVisibility(View.INVISIBLE);
            }
            dtoEntry.pdfPages.post(new Runnable() {
                @Override
                public void run() {
                    updatePdfPageWindow(dtoEntry);
                    if (dtoEntry.pdfWidthFallbackUsed) {
                        remeasurePdfAfterFallbackIfWidthReady(dtoEntry, generation);
                    }
                }
            });
        } catch (Throwable t) {
            failPdfLoad(dtoEntry, generation, pdfFile, t);
        }
    }

    private NestedScrollView findParentNestedScrollView(View view) {
        View current = view;
        while (current != null) {
            if (current instanceof NestedScrollView) {
                return (NestedScrollView) current;
            }
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return null;
    }

    private void updatePdfPageWindow(DtoEntry dtoEntry) {
        PdfLazyState state = dtoEntry == null ? null : dtoEntry.pdfLazy;
        if (state == null || state.closed || !isCurrentPdfLoad(dtoEntry, state.generation)
                || state.views == null) {
            return;
        }
        remeasurePdfPagesIfWidthChanged(dtoEntry, state);
        if (state.remeasuring) {
            return;
        }
        int[] visible = visiblePdfPageRange(state);
        if (visible == null) {
            return;
        }
        int firstVisible = visible[0];
        int lastVisible = visible[1];
        state.firstVisible = firstVisible;
        state.lastVisible = lastVisible;
        int pageCount = state.views.length;
        for (int i = 0; i < pageCount; i++) {
            if (PdfPageWindow.shouldKeep(i, firstVisible, lastVisible)) {
                if (state.bitmaps[i] == null && !state.rendering[i]) {
                    renderPdfPage(dtoEntry, state, i);
                }
            } else {
                recyclePdfPage(state, i);
            }
        }
    }

    private int[] visiblePdfPageRange(PdfLazyState state) {
        NestedScrollView scrollView = state.scrollView;
        if (scrollView != null && scrollView.getHeight() > 0 && state.heights != null
                && state.heights.length > 0) {
            int pagesTop = pdfPagesTopInScrollContent(state);
            if (pagesTop >= 0) {
                int visibleTop = scrollView.getScrollY();
                int visibleBottom = visibleTop + scrollView.getHeight();
                int firstVisible = -1;
                int lastVisible = -1;
                int y = pagesTop;
                for (int i = 0; i < state.heights.length; i++) {
                    int height = Math.max(1, state.heights[i]);
                    if (state.views != null && i < state.views.length && state.views[i] != null
                            && state.views[i].getHeight() > 0) {
                        height = state.views[i].getHeight();
                    }
                    int top = y;
                    int bottom = y + height;
                    if (bottom > visibleTop && top < visibleBottom) {
                        if (firstVisible < 0) {
                            firstVisible = i;
                        }
                        lastVisible = i;
                    }
                    y = bottom;
                }
                if (firstVisible >= 0) {
                    state.firstVisible = firstVisible;
                    state.lastVisible = lastVisible;
                    state.hasKnownVisibleRange = true;
                    return new int[] { firstVisible, lastVisible };
                }
            }
        }
        if (state.hasKnownVisibleRange) {
            return new int[] { state.firstVisible, state.lastVisible };
        }
        return null;
    }

    private int pdfPagesTopInScrollContent(PdfLazyState state) {
        View view = state.pdfPages;
        NestedScrollView scrollView = state.scrollView;
        if (view == null || scrollView == null) {
            return -1;
        }
        int top = 0;
        View current = view;
        while (current != null && current != scrollView) {
            top += current.getTop();
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return current == scrollView ? top : -1;
    }

    private void remeasurePdfPagesIfWidthChanged(final DtoEntry dtoEntry, final PdfLazyState state) {
        if (state.remeasuring || dtoEntry.pdfPages == null || state.heights == null) {
            return;
        }
        final int laidOutWidth = dtoEntry.pdfPages.getWidth();
        if (laidOutWidth <= 0 || laidOutWidth == state.targetWidth) {
            return;
        }
        state.remeasuring = true;
        final int generation = state.generation;
        final File pdfFile = state.file;
        PDF_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                if (state.closed) {
                    MAIN_HANDLER.post(new Runnable() {
                        @Override
                        public void run() {
                            state.remeasuring = false;
                        }
                    });
                    return;
                }
                try {
                    if (state.renderer == null) {
                        state.renderer = new PdfPageRenderer(pdfFile);
                    }
                    int pageCount = state.renderer.getPageCount();
                    final int[] heights = new int[pageCount];
                    for (int i = 0; i < pageCount; i++) {
                        int[] size = state.renderer.getPageSize(i);
                        heights[i] = PdfPageWindow.pageHeight(size[0], size[1], laidOutWidth);
                    }
                    MAIN_HANDLER.post(new Runnable() {
                        @Override
                        public void run() {
                            applyRemeasuredPdfHeights(dtoEntry, state, generation, laidOutWidth, heights);
                        }
                    });
                } catch (final Throwable t) {
                    MAIN_HANDLER.post(new Runnable() {
                        @Override
                        public void run() {
                            state.remeasuring = false;
                            failPdfLoad(dtoEntry, generation, pdfFile, t);
                        }
                    });
                }
            }
        });
    }

    private void applyRemeasuredPdfHeights(DtoEntry dtoEntry, PdfLazyState state, int generation,
            int laidOutWidth, int[] heights) {
        state.remeasuring = false;
        if (state.closed || !isCurrentPdfLoad(dtoEntry, generation) || state.views == null
                || heights == null || heights.length != state.views.length) {
            return;
        }
        state.targetWidth = laidOutWidth;
        state.heights = heights;
        state.renderGeneration++;
        if (state.rendering != null) {
            for (int i = 0; i < state.rendering.length; i++) {
                state.rendering[i] = false;
            }
        }
        for (int i = 0; i < state.views.length; i++) {
            recyclePdfPage(state, i);
            if (state.views[i] != null) {
                state.views[i].setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, heights[i]));
            }
        }
        updatePdfPageWindow(dtoEntry);
    }

    private void renderPdfPage(final DtoEntry dtoEntry, final PdfLazyState state, final int pageIndex) {
        state.rendering[pageIndex] = true;
        final int renderGeneration = state.renderGeneration;
        PDF_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                if (state.closed) {
                    clearPdfPageRendering(dtoEntry, state, pageIndex, renderGeneration, false);
                    return;
                }
                if (!PdfPageWindow.shouldKeep(pageIndex, state.firstVisible, state.lastVisible)) {
                    clearPdfPageRendering(dtoEntry, state, pageIndex, renderGeneration, true);
                    return;
                }
                Bitmap bitmap = null;
                try {
                    if (state.renderer == null) {
                        state.renderer = new PdfPageRenderer(state.file);
                    }
                    bitmap = state.renderer.renderPage(pageIndex, state.targetWidth);
                    final Bitmap rendered = bitmap;
                    MAIN_HANDLER.post(new Runnable() {
                        @Override
                        public void run() {
                            applyRenderedPdfPage(dtoEntry, state, pageIndex, renderGeneration, rendered);
                        }
                    });
                } catch (final Throwable t) {
                    if (bitmap != null && !bitmap.isRecycled()) {
                        bitmap.recycle();
                    }
                    MAIN_HANDLER.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!PdfRenderGeneration.shouldClearRendering(renderGeneration,
                                    state.renderGeneration)) {
                                return;
                            }
                            failPdfLoad(dtoEntry, state.generation, state.file, t);
                        }
                    });
                }
            }
        });
    }

    private void clearPdfPageRendering(final DtoEntry dtoEntry, final PdfLazyState state,
            final int pageIndex, final int renderGeneration, final boolean updateWindow) {
        MAIN_HANDLER.post(new Runnable() {
            @Override
            public void run() {
                if (!PdfRenderGeneration.shouldClearRendering(renderGeneration, state.renderGeneration)) {
                    return;
                }
                if (state.rendering != null && pageIndex >= 0 && pageIndex < state.rendering.length) {
                    state.rendering[pageIndex] = false;
                }
                if (updateWindow) {
                    updatePdfPageWindow(dtoEntry);
                }
            }
        });
    }

    private void applyRenderedPdfPage(DtoEntry dtoEntry, PdfLazyState state, int pageIndex,
            int renderGeneration, Bitmap bitmap) {
        if (!PdfRenderGeneration.shouldClearRendering(renderGeneration, state.renderGeneration)) {
            recycleBitmapNextFrame(bitmap);
            return;
        }
        if (state.rendering != null && pageIndex >= 0 && pageIndex < state.rendering.length) {
            state.rendering[pageIndex] = false;
        }
        if (bitmap == null) {
            return;
        }
        if (!PdfRenderGeneration.shouldApply(renderGeneration, state.renderGeneration, state.closed,
                isCurrentPdfLoad(dtoEntry, state.generation)) || state.views == null
                || pageIndex < 0 || pageIndex >= state.views.length) {
            recycleBitmapNextFrame(bitmap);
            return;
        }
        int[] visible = visiblePdfPageRange(state);
        if (visible != null && !PdfPageWindow.shouldKeep(pageIndex, visible[0], visible[1])) {
            recycleBitmapNextFrame(bitmap);
            updatePdfPageWindow(dtoEntry);
            return;
        }
        try {
            recyclePdfPage(state, pageIndex);
            state.views[pageIndex].setImageBitmap(bitmap);
            state.bitmaps[pageIndex] = bitmap;
        } catch (Throwable t) {
            recycleBitmapNextFrame(bitmap);
            failPdfLoad(dtoEntry, state.generation, state.file, t);
        }
    }

    private void recyclePdfPage(PdfLazyState state, int pageIndex) {
        if (state.views != null && pageIndex >= 0 && pageIndex < state.views.length
                && state.views[pageIndex] != null) {
            state.views[pageIndex].setImageDrawable(null);
        }
        recyclePdfPageBitmap(state, pageIndex);
    }

    private void recyclePdfPageBitmap(PdfLazyState state, int pageIndex) {
        if (state.bitmaps == null || pageIndex < 0 || pageIndex >= state.bitmaps.length) {
            return;
        }
        Bitmap bitmap = state.bitmaps[pageIndex];
        state.bitmaps[pageIndex] = null;
        recycleBitmapNextFrame(bitmap);
    }

    private void recycleBitmapNextFrame(final Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) {
            return;
        }
        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback() {
            @Override
            public void doFrame(long frameTimeNanos) {
                if (!bitmap.isRecycled()) {
                    bitmap.recycle();
                }
            }
        });
    }

    private void closePdfRenderer(final PdfLazyState state) {
        if (state == null) {
            return;
        }
        PDF_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                if (state.renderer != null) {
                    state.renderer.close();
                    state.renderer = null;
                }
            }
        });
    }

    private void releasePdfPages(DtoEntry dtoEntry) {
        if (dtoEntry == null) {
            return;
        }
        clearPdfWidthWait(dtoEntry);
        PdfLazyState state = dtoEntry.pdfLazy;
        dtoEntry.pdfLazy = null;
        if (state != null) {
            state.closed = true;
            if (state.scrollView != null) {
                state.scrollView.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) null);
            }
            if (state.layoutListener != null && dtoEntry.pdfPages != null) {
                dtoEntry.pdfPages.removeOnLayoutChangeListener(state.layoutListener);
            }
            if (state.views != null) {
                for (int i = 0; i < state.views.length; i++) {
                    recyclePdfPage(state, i);
                }
            }
            closePdfRenderer(state);
        }
        if (dtoEntry.pdfPages != null) {
            dtoEntry.pdfPages.removeAllViews();
        }
    }

    private void failPdfLoad(DtoEntry dtoEntry, int generation, File pdfFile, Throwable error) {
        if (error != null) {
            error.printStackTrace();
        }
        decidePdfCacheThenShowError(dtoEntry, generation, pdfFile, error);
    }

    private void decidePdfCacheThenShowError(final DtoEntry dtoEntry, final int generation,
            final File pdfFile, final Throwable error) {
        closeLazyPdfRendererBeforeCheck(dtoEntry, generation);
        if (PdfCacheDecision.shouldShowErrorUi(isCurrentPdfLoad(dtoEntry, generation))) {
            finishPdfLoadError(dtoEntry);
        }
        if (pdfFile == null || dtoEntry == null) {
            return;
        }
        if (PdfCacheDecision.isOutOfMemory(error)) {
            return;
        }
        PDF_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                final boolean fileExists = pdfFile.isFile();
                final long lastModified = fileExists ? pdfFile.lastModified() : 0L;
                final long length = fileExists ? pdfFile.length() : 0L;
                int pageCount = -1;
                Throwable checkError = null;
                PdfPageRenderer renderer = null;
                if (fileExists) {
                    try {
                        renderer = new PdfPageRenderer(pdfFile);
                        pageCount = renderer.getPageCount();
                    } catch (Throwable t) {
                        checkError = t;
                    } finally {
                        if (renderer != null) {
                            renderer.close();
                        }
                    }
                }
                final boolean delete = PdfCacheDecision.shouldDeleteAfterFailure(
                        error, fileExists, pageCount, checkError);
                MAIN_HANDLER.post(new Runnable() {
                    @Override
                    public void run() {
                        if (PdfCacheDecision.shouldDeleteCachedPdf(delete)) {
                            deleteBadCachedPdfIfSameFile(dtoEntry, generation, fileExists,
                                    lastModified, length);
                        }
                    }
                });
            }
        });
    }

    private void closeLazyPdfRendererBeforeCheck(DtoEntry dtoEntry, int generation) {
        PdfLazyState state = dtoEntry == null ? null : dtoEntry.pdfLazy;
        if (state == null || state.generation != generation) {
            return;
        }
        state.closed = true;
        closePdfRenderer(state);
    }

    private void finishPdfLoadError(DtoEntry dtoEntry) {
        showPdfError(dtoEntry);
        if (dtoEntry.progressBar != null) {
            dtoEntry.progressBar.setVisibility(View.INVISIBLE);
        }
    }

    private boolean isPdfPageActive(DtoEntry dtoEntry) {
        return dtoEntry != null && !dtoEntry.pdfPageDestroyed && dtoEntry.pdfPageLayout != null;
    }

    private void showPdfError(final DtoEntry dtoEntry) {
        if (!isPdfPageActive(dtoEntry)) {
            return;
        }
        releasePdfPages(dtoEntry);
        if (dtoEntry.pdfError != null) {
            dtoEntry.pdfError.setText(R.string.pdf_error);
            dtoEntry.pdfError.setVisibility(View.VISIBLE);
        }
        if (dtoEntry.pdfOpenBrowser != null) {
            dtoEntry.pdfOpenBrowser.setVisibility(View.VISIBLE);
            dtoEntry.pdfOpenBrowser.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(dtoEntry.link));
                    mContext.startActivity(intent);
                }
            });
        }
    }

    private void deleteBadCachedPdfIfSameFile(DtoEntry dtoEntry, int generation,
            boolean checkedFileExists, long checkedLastModified, long checkedLength) {
        if (dtoEntry == null) {
            return;
        }
        boolean newerLoad = PdfCacheIdentity.isNewerLoadInProgress(isPdfPageActive(dtoEntry),
                generation, dtoEntry.pdfGeneration);
        File pdfFile = PdfCache.fileForEntry(mContext, dtoEntry.id);
        boolean currentExists = pdfFile != null && pdfFile.isFile();
        long currentLastModified = currentExists ? pdfFile.lastModified() : 0L;
        long currentLength = currentExists ? pdfFile.length() : 0L;
        boolean identityMatches = PdfCacheIdentity.matchesCheckedFile(checkedFileExists,
                checkedLastModified, checkedLength, currentExists, currentLastModified,
                currentLength);
        if (PdfCacheIdentity.shouldDeleteCheckedFile(true, newerLoad, identityMatches)
                && pdfFile != null) {
            pdfFile.delete();
        }
    }

    public class AsyncPdfLoad extends BackgroundTask<DtoEntry, File> {

        private DtoEntry dto;
        private Exception error;

        @Override
        protected File doInBackground(DtoEntry entry) {
            dto = entry;
            try {
                return PdfDownloader.ensureCached(mContext, dto.id, dto.link);
            } catch (Exception e) {
                error = e;
                return null;
            }
        }

        @Override
        protected void onPostExecute(File result) {
            if (isCancelled() || !isPdfPageActive(dto) || dto.pdfLoad != this) {
                return;
            }
            try {
                if (result == null) {
                    throw error != null ? error : new IOException("PDF download failed");
                }
                startLazyPdfPages(dto, result);
                return;
            } catch (Exception e) {
                e.printStackTrace();
                if (isCancelled() || !isPdfPageActive(dto) || dto.pdfLoad != this) {
                    return;
                }
                decidePdfCacheThenShowError(dto, dto.pdfGeneration, result, e);
                return;
            } catch (OutOfMemoryError e) {
                e.printStackTrace();
                if (isCancelled() || !isPdfPageActive(dto) || dto.pdfLoad != this) {
                    return;
                }
                finishPdfLoadError(dto);
            }
        }
    }

    @Override
    public int getCount() {
        return mAnzahlFeedeintraege;
    }

    @Override
    public boolean isViewFromObject(View view, Object object) {
        return view == object;
    }

    public int getAktuellePosition() {
        return mAktuellePosition;
    }

    public void setAktuellePosition(int pos) {
        mAktuellePosition = pos;
    }

    public class AsyncVeryNewReadability extends BackgroundTask<DtoEntry, Void> {

        DtoEntry dto;
        File aimageFile = null;

        @Override
        protected Void doInBackground(DtoEntry entry) {

            try {
                dto = entry;
                if (!dto.isFulltext) {
                    fetchHtmlSeite(dto);
                }
                if (mContext.shouldShowCover(dto)) {

                    //TODO as Runable ?!
                    aimageFile = Util.loadCover(mContext, dto.id, dto.linkGrafik);

                    /**
                     new Runnable() {

                    @Override public void run() {
                    String mImageFolder = Util.getImageFolderFile(mContext).toString();
                    String pathToImage = mImageFolder + "/" + dto.id + "_cover.jpg";
                    File imageFile = new File(pathToImage);
                    if(imageFile.exists()){
                    aimageFile = imageFile;
                    }else{
                    try {
                    byte[] data = FetcherService.getBytes(new URL(dto.linkGrafik).openStream());
                    FileOutputStream fos = new FileOutputStream(pathToImage);
                    fos.write(data);
                    fos.close();
                    imageFile = new File(pathToImage);
                    aimageFile = imageFile;
                    } catch (Exception e) {
                    System.err.println("Err Run loading " + dto.linkGrafik + " " + e);
                    }
                    }
                    }

                    }.run();
                     **/

                }

            } catch (Exception e) {
                Util.toastMessage(mContext, "" + e);
                e.printStackTrace();
            }
            return null;
        }

        @Override
        protected void onPostExecute(Void result) {

            checkViews(dto, null);

            if (dto.text != null) {

                dto.text = FeedPictures.htmlForDisplay(dto.titel + dto.text + "<br><br></body>", dto.showPics);

                String baseUrl = EntryActivity.getBaseUrl(dto.link);
                dto.viewWeb.loadDataWithBaseURL(baseUrl, dto.text, "text/html", Encoding.UTF_8.toString(), null);

                if (aimageFile != null) {
                    if(mContext!=null && !mContext.isDestroyed()){
                        Glide.with(mContext).load(aimageFile).centerCrop().into(dto.viewImage);
                    }
                } else {
                    if (dto.viewImage != null) {
                        int pixel = 1;
                        dto.viewImage.setLayoutParams(new LinearLayout.LayoutParams(1, pixel));
                    }
                }
                if (dto.viewImage!=null && Util.getColorMode(mContext)==2){
                    dto.viewImage.setAlpha(EntryActivity.NIGHT_ALPHA_FACTOR);
                }
            }
            dto.progressBar.setVisibility(View.INVISIBLE);
        }
    }


    public class AsyncReadability4J extends BackgroundTask<DtoEntry, Void> {

        DtoEntry dto;
        File aimageFile = null;

        @Override
        protected Void doInBackground(DtoEntry entry) {

            try {
                dto = entry;

                if (!PdfLinks.shouldFetchHtml(dto.link)) {
                    return null;
                }

                if (dto.isFulltext) {
                    if (mContext.shouldShowCover(dto)) {
                        aimageFile = Util.loadCover(mContext, dto.id, dto.linkGrafik);
                    }
                    return null;
                }

                // Kopie in RssJobService

                Request.Builder builder = new Request.Builder().url(dto.link)
                        .header("User-agent", "Mozilla/5.0 (compatible) AppleWebKit Chrome Safari") // some feeds need this to work properly
                        .addHeader("accept", "*/*");
                if (dto.link.startsWith("https://derstandard.at")) {
                    builder.addHeader("Cookie", "DSGVO_ZUSAGE_V1=true; MGUID=GUID=d7a70143-6871-4ac2-bfa6-5da0ae78add2&Timestamp=2018-09-14T08:11:49&DetectedVersion=Web&Version=&Hash=E04A0D0F7DB9EEA8F3C4D116D9BC2719;");
                }
                Request request = builder.build();

                OkHttpClient client = Diagnostics.instrumentedClientBuilder().build();
                Response response = client.newCall(request).execute();

                if (PdfLinks.isPdfContentType(response.header("Content-Type"))) {
                    response.close();
                    return null;
                }

                Readability4J readability4J = new Readability4JExtended(dto.link, Jsoup.parse(response.body().byteStream(), null, dto.link));

                Article article = readability4J.parse();

                String text = article.getArticleContent().html();

                String linkGrafik = HtmlUtils.getFirstImmage(text);

                if (text != null) {
                    if (dto.text == null || text.length() > dto.text.length()) {
                        dto.text = text;
                        dto.isFulltext = true;
                        if (linkGrafik != null) {
                            dto.linkGrafik = linkGrafik;
                        }
                        // update Readability Fulltext to DB
                        ContentValues values = FeedDataContentProvider.createContentValuesForFulltext(dto.text, dto.linkGrafik);
                        mContext.getContentResolver().update(ContentUris.withAppendedId(mParentUri, Long.parseLong(dto.id)),
                                values, null, null);
                    }
                }

                if (mContext.shouldShowCover(dto)) {
                    aimageFile = Util.loadCover(mContext, dto.id, dto.linkGrafik);
                }

            } catch (Exception e) {

                e.printStackTrace();
                Diagnostics.error("fulltext_fetch_failed", e);
            }
            return null;
        }

        @Override
        protected void onPostExecute(Void result) {
            checkViews(dto, null);

            dto.text = FeedPictures.htmlForDisplay(mContext.getCSS(mContext) + "<body>" + "<b>" + dto.titel + "</b>" + dto.text + "<br><br></body>", dto.showPics);

            dto.viewWeb.loadDataWithBaseURL(dto.link, dto.text, "text/html", Encoding.UTF_8.toString(), null);

            if (aimageFile != null) {
                if(mContext!=null && !mContext.isDestroyed()){
                    Glide.with(mContext).load(aimageFile).centerCrop().into(dto.viewImage);
                }
            } else {
                if (dto.viewImage != null) {
                    int pixel = 1;
                    dto.viewImage.setLayoutParams(new LinearLayout.LayoutParams(1, pixel));
                }
            }
            if (dto.viewImage!=null && Util.getColorMode(mContext)==2){
                dto.viewImage.setAlpha(EntryActivity.NIGHT_ALPHA_FACTOR);
            }
            dto.progressBar.setVisibility(View.INVISIBLE);
        }
    }

    public DtoEntry getAktuellenEntry() {
        if (mDtoEntry != null) {
            return mDtoEntry;
        }
        int akt = getAktuellePosition();
        DtoEntry dtoEntry = this.ladeDtoEntry(akt);
        return dtoEntry;
    }

    public void reload(DtoEntry dto, ViewGroup layout) {
        // mit layout nur aus Create:instantiateItem
        // reload wird von allen, ausser Readability genutzt!
        // d.g. kein Immage !!! -> alles raus !!

        dto.text = FeedPictures.htmlForDisplay(dto.titel + dto.text + "<br><br></body>", dto.showPics);


        checkViews(dto, null);
        String baseUrl = EntryActivity.getBaseUrl(dto.link);

        dto.viewWeb.loadDataWithBaseURL(baseUrl, dto.text, "text/html", Encoding.UTF_8.toString(), null);

        // reload ohne immage
        if (dto.viewImage != null) {
            // int pixel = Util.getButtonSizeInPixel(mContext)*2;
            int pixel = 1;
            dto.viewImage.setLayoutParams(new LinearLayout.LayoutParams(1, pixel));
        }
        if (Util.getColorMode(mContext)==2 && layout!=null){
            layout.setAlpha(EntryActivity.NIGHT_ALPHA_FACTOR);
        }
        dto.progressBar.setVisibility(View.INVISIBLE);

    }

    @Override
    public int getItemPosition(Object object) {
        return POSITION_NONE;
    }

    static private int backgroundColor = -1;
    static private int textForgroundColor = -1;

    int getBackgroundColor(Context context) {
        if (backgroundColor < 0) {
            TypedArray array = context.getTheme().obtainStyledAttributes(
                    new int[]{android.R.attr.colorBackground, android.R.attr.textColorPrimary,});
            backgroundColor = array.getColor(0, 0xFF00FF);
            textForgroundColor = array.getColor(1, 0xFF00FF);
            array.recycle();
        }
        return backgroundColor;
    }

    int getTextForgroundColor(Context context) {
        if (backgroundColor < 0) {
            TypedArray array = context.getTheme().obtainStyledAttributes(
                    new int[]{android.R.attr.colorBackground, android.R.attr.textColorPrimary,});
            backgroundColor = array.getColor(0, 0xFF00FF);
            textForgroundColor = array.getColor(1, 0xFF00FF);
            array.recycle();
        }
        return backgroundColor;
    }

    /**
     * Liest dto.link aus. ?berschreibt dto.text und dto.linkGrafik
     */
    public void fetchHtmlSeite(DtoEntry dto) throws Exception {

        if (!PdfLinks.shouldFetchHtml(dto.link)) {
            return;
        }

        HtmlFetcher fetcher2 = new HtmlFetcher();
        fetcher2.setMaxTextLength(50000);
        JResult res = fetcher2.fetchAndExtract(dto.link, 10000, true);
        if (!PdfLinks.shouldStoreFulltext(dto.link, fetcher2.getLastContentType())) {
            return;
        }
        String text = res.getText();
        // String title = res.getTitle();

        if (dto.linkGrafik == null) { // ggf. schon oben aus RSS gelsesen

            // nochmal RSS bevorzugen
            if (dto.text != null && dto.text.startsWith("<")) {
                dto.linkGrafik = Util.takeFirstSrc(dto.text);
            }
            if (dto.linkGrafik == null) {
                String imageUrl = res.getImageUrl();
                if (imageUrl != null && !"".equals(imageUrl) && !imageUrl.contains("leer.") && !imageUrl.contains("empty.")) {
                    dto.linkGrafik = imageUrl;
                }
            }
        }

        if (text != null) {
            text += "<br>";
            if (dto.text == null || text.length() > dto.text.length()) {
                dto.text = text;
                dto.isFulltext = true;
                // update Readability Fulltext to DB
                ContentValues values = FeedDataContentProvider.createContentValuesForFulltext(dto.text, dto.linkGrafik);
                mContext.getContentResolver().update(ContentUris.withAppendedId(mParentUri, Long.parseLong(dto.id)),
                        values, null, null);
            }
        }
    }

    private Drawable getDrawableForEntry(DtoEntry dto) {
        Drawable ret = null;
        int feedId = Util.getFeedIdZuEntryId(mContext, dto.id);
        if (feedId > 0) {
            // Query only for FEED_PROJECTION
            Cursor cursor = mContext.getContentResolver().query(FeedData.FeedColumns.CONTENT_URI(feedId),
                    EntriesListActivity.FEED_PROJECTION, null, null, null);

            int buttonSize = Util.getButtonSizeInPixel(mContext);

            String title = null;

            if (cursor.moveToFirst()) {
                title = cursor.isNull(0) ? cursor.getString(1) : cursor.getString(0);
                String link = cursor.getString(1);
                if (!link.contains(".feedburner.com")) {
                    byte[] iconBytes = null;
                    iconBytes = cursor.getBlob(2);
                    if (iconBytes != null && iconBytes.length > 0) {
                        try {
                            Bitmap bitmap = BitmapFactory.decodeByteArray(iconBytes, 0, iconBytes.length);
                            bitmap = Bitmap.createScaledBitmap(bitmap, buttonSize, buttonSize, false);
                            bitmap = Util.getRoundedBitmap(bitmap);
                            BitmapDrawable bitmapDrawable = new BitmapDrawable(Resources.getSystem(), bitmap);
                            int densityDpi = Resources.getSystem().getDisplayMetrics().densityDpi;
                            bitmapDrawable.setTargetDensity(densityDpi);
                            ret = bitmapDrawable;
                        } catch (Exception e) {
                            System.err.println("Catched Exception for createScaledBitmap in EntriesListActivity");
                            TextDrawable textDrawable = Util.getRoundButtonImage(mContext, Long.valueOf(feedId), "X");
                            ret = textDrawable;
                        }
                    }
                }
                if (ret == null && title != null) {
                    TextDrawable textDrawable = Util.getRoundButtonImage(mContext, Long.valueOf(feedId), title);
                    ret = textDrawable;
                }

            }
            cursor.close();
        }
        if (ret == null) {
            ret = Util.getRoundButtonImage(mContext, null, "Y");
        }
        return ret;
    }

    @Override
    public void notifyDataSetChanged() {
        super.notifyDataSetChanged();
    }

    @Override
    public void destroyItem(ViewGroup collection, int position, Object view) {
        View page = (View) view;
        Object tag = page.getTag();
        if (tag instanceof DtoEntry) {
            DtoEntry dto = (DtoEntry) tag;
            dto.pdfPageDestroyed = true;
            dto.pdfGeneration++;
            dto.pdfMeasureStarted = false;
            dto.pdfWidthFallbackUsed = false;
            if (dto.pdfLoad != null) {
                dto.pdfLoad.cancel();
                dto.pdfLoad = null;
            }
            clearPdfWidthWait(dto);
            releasePdfPages(dto);
        }
        collection.removeView(page);
    }

    // public void refreshCount() {
    // Cursor entryCursor;
    //
    // if(showRead){
    // entryCursor = mContext.getContentResolver().query(mParentUri, null, null,
    // null, sortOrder);
    // }else{
    // entryCursor = mContext.getContentResolver().query(mParentUri, null,
    // EntriesListAdapter.READDATEISNULL, null, sortOrder);
    // }
    //
    //// if (entryCursor.moveToFirst()) {
    // mAnzahlFeedeintraege=entryCursor.getCount();
    // entryCursor.close();
    // }

    public void ermittleAlleIds() {
        mListeIdsAsString.clear();
        Cursor cursor;
        // if(showRead){
        // cursor = mContext.getContentResolver().query(mParentUri, null, null,
        // null, sortOrder);
        // }else{
        // cursor = mContext.getContentResolver().query(mParentUri, null,
        // EntriesListAdapter.READDATEISNULL, null, sortOrder);
        // }
        cursor = mContext.getContentResolver().query(mParentUri, EntryQueries.ID_PROJECTION, mSelectionFilter, null, sortOrder);

        cursor.moveToFirst();
        while (cursor.isAfterLast() == false) {
            final String id = cursor.getString(0);
            mListeIdsAsString.add(id);
            cursor.moveToNext();
        }
        cursor.close();
        mAnzahlFeedeintraege = mListeIdsAsString.size();
    }

    public String ermittleIdZuPositionInArray(int position) {
        if (mListeIdsAsString == null) {
            System.err.println("ermittleIdZuPosition mListeIdsAsString is empty");
            return null;
        }
        if (mListeIdsAsString.size() <= position) {
            System.err.println("ermittleIdZuPosition mListeIdsAsString has not " + position);
            return null;
        }
        return mListeIdsAsString.get(position);
    }

    /**
     * Durchsucht mListeIdsAsString nach primaryKey ID und gibt seine Postiion
     * in der Liste bzw. DB zur?ck
     */
    public int ermittlePositionZuIdInArray(String id) {
        for (int i = 0; i < mListeIdsAsString.size(); i++) {
            if (id.equals(mListeIdsAsString.get(i))) {
                return i;
            }
        }
        return -1;
    }

}
