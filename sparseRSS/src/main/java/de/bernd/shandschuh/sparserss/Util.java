package de.bernd.shandschuh.sparserss;

import java.util.Calendar;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Bitmap.Config;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff.Mode;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.PersistableBundle;
import androidx.preference.PreferenceManager;
import android.util.Log;
import android.util.TypedValue;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;

import com.amulyakhare.textdrawable.TextDrawable;
import com.amulyakhare.textdrawable.util.ColorGenerator;
import com.bumptech.glide.request.target.BitmapImageViewTarget;

import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;

import de.bernd.shandschuh.sparserss.provider.FeedData;
import de.bernd.shandschuh.sparserss.service.RssJobService;
import de.bernd.shandschuh.sparserss.util.EntryQueries;
import de.bernd.shandschuh.sparserss.util.FeedPictures;
import de.bernd.shandschuh.sparserss.util.FeedRefreshSchedule;

public class Util {

	private static final String TAG = Util.class.getSimpleName();

	/**
	 * grey for new
	 */
	public static final int colGrey=0xFF999999;
	/**
	 * darkGrey for not new
	 */
	public static final int colDarkGrey=0xFF737373;


	private static NetworkCapabilities getActiveNetworkCapabilities(Context context) {
		ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
		Network network = connectivityManager.getActiveNetwork();
		return network == null ? null : connectivityManager.getNetworkCapabilities(network);
	}

	public static boolean isNetworkConnected(Context context) {
		NetworkCapabilities capabilities = getActiveNetworkCapabilities(context);
		return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
	}

	public static boolean isWifiConnected(Context context) {
		NetworkCapabilities capabilities = getActiveNetworkCapabilities(context);
		return capabilities != null && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
	}

	public static Date startOfToday() {
		Calendar calendar = Calendar.getInstance();
		calendar.set(Calendar.HOUR_OF_DAY, 0);
		calendar.set(Calendar.MINUTE, 0);
		calendar.set(Calendar.SECOND, 0);
		calendar.set(Calendar.MILLISECOND, 0);
		return calendar.getTime();
	}

	public static void toastMessage(Activity activityIn, final String Text) {
		if (activityIn == null) {
			return;
		}
		final Activity activity = activityIn;
		activity.runOnUiThread(new Runnable() {
			public void run() {
				activity.runOnUiThread(new Runnable() {
					public void run() {
						Toast.makeText(activity, Text, Toast.LENGTH_SHORT).show();
					}
				});
			}
		});
	}

	public static void toastMessageLong(Activity activityIn, final String Text) {
		if (activityIn == null) {
			return;
		}
		final Activity activity = activityIn;
		activity.runOnUiThread(new Runnable() {
			public void run() {
				activity.runOnUiThread(new Runnable() {
					public void run() {
						Toast.makeText(activity, Text, Toast.LENGTH_LONG).show();
					}
				});
			}
		});
	}

    public static void msgBox(Context contect, final String text) {
        AlertDialog.Builder alert = new AlertDialog.Builder(contect);
        alert.setMessage(text);
        alert.setPositiveButton("Ok", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int whichButton) {
            }
        });
        alert.show();
    }

    ////////////////////////////////////////////////////////
	// aus MainTabActivity ////////////////////////////
	////////////////////////////////////////////////////////

	public static boolean isCurrentlyRefreshing(Activity activity) {
		return RssJobService.isUserVisibleRefreshRunning();
	}

	private static Boolean LIGHTTHEME;

	public static boolean isLightTheme(Context context) {
		return (Util.getColorMode(context)==0);
		/**
		if (context != null) {
			if (LIGHTTHEME == null) {
				LIGHTTHEME = PreferenceManager.getDefaultSharedPreferences(context)
						.getBoolean(Strings.SETTINGS_LIGHTTHEME, true);
			}
			return LIGHTTHEME;
		}
		return true;
		 **/
	}


	public static final String SETTINGS_COLOR_MODE = "SETTINGS_COLOR_MODE";

	/**
	 * 0,1,2 for "Light Mode", "Dark Mode","Night Mode"
	 */
	public static int getColorMode(Context context) {
		return PreferenceManager.getDefaultSharedPreferences(context).getInt(SETTINGS_COLOR_MODE, 0);
	}

	/**
	 * 0,1,2 for "Light Mode", "Dark Mode","Night Mode"
	 */
	public static void setColorMode(Context context, int colorMode) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		SharedPreferences.Editor editor = prefs.edit();
		editor.putInt(SETTINGS_COLOR_MODE, colorMode);
		editor.commit();
	}


	public static final String PREFERENCE_TEST_LIST_PREFS = "PREFERENCE_TEST_LIST_PREFS";

	public static void setTestListPrefs(Context context, boolean wert) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		SharedPreferences.Editor editor = prefs.edit();
		editor.putBoolean(PREFERENCE_TEST_LIST_PREFS, wert);
		editor.commit();
	}

	/**
	 * True means Textlist, not CardView !
	 */
	public static boolean getTestListPrefs(Context context) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		return prefs.getBoolean(PREFERENCE_TEST_LIST_PREFS, true);
	}



	public static final String PREFERENCE_TEASER = "PREFERENCE_TEASER";

	public static void setTeaserPrefs(Context context, boolean wert) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		SharedPreferences.Editor editor = prefs.edit();
		editor.putBoolean(PREFERENCE_TEASER, wert);
		editor.commit();
	}

	/**
	 * True means Textlist, not CardView !
	 */
	public static boolean getTeaserPrefs(Context context) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		return prefs.getBoolean(PREFERENCE_TEASER, true);
	}

	private static File imageFolder = null;
	private static File pdfFolder = null;

	/**
	 * /storage/emulated/0/Android/data/de.bernd.shandschuh.sparserss/files/
	 * images
	 */
	public static File getImageFolderFile(Context context) {
		if (imageFolder != null) {
			return imageFolder;
		}
		if (context == null) {
			return null;
		}
		imageFolder = context.getExternalFilesDir("images");
		if (imageFolder == null) {
			imageFolder = new File(context.getFilesDir(), "images");
		}
		if (!imageFolder.exists()) {
			imageFolder.mkdirs();
		}
		return imageFolder;
	}

	/**
	 * /storage/emulated/0/Android/data/de.bernd.shandschuh.sparserss/files/
	 * pdfs
	 */
	public static File getPdfFolderFile(Context context) {
		if (pdfFolder != null) {
			return pdfFolder;
		}
		if (context == null) {
			return null;
		}
		pdfFolder = context.getExternalFilesDir("pdfs");
		if (pdfFolder == null) {
			pdfFolder = new File(context.getFilesDir(), "pdfs");
		}
		if (!pdfFolder.exists()) {
			pdfFolder.mkdirs();
		}
		return pdfFolder;
	}

	public static final String PREFERENCE_VIEWER_PREFS = "PREFERENCE_VIEWER_PREFS";

	/**
	 * Konfiguriert den Viewer je Feed per Prefs
	 * 
	 * @param viewerInt
	 */
	public static void setViewerPrefs(Context context, String FeedId, int viewerInt) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		SharedPreferences.Editor editor = prefs.edit();
		editor.putInt(PREFERENCE_VIEWER_PREFS + FeedId, viewerInt);
		editor.commit();
	}

	public static int getViewerPrefs(Context context, String FeedId) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		return prefs.getInt(PREFERENCE_VIEWER_PREFS + FeedId, 0); // 0 Feed
	}

	public static boolean showPics(Context context) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		boolean ret = prefs.getBoolean(Strings.SETTINGS_DISABLEPICTURES, false);
		return !ret; // disable != showPics
	}

	public static final String SETTINGS_SHOW_PICTURES = "SETTINGS_SHOW_PICTURES";

	public static boolean showPics(Context context, String feedId) {
		boolean globalShowPics = showPics(context);
		if (feedId == null || feedId.length() == 0) {
			return globalShowPics;
		}
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		String key = SETTINGS_SHOW_PICTURES + feedId;
		Boolean feedOverride = prefs.contains(key) ? Boolean.valueOf(prefs.getBoolean(key, globalShowPics)) : null;
		return FeedPictures.showPics(globalShowPics, feedOverride);
	}

	public static void setShowPics(Context context, String feedId, boolean show) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		SharedPreferences.Editor editor = prefs.edit();
		editor.putBoolean(SETTINGS_SHOW_PICTURES + feedId, show);
		editor.commit();
	}

	public static boolean hasShowPicsOverride(Context context, String feedId) {
		if (feedId == null || feedId.length() == 0) {
			return false;
		}
		return PreferenceManager.getDefaultSharedPreferences(context).contains(SETTINGS_SHOW_PICTURES + feedId);
	}

	public static void clearShowPics(Context context, String feedId) {
		if (feedId == null || feedId.length() == 0) {
			return;
		}
		SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(context).edit();
		editor.remove(SETTINGS_SHOW_PICTURES + feedId);
		editor.commit();
	}

	public static void clearFeedPreferences(Context context, String feedId) {
		if (feedId == null || feedId.length() == 0) {
			return;
		}
		SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(context).edit();
		editor.remove(PREFERENCE_VIEWER_PREFS + feedId);
		editor.remove(SETTINGS_SHOW_COVER + feedId);
		editor.commit();
		clearShowPics(context, feedId);
	}

	public static final String SETTINGS_SHOW_COVER = "SETTINGS_SHOW_COVER";

	/**
	 * boolean per feed to load and show a Background Cover
	 */
	public static boolean showCover(Context context, String feedid) {
		if (!showPics(context, feedid)) {
			return false;
		}
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		boolean ret = prefs.getBoolean(SETTINGS_SHOW_COVER + feedid, true);
		return ret;
	}

	public static boolean getShowCoverPreference(Context context, String feedId) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		return prefs.getBoolean(SETTINGS_SHOW_COVER + feedId, true);
	}

	public static void setShowCover(Context context, String FeedId, boolean show) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		SharedPreferences.Editor editor = prefs.edit();
		editor.putBoolean(SETTINGS_SHOW_COVER + FeedId, show);
		editor.commit();
	}

	public static String getVersionNumber(Context context) {
		String version = "?";
		try {
			PackageInfo packagInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
			version = packagInfo.versionName;
		} catch (PackageManager.NameNotFoundException e) {
		}
		;

		return version;
	}

	/**
	 * button immage size is 24 dp ( button 32 dp) ret button immage size in
	 * pixel
	 */
	public static int getButtonSizeInPixel(Context context) {
		// Resources r = context.getResources();
		// return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
		// 60, r.getDisplayMetrics());
		return (int) (24 * Resources.getSystem().getDisplayMetrics().density); // 4.0
																				// *
																				// 24
																				// =
																				// 96
	}

	public static TextDrawable getRoundButtonImage(Context context, Object colorObject, String title) {

		String letter;
		if (title == null || "".equals(title)) {
			letter = title = "F";
		} else {
			letter = title.substring(0, 1).toUpperCase();
		}

		int buttonSize = getButtonSizeInPixel(context);
		ColorGenerator generator = ColorGenerator.DEFAULT;
		int color = generator.getColor(title); // The color is specific to the
												// feedId (which shouldn't
												// change)

		TextDrawable textDrawable = TextDrawable.builder().beginConfig().width(buttonSize) // /3
																							// entfernt
																							// width
																							// in
																							// px
				.height(buttonSize) // height in px
				.endConfig().buildRound(letter, color);
		return textDrawable;
	}

	// http://stackoverflow.com/questions/20743859/imageview-rounded-corners
	public static Bitmap getRoundedBitmap(Bitmap bitmap) {
		Bitmap output = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(), Config.ARGB_8888);
		Canvas canvas = new Canvas(output);

		final int color = 0xff424242;
		final Paint paint = new Paint();
		final Rect rect = new Rect(0, 0, bitmap.getWidth(), bitmap.getHeight());
		final RectF rectF = new RectF(rect);
		final float roundPx = 12;

		paint.setAntiAlias(true);
		canvas.drawARGB(0, 0, 0, 0);
		paint.setColor(color);
		// canvas.drawRoundRect(rectF, roundPx, roundPx, paint);
		// //getRoundedCornerBitmap
		canvas.drawOval(rectF, paint); // getRoundedBitmap

		paint.setXfermode(new PorterDuffXfermode(Mode.SRC_IN));
		canvas.drawBitmap(bitmap, rect, rect, paint);

		return output;
	}

	public static int getFeedIdZuEntryId(Context context, String id) {
		if (id == null || "".equals(id)) {
			return 0;
		}
		Uri selectUri = FeedData.EntryColumns.ENTRY_CONTENT_URI(id);
		Cursor entryCursor = context.getContentResolver().query(selectUri, EntryQueries.FEED_ID_PROJECTION, null, null, null);

		int feedIdPosition = entryCursor.getColumnIndex(FeedData.EntryColumns.FEED_ID);

		int feedId = -1;
		if (entryCursor.moveToFirst()) {
			feedId = entryCursor.getInt(feedIdPosition); // bah
		}
		entryCursor.close();
		return feedId;
	}

	public static final String SETTINGS_SHOW_BOTTOM_BAR = "SETTINGS_SHOW_BOTTOM_BAR";

	public static boolean showBottomBar(Context context) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		boolean ret = prefs.getBoolean(SETTINGS_SHOW_BOTTOM_BAR, true);
		return ret;
	}

	public static void setShowBottomBar(Context context, boolean value) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		SharedPreferences.Editor editor = prefs.edit();
		editor.putBoolean(SETTINGS_SHOW_BOTTOM_BAR, value);
		editor.commit();
	}

	
	public static BitmapImageViewTarget getRoundedImageTarget(final Context context, final ImageView imageView,
			final float radius) {
		
		return new BitmapImageViewTarget(imageView) {
			@Override
			protected void setResource(final Bitmap resource) {
				RoundedBitmapDrawable circularBitmapDrawable = RoundedBitmapDrawableFactory
						.create(context.getResources(), resource);
				circularBitmapDrawable.setCornerRadius(radius);
				imageView.setImageDrawable(circularBitmapDrawable);
			}
		};
	}

	public static String takeFirstSrc(String strHtml) {
		if(strHtml!=null && !"".equals(strHtml)){
			int pos = strHtml.indexOf("src=\"");
			if(pos>0){
				pos+=5;
				int posEnd=strHtml.indexOf("\"", pos);
				if(posEnd>-1){
					String url=strHtml.substring(pos,posEnd);
					return url;
				}
			}
			// src auch ohne "
			pos = strHtml.indexOf("src=");
			if(pos>0){
				pos+=4;
				int posEnd=strHtml.indexOf(" ", pos);
				if(posEnd>-1){
					String url=strHtml.substring(pos,posEnd);
					return url;
				}
			}
		}
		return null;
	}


	public static final String PREFERENCE_BROWSER_PACKAGE= "PREFERENCE_BROWSER_PACKAGE";

	/**
	 * @param wert as package from browser
	 */
	public static void setBrowserPackagePrefs(Context context, String wert) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		SharedPreferences.Editor editor = prefs.edit();
		editor.putString(PREFERENCE_BROWSER_PACKAGE, wert);
		editor.commit();
	}

	/**
	 * Letzte auswahl aus popup_menu_browser
	 * @param context
	 * @return
	 * 0 default/system browser null
	 * 1 chrome "com.android.chrome"
	 * 2 edge "com.microsoft.emmx"
	 * 3 firefox klar "org.mozilla.klar"
	 */
	public static String getBrowserPackagePrefs(Context context) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		return prefs.getString(PREFERENCE_BROWSER_PACKAGE,null);
	}

	private static final String SIXTYMINUTES = "3600000";

	public static final int PERIODIC_JOB_ID = 1;

	public static final int IMMEDIATE_JOB_ID = 2;

	public static boolean isImmediateRefreshJobId(int jobId) {
		return jobId == IMMEDIATE_JOB_ID;
	}

	/** Schedules or cancels the periodic refresh to match the stored settings. */
	public static void applyRefreshSettings(Context context) {
		if (PreferenceManager.getDefaultSharedPreferences(context).getBoolean(Strings.SETTINGS_REFRESHENABLED, false)) {
			enqueueJob(context, true, true);
			context.sendBroadcast(new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE));
		} else {
			context.getSystemService(JobScheduler.class).cancel(PERIODIC_JOB_ID);
			context.getSystemService(JobScheduler.class).cancel(IMMEDIATE_JOB_ID);
		}
	}

	/**
	 * Ensures a pending periodic refresh job exists without pushing its deadline later.
	 * Use on app start when automatic refresh is enabled; prefer {@link #applyRefreshSettings} when the user changes settings.
	 */
	public static void ensurePeriodicRefreshScheduled(Context context) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		if (!prefs.getBoolean(Strings.SETTINGS_REFRESHENABLED, false)) {
			return;
		}
		JobScheduler tm = context.getSystemService(JobScheduler.class);
		boolean periodicPending = false;
		for (JobInfo job : tm.getAllPendingJobs()) {
			if (job.getId() == PERIODIC_JOB_ID) {
				if (schedulesPeriodicRefresh() && job.isPeriodic()) {
					periodicPending = true;
					break;
				}
				tm.cancel(PERIODIC_JOB_ID);
				break;
			}
		}
		if (!periodicPending) {
			enqueueJob(context, true, true);
		}
		scheduleOverdueAutoRefreshIfNeeded(context, prefs);
	}

	/** Runs a one-shot refresh when the interval has elapsed but JobScheduler has not fired yet (common under Doze). */
	static void scheduleOverdueAutoRefreshIfNeeded(Context context, SharedPreferences prefs) {
		if (prefs.getBoolean(Strings.SETTINGS_REFRESHONPENENABLED, false)) {
			return;
		}
		if (RssJobService.isRunning()) {
			return;
		}
		long intervalMs = refreshIntervalMs(prefs);
		long lastRefresh = prefs.getLong(Strings.PREFERENCE_LASTSCHEDULEDREFRESH, 0);
		if (!FeedRefreshSchedule.isOverdue(lastRefresh, intervalMs, System.currentTimeMillis())) {
			return;
		}
		enqueueJob(context, false, true);
	}

	static long refreshIntervalMs(SharedPreferences prefs) {
		return FeedRefreshSchedule.parseIntervalMs(
				prefs.getString(Strings.SETTINGS_REFRESHINTERVAL, SIXTYMINUTES), SIXTYMINUTES);
	}

	public static void scheduleJob(Context context, final boolean doShedule) {
		scheduleJob(context, doShedule, true);
	}

	public static void scheduleJob(Context context, final boolean doShedule, final boolean applyAutoRefreshExclusions) {
		enqueueJob(context, doShedule, applyAutoRefreshExclusions);
		if (!doShedule) {
			context.sendBroadcast(new Intent(Strings.ACTION_REFRESHFEEDS).setPackage(context.getPackageName()));
		}
		context.sendBroadcast(new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE));
	}

	public static void enqueueJob(Context context, final boolean doShedule) {
		enqueueJob(context, doShedule, true);
	}

	public static boolean schedulesPeriodicRefresh() {
		return android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N;
	}

	public static void enqueueJob(Context context, final boolean doShedule, final boolean applyAutoRefreshExclusions) {

		// aus // "Scheduling job in BootCompletedBroadcastReceiver");
		Log.d("Util", "Util . SCHEDULEJOB " + doShedule);
		ComponentName mServiceComponent = new ComponentName(context, RssJobService.class);
		int jobid = doShedule ? PERIODIC_JOB_ID : IMMEDIATE_JOB_ID;
		JobInfo.Builder jobBuilder = new JobInfo.Builder(jobid, mServiceComponent);
		//	builder.setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED);  // nur wlan
		jobBuilder.setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);

		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);

		int time = (int) refreshIntervalMs(prefs);
		Log.d("Util", "Util . SCHEDULEJOB " + time);

        if (doShedule) {
			if (schedulesPeriodicRefresh()) {
				jobBuilder.setPeriodic(time);
			} else {
				jobBuilder.setMinimumLatency(time);
				jobBuilder.setOverrideDeadline(time * 2);
			}
			jobBuilder.setPersisted(true);
        }

		PersistableBundle extras = new PersistableBundle();
		//extras.putString(Strings.FEEDID, id);
		extras.putBoolean(Strings.REFRESH_APPLY_AUTO_EXCLUSIONS, applyAutoRefreshExclusions);
		jobBuilder.setExtras(extras);
		JobScheduler tm = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
		tm.schedule(jobBuilder.build());

		for (int i = 0; i < tm.getAllPendingJobs().size(); i++) {
			JobInfo jobInfo=tm.getAllPendingJobs().get(i);
			Log.d("Util", "Util . SCHEDULEJOB jobInfo " + jobInfo.getId());
		}
	}

	public static void jobInfos(Context context) {
		JobScheduler tm = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
		int size=tm.getAllPendingJobs().size();
		String text="Pendings Jobs: " + size;
		SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(context);
		long lastRun=prefs.getLong(Strings.PREFERENCE_LASTSCHEDULEDREFRESH, 0);
		if(lastRun>0){
			SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String currentDateTime = dateFormat.format(new Date(lastRun));
			text+="\nLastRun " + currentDateTime;
		}
		int delta = Math.max(900000, Integer.parseInt(prefs.getString(Strings.SETTINGS_REFRESHINTERVAL, SIXTYMINUTES)));
		int min=delta/60000;
		text+="\nSchedule " + min + " minutes";
		Util.msgBox(context,text);
	}

	public static File  loadCover(Context context, String id, String linkGrafik){
		String mImageFolder = Util.getImageFolderFile(context).toString();
		String pathToImage = mImageFolder + "/" + id + "_cover.jpg";
		File imageFile = new File(pathToImage);
		if(imageFile.exists()){
			return imageFile;
		}else{
			try {
				byte[] data = RssJobService.getBytes(new URL(linkGrafik).openStream());
				FileOutputStream fos = new FileOutputStream(pathToImage);
				fos.write(data);
				fos.close();
				imageFile = new File(pathToImage);
				return imageFile;
			} catch (Exception e) {
				System.err.println("Err Run loading " + linkGrafik + " " + e);
			}
		}
		return null;
	}

	public static final String PREFERENCE_LAST_ENTRY_ID = "PREFERENCE_LAST_ARTIKEL_ID";

	/**
	 * save _id from Last Entry maybe for reloading
	 */
	public static void setLastEntryId(Context context, String entryId) {
		//System.out.println("setLastEntryId " + entryId);
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		SharedPreferences.Editor editor = prefs.edit();
		editor.putString(PREFERENCE_LAST_ENTRY_ID, entryId);
		editor.commit();
	}

	public static String getLastEntryId(Context context) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		return prefs.getString(PREFERENCE_LAST_ENTRY_ID, null); // 0 Feed
	}


	public static void setTheme(Activity activity) {

		//0,1,2 for "Light Mode", "Dark Mode","Night Mode"
		int colorMode = Util.getColorMode(activity);
		if(colorMode==0){
			//AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
			activity.setTheme(R.style.MyTheme_Light);
		}else if (colorMode==1){
			//AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
			activity.setTheme(R.style.MyThemeDark);
		}else{
			//AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
			activity.setTheme(R.style.MyThemeNight);
		}
	}

	public static final String PREFERENCE_SCROLL_PAGE = "PREFERENCE_SCROLL_PAGE";

	public static boolean scrollPage(Context context) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		boolean ret = prefs.getBoolean(PREFERENCE_SCROLL_PAGE, true);
		return ret;
    }

	public static void setScrollPage(Context context, boolean bScroll) {
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
		SharedPreferences.Editor editor = prefs.edit();
		editor.putBoolean(PREFERENCE_SCROLL_PAGE, bScroll);
		editor.commit();
	}

	public static int fetchPrimaryColor(Activity context) {
		TypedValue typedValue = new TypedValue();

		TypedArray a = context.obtainStyledAttributes(typedValue.data, new int[] { R.attr.theme_textColorPrimary});
		int color = a.getColor(0, 0);

		a.recycle();

		return color;
	}

	public static int fetchSecondaryColor(Activity context) {
		TypedValue typedValue = new TypedValue();

		TypedArray a = context.obtainStyledAttributes(typedValue.data, new int[] { R.attr.theme_textColorSecondary});
		int color = a.getColor(0, 0);

		a.recycle();

		return color;
	}

}

