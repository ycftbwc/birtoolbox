-keep public class com.birtoolbox.MainActivity {
    public <init>();
    protected void onCreate(android.os.Bundle);
    protected void onResume();
    protected void onPause();
    protected void onNewIntent(android.content.Intent);
    protected void onActivityResult(int, int, android.content.Intent);
    protected void onDestroy();
    public void onBackPressed();
}
-keep public class com.birtoolbox.MainActivity$AlarmRx {
    public <init>();
    public void onReceive(android.content.Context, android.content.Intent);
}
-keep public class com.birtoolbox.MainActivity$RecSvc {
    public <init>();
    public int onStartCommand(android.content.Intent, int, int);
    public android.os.IBinder onBind(android.content.Intent);
}
-dontwarn **
-allowaccessmodification
-repackageclasses ''
-overloadaggressively
-mergeinterfacesaggressively
