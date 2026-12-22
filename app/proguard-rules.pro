# Keep Glance ActionCallbacks (instantiated via reflection by GlanceAppWidget)
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# Keep WorkManager CoroutineWorker and AppWidget receiver
-keep class de.paulrennecke.klimaaachen.UpdateWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class de.paulrennecke.klimaaachen.SensorWidgetReceiver {
    public <init>();
}
-keep class de.paulrennecke.klimaaachen.SensorWidget {
    public <init>();
}

# Keep RoomDatabase subclasses & generated _Impl constructors (used by WorkManager's WorkDatabase)
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}

# Keep WorkManager InputMergers & ListenableWorkers (instantiated via reflection; required for Glance SessionWorker & UpdateWorker under R8 full mode)
-keep class * extends androidx.work.InputMerger {
    public <init>();
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
