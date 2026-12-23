package com.my.newproject59;
import android.view.*;
import android.widget.*;
import android.content.pm.*;
import org.junit.*;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.android.controller.ActivityController;
@RunWith(RobolectricTestRunner.class)
@Config(sdk={29,35},manifest=Config.NONE,qualifiers="w320dp-h560dp")
public class ScreenTest {
 ActivityController<FlowActivity> ctl;FlowActivity a;
 @Before public void init(){ctl=Robolectric.buildActivity(FlowActivity.class).setup();a=ctl.get();}
 @After public void close(){if(ctl!=null)ctl.pause().stop().destroy();}
 void install(String pkg){
  PackageInfo p=new PackageInfo();p.packageName=pkg;p.applicationInfo=new ApplicationInfo();
  p.applicationInfo.packageName=pkg;p.applicationInfo.flags|=ApplicationInfo.FLAG_INSTALLED;p.applicationInfo.enabled=true;
  Shadows.shadowOf(a.getPackageManager()).installPackage(p);
 }
 @Test public void sources(){a.home.tab=3;a.home.page(0);assertEquals(12,a.home.types.length);for(int i=0;i<12;i++){View v=a.home.symbol(i);assertTrue(v instanceof ImageView);assertEquals(a.home.sites[i],v.getContentDescription());assertNotNull(((ImageView)v).getDrawable());}}
 @Test public void nav(){
  for(int i=0;i<5;i++){
   a.home.nav.getChildAt(i).performClick();assertEquals(new int[]{0,3,1,4,2}[i],a.home.page);
   assertEquals(5,a.home.nav.getChildCount());
  }
  a.onBackPressed();assertEquals(0,a.home.page);
 }
 @Test public void business(){
  install("com.whatsapp.w4b");a.home.page(3);
  assertEquals(2,a.home.hub.lastMask);assertEquals(1,a.home.hub.account);
  String uri="content://com.android.externalstorage.documents/tree/primary%3AAndroid%2Fmedia%2Fcom.whatsapp.w4b%2FWhatsApp%20Business%2FMedia";
  a.home.prefs.edit().putString("statuses0",uri).apply();
  String[] paths=a.home.hub.folders();assertEquals("",paths[0]);assertEquals(uri,paths[1]);
 }
 @Test public void both(){install("com.whatsapp");install("com.whatsapp.w4b");a.home.page(3);assertEquals(3,a.home.hub.lastMask);
  ((ViewGroup)a.home.stack.getChildAt(1)).getChildAt(1).performClick();assertEquals(1,a.home.hub.account);
  ((ViewGroup)a.home.stack.getChildAt(1)).getChildAt(0).performClick();assertEquals(0,a.home.hub.account);
 }
 @Test public void normal(){install("com.whatsapp");a.home.page(3);assertEquals(1,a.home.hub.lastMask);assertEquals(0,a.home.hub.account);}
 @Test public void none(){a.home.page(3);assertEquals(-1,a.home.hub.account);}
 @Test public void rotate(){a.home.input.setText("https://example.org/a.jpg");a.home.page(2);ctl.recreate();a=ctl.get();assertEquals(2,a.home.page);a.home.page(0);assertEquals("https://example.org/a.jpg",a.home.input.getText().toString());}
 View find(View v,String s){
  if(v instanceof TextView&&((TextView)v).getText().toString().startsWith(s))return v;
  if(v instanceof ViewGroup){ViewGroup group=(ViewGroup)v;for(int i=0;i<group.getChildCount();i++){View x=find(group.getChildAt(i),s);if(x!=null)return x;}}
  return null;
 }
 void gallery(){
  MediaHub hub=a.home.hub;hub.link="https://www.instagram.com/p/DhQDq5SkTb-/";
  for(int i=1;i<=15;i++)hub.found.put("https://s.cdninstagram.com/"+i+".mp4","Video  "+i+" / 15");
  a.home.page(4);
 }
 @Test public void selectAll(){
  gallery();find(a.home.stack,"Select all").performClick();assertEquals(15,a.home.hub.selection.size());
  find(a.home.stack,"Select all").performClick();assertEquals(0,a.home.hub.selection.size());
 }
 @Test public void rotateSelection(){
  gallery();find(a.home.stack,"Select all").performClick();ctl.recreate();a=ctl.get();
  assertEquals(4,a.home.page);assertEquals(15,a.home.hub.selection.size());assertNotNull(find(a.home.stack,"15 items"));
 }
 @Test public void changedGrant(){
  install("com.whatsapp");install("com.whatsapp.w4b");a.home.page(3);
  String wrong="content://com.android.externalstorage.documents/tree/primary%3AAndroid%2Fmedia%2Fcom.whatsapp.w4b%2FWhatsApp%20Business%2FMedia";
  a.home.hub.result(51,new android.content.Intent().setData(android.net.Uri.parse(wrong)));
  assertEquals("",a.home.hub.folders()[0]);assertEquals("",a.home.hub.folders()[1]);
 }
 @Test public void saveOrder(){
  gallery();find(a.home.stack,"Video  12 /").performClick();find(a.home.stack,"Video  2 /").performClick();
  find(a.home.stack,"Save selected").performClick();
  android.content.Intent i=Shadows.shadowOf(a).getNextStartedService();
  assertNotNull(i);assertEquals(java.util.Arrays.asList("https://s.cdninstagram.com/2.mp4","https://s.cdninstagram.com/12.mp4"),i.getStringArrayListExtra("media"));
 }
 @Test public void networkPolicy(){
  assertTrue(Transfer.transientFailure(new java.io.IOException("HTTP 503")));
  assertTrue(Transfer.transientFailure(new java.net.SocketTimeoutException()));
  assertFalse(Transfer.transientFailure(new java.io.IOException("HTTP 403")));
  assertFalse(Transfer.transientFailure(new java.io.IOException("HTTP 429")));
  assertFalse(Transfer.transientFailure(new java.io.IOException("File exceeds import limit")));
 }
 @Test public void retrySubset(){
  Transfer svc=Robolectric.buildService(Transfer.class).create().get();
  android.content.Intent original=new android.content.Intent(a,Transfer.class).putExtra("mode",4).putExtra("url","https://example.org/first\nhttps://example.org/second");
  java.util.ArrayList<String> failed=new java.util.ArrayList<>();failed.add("https://example.org/second");
  svc.failedItems(original,false,failed);
  assertEquals(failed.get(0),Transfer.retryIntent().getStringExtra("url"));assertEquals(4,Transfer.retryIntent().getIntExtra("mode",0));
  Transfer.retryUntil=-1;assertNull(Transfer.retryIntent());
 }
 @Test public void cancelRetry(){
  Transfer svc=Robolectric.buildService(Transfer.class).create().get();
  Transfer.retry=null;Transfer.cancelled=true;
  svc.failedItems(new android.content.Intent(),true,new java.util.ArrayList<>(java.util.Arrays.asList("https://example.org/f")));
  assertNull(Transfer.retryIntent());Transfer.cancelled=false;
 }
 @Test public void allTabsSmallScreen(){
  for(int i=0;i<5;i++){
   a.home.page(i);
   View root=a.home.root;
   root.measure(View.MeasureSpec.makeMeasureSpec(320,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(560,View.MeasureSpec.EXACTLY));
   root.layout(0,0,320,560);assertTrue(a.home.nav.getBottom()<=560);
   for(int k=0;k<5;k++)assertTrue(a.home.nav.getChildAt(k).getWidth()>0);
  }
 }
 @Test public void mixedPosts(){
  String input="https://www.facebook.com/share/p/18uF9e9mHa/\nhttps://youtube.com/post/UgkxKo0zKowqBKWrSFJcaBSqfljWmm09fASE";
  a.home.review(input);
  android.app.AlertDialog picker=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  assertTrue(picker.isShowing());assertEquals(2,picker.getListView().getCount());assertNull(a.home.sheet);
  picker.dismiss();
 }
 @Test public void failureNotice(){
  Transfer svc=Robolectric.buildService(Transfer.class).create().get();
  Transfer.failureReason="Restricted or login required";Transfer.cancelled=false;
  android.app.Notification note=svc.note("Download failed",false);
  assertEquals(Transfer.failureReason,note.extras.getCharSequence(android.app.Notification.EXTRA_TEXT));
  assertEquals("Download failed",note.extras.getCharSequence(android.app.Notification.EXTRA_TITLE));
 }
 @Test public void failureDialog(){
  Transfer.hasSaved=false;Transfer.retry=null;Transfer.message="Download failed";
  Transfer.report="Restricted or login required";Transfer.failedSource="https://www.facebook.com/share/p/18uF9e9mHa/";
  a.home.watch.run();a.home.cancel.performClick();
  android.app.AlertDialog dlg=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
  assertEquals("Open source",dlg.getButton(-1).getText().toString());
  assertNotEquals(View.VISIBLE,dlg.getButton(-3).getVisibility());dlg.dismiss();
 }
 @Test public void communityView(){
  a.home.hub.link="https://youtube.com/post/UgkxKo0zKowqBKWrSFJcaBSqfljWmm09fASE";
  a.home.page(4);assertNotNull(find(a.home.stack,"Open YouTube"));assertNull(find(a.home.stack,"Audio & video formats"));
 }
 @Test public void socialLinkRules(){
  assertTrue(SocialPost.fbPost("https://www.facebook.com/share/p/18uF9e9mHa/"));
  assertTrue(SocialPost.login(java.net.URI.create("https://m.facebook.com/login/?next=home")));
  assertFalse(SocialPost.fbPost("https://www.facebook.com/share/r/123456/"));
  assertFalse(SocialPost.fbPost("https://anotherfacebook.com/share/p/1234/"));
  assertFalse(Links.retryable(Links.failure(new java.io.IOException("Facebook login required"))));
  assertFalse(Links.retryable(Links.failure(new java.io.IOException("HTTP 403"))));
  assertTrue(Links.retryable(Links.failure(new java.net.SocketTimeoutException())));
  assertNull(SocialPost.youtube("https://youtube.com/shorts/Nkmwkje7z50"));
 }
 @Test public void librarySearchAndPlayer(){
  a.home.prefs.edit().putString("history","[null,{'uri':'content://media/video/1','name':'Sample_clip.mp4'},{'uri':'content://media/audio/2','name':'Song.mp3'}]").commit();
  a.home.libraryQuery="sample clip";a.home.page(1);
  assertNotNull(find(a.home.stack,"Sample clip"));assertNull(find(a.home.stack,"Song.mp3"));
  View t=find(a.home.stack,"Sample clip");
  ((View)t.getParent().getParent()).performClick();
  assertTrue(a.home.viewer.isShowing());assertNotNull(a.home.playback);
  assertNull(Shadows.shadowOf(a).getNextStartedActivity());
  a.home.viewer.dismiss();
  a.home.libraryQuery="missing";a.home.page(1);assertNotNull(find(a.home.stack,"No matching files"));
  a.home.prefs.edit().remove("history").commit();
 }
 @Test public void redditTools(){
  a.home.hub.link="https://www.reddit.com/r/CarsIndia/s/dY6HtBju3i";
  a.home.page(4);assertNotNull(find(a.home.stack,"Open Reddit"));assertNotNull(find(a.home.stack,"Audio & video formats"));
 }
 @Test public void shortcutOverride(){
  a.home.setShortcutTitle("  Quick picks  ");a.home.page(0);assertNotNull(find(a.home.stack,"Quick picks"));
  ctl.recreate();a=ctl.get();assertEquals("Quick picks",a.home.shortcutTitle());
  a.home.setShortcutTitle("");assertEquals("Shortcuts",a.home.shortcutTitle());
 }
 @Test public void privacyNavigation(){
  a.home.page(2);View v=find(a.home.stack,"Privacy & data");((View)v.getParent().getParent()).performClick();
  assertEquals(5,a.home.page);assertNotNull(find(a.home.stack,"Privacy policy"));
  a.onBackPressed();assertEquals(2,a.home.page);
 }
 @Test public void historyScope(){
  a.home.prefs.edit().putString("history","[]").putString("tree","content://test/tree/a").putString("statuses0","abc").apply();
  a.home.resetLocal(false);assertFalse(a.home.prefs.contains("history"));assertTrue(a.home.prefs.contains("tree"));
  a.home.resetLocal(true);assertFalse(a.home.prefs.contains("tree"));assertFalse(a.home.prefs.contains("statuses0"));
 }
 @Test public void blockResetDuringTransfer(){
  a.home.prefs.edit().putString("history","[]").apply();
  try{Transfer.busy=true;a.home.resetLocal(false);assertTrue(a.home.prefs.contains("history"));}
  finally{Transfer.busy=false;a.home.prefs.edit().remove("history").apply();}
 }
 void completeOnline(){FlowActivity.Home.recordBatch(a.home.prefs,1,1,false,true);a.home.refreshOffer();}
 @Test public void offerFrequencyAndDismiss(){
  a.home.prefs.edit().remove(FlowActivity.Home.OFFER_COUNT).commit();a.home.page(0);
  FlowActivity.Home.recordBatch(a.home.prefs,0,1,false,true);
  FlowActivity.Home.recordBatch(a.home.prefs,1,2,false,true);
  FlowActivity.Home.recordBatch(a.home.prefs,1,1,true,true);
  FlowActivity.Home.recordBatch(a.home.prefs,1,1,false,false);
  assertEquals(0,a.home.prefs.getInt(FlowActivity.Home.OFFER_COUNT,0));
  FlowActivity.Home.recordBatch(a.home.prefs,15,15,false,true);
  completeOnline();assertEquals(View.GONE,a.home.sponsor.getVisibility());
  ctl.recreate();a=ctl.get();completeOnline();
  assertEquals(View.VISIBLE,a.home.sponsor.getVisibility());
  assertNull(Shadows.shadowOf(a).getNextStartedActivity());
  a.home.page(1);assertNull(a.home.sponsor);a.home.page(0);
  find(a.home.sponsor,"Dismiss").performClick();assertFalse(a.home.offerDue());
  assertNull(Shadows.shadowOf(a).getNextStartedActivity());
  completeOnline();assertEquals(View.GONE,a.home.sponsor.getVisibility());
  a.home.prefs.edit().remove(FlowActivity.Home.OFFER_COUNT).commit();
 }
 @Test public void sponsoredLinkOnlyOnExplicitTap(){
  a.home.prefs.edit().remove(FlowActivity.Home.OFFER_COUNT).commit();a.home.page(0);
  completeOnline();completeOnline();completeOnline();
  View button=find(a.home.sponsor,"View sponsored offer");
  assertNotNull(button);assertNull(Shadows.shadowOf(a).getNextStartedActivity());
  button.performClick();button.performClick();
  android.content.Intent intent=Shadows.shadowOf(a).getNextStartedActivity();
  assertEquals(android.content.Intent.ACTION_VIEW,intent.getAction());
  assertEquals("https://uplcm.com/4/12550834",intent.getDataString());
  assertNull(intent.getExtras());assertNull(Shadows.shadowOf(a).getNextStartedActivity());
  assertEquals(View.GONE,a.home.sponsor.getVisibility());
 }
 @Test public void noOfferDuringTransfer(){
  a.home.page(0);completeOnline();completeOnline();completeOnline();
  try{Transfer.busy=true;a.home.refreshOffer();assertEquals(View.GONE,a.home.sponsor.getVisibility());}
  finally{Transfer.busy=false;}
  a.home.refreshOffer();assertEquals(View.VISIBLE,a.home.sponsor.getVisibility());
  a.home.resetLocal(false);assertFalse(a.home.offerDue());
 }

 @Test public void optionalAdStartsOneTransfer(){
  a.home.page(0);completeOnline();completeOnline();completeOnline();
  a.home.input.setText("https://example.org/clip.mp4");
  View v=find(a.home.sponsor,"Save + view ad");assertNotNull(v);
  v.performClick();v.performClick();
  android.content.Intent transfer=Shadows.shadowOf(a).getNextStartedService();
  assertNotNull(transfer);assertEquals("https://example.org/clip.mp4",transfer.getStringExtra("url"));
  assertNull(Shadows.shadowOf(a).getNextStartedService());
  android.content.Intent browser=Shadows.shadowOf(a).getNextStartedActivity();
  assertEquals(FlowActivity.Home.OFFER_URL,browser.getDataString());assertNull(browser.getExtras());
  assertNull(Shadows.shadowOf(a).getNextStartedActivity());assertFalse(a.home.offerDue());
 }
 @Test public void invalidOfferStopsBoth(){
  a.home.page(0);completeOnline();completeOnline();completeOnline();
  a.home.input.setText("bad link");a.home.offerAction.performClick();
  assertNull(Shadows.shadowOf(a).getNextStartedActivity());assertNull(Shadows.shadowOf(a).getNextStartedService());
  assertTrue(a.home.offerDue());a.home.resolveOffer(false);
 }
 @Test public void plainQuickSaveDoesNotLaunchAd(){
  a.home.page(0);completeOnline();completeOnline();completeOnline();
  a.home.input.setText("https://example.org/clip.mp4");a.home.submit(true);
  assertNotNull(Shadows.shadowOf(a).getNextStartedService());
  android.content.Intent prompt=Shadows.shadowOf(a).getNextStartedActivity();
  if(prompt!=null)assertEquals("android.content.pm.action.REQUEST_PERMISSIONS",prompt.getAction());
  assertNull(Shadows.shadowOf(a).getNextStartedActivity());
  a.home.prefs.edit().remove(FlowActivity.Home.OFFER_COUNT).apply();
 }
}
