import java.lang.reflect.*;
class Verify {
 static Class<?> c(String name)throws Exception{return Class.forName(name,false,Verify.class.getClassLoader());}
 public static void main(String[] args)throws Exception{
 String a="com.unity3d.ads.",b="com.unity3d.services.banners.";
 Class<?> sdk=c(a+"UnityAds"),activity=c("android.app.Activity"),banner=c(b+"BannerView");
 sdk.getMethod("initialize",c("android.content.Context"),String.class,boolean.class,c(a+"IUnityAdsInitializationListener"));
 sdk.getMethod("isInitialized");
 sdk.getMethod("load",String.class,c(a+"IUnityAdsLoadListener"));
 sdk.getMethod("show",activity,String.class,c(a+"UnityAdsShowOptions"),c(a+"IUnityAdsShowListener"));
 c(a+"UnityAdsShowOptions").getConstructor();
 banner.getConstructor(c("android.content.Context"),String.class,c(b+"UnityBannerSize"));
 c(b+"UnityBannerSize").getConstructor(int.class,int.class);
 banner.getMethod("setListener",c(b+"BannerView$IListener"));
 banner.getMethod("load");banner.getMethod("destroy");
 System.out.println("Verified 10 Unity 4.22.0 signatures");
 }}
