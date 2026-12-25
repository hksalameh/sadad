package jo.hks.sadad

import android.app.*
import android.app.job.*
import android.content.*
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

object BackupManager {
    private const val JOB=8101
    private const val MAX=16*1024*1024
    fun prefs(c:Context)=c.getSharedPreferences("preferences",Context.MODE_PRIVATE)
    fun status(c:Context):String=prefs(c).getString("backup_status","لم تُنشأ نسخة احتياطية بعد")!!
    fun enabled(c:Context)=prefs(c).getBoolean("auto_backup",false)
    fun chooseFolder(c:Context,uri:Uri,password:String){
        configure(c,uri,password,"folder")
    }
    fun chooseDocument(c:Context,uri:Uri,password:String){
        configure(c,uri,password,"document")
    }
    private fun configure(c:Context,uri:Uri,password:String,mode:String){
        require(password.codePointCount(0,password.length)>=6){"كلمة مرور النسخة لا تقل عن 6 أحرف"}
        val protected=LocalCrypto.encode(LocalCrypto.seal(password,"sadad-backup-password-v1"))
        prefs(c).edit().putString("backup_tree",uri.toString()).putString("backup_mode",mode).putString("backup_pass",protected).putBoolean("auto_backup",true).apply()
        schedule(c)
    }
    fun disable(c:Context){
        prefs(c).edit().putBoolean("auto_backup",false).remove("backup_pass").remove("backup_tree").remove("backup_mode").apply()
        c.getSystemService(JobScheduler::class.java).cancel(JOB)
    }
    fun schedule(c:Context){
        if(!enabled(c))return
        val p=prefs(c)
        val days=when(p.getString("backup_period","daily")){"weekly"->7L;"monthly"->30L;else->1L}
        val scheduler=c.getSystemService(JobScheduler::class.java)
        val interval=days*24*60*60*1000L
        val network=if(p.getBoolean("backup_wifi",true))JobInfo.NETWORK_TYPE_UNMETERED else JobInfo.NETWORK_TYPE_ANY
        val existing=scheduler.getPendingJob(JOB)
        if(existing!=null&&existing.intervalMillis==interval&&existing.networkType==network)return
        val job=JobInfo.Builder(JOB,ComponentName(c,BackupJob::class.java))
            .setRequiredNetworkType(network).setRequiresBatteryNotLow(true).setPeriodic(interval).setPersisted(true).build()
        check(scheduler.schedule(job)==JobScheduler.RESULT_SUCCESS){"تعذر جدولة النسخ التلقائي"}
    }
    fun read(c:Context,uri:Uri):String{
        val stream=c.contentResolver.openInputStream(uri)?:throw IllegalStateException("تعذر فتح الملف")
        stream.use { s -> val out=ByteArrayOutputStream();val b=ByteArray(8192);var k:Int
            while(s.read(b).also{k=it}>0){if(out.size()+k>MAX)throw IllegalArgumentException("الملف كبير جدًا");out.write(b,0,k)}
            return out.toString("UTF-8")
        }
    }
    fun encrypted(c:Context,password:String):String{
        val store=LedgerStore(c);try{return NativeCore.run("backup",JSONObject().put("ledger",store.load()).put("password",password)) as String}finally{store.close()}
    }
    @Synchronized fun write(c:Context,uri:Uri,contents:String){
        c.contentResolver.openOutputStream(uri,"wt")?.use{it.write(contents.toByteArray(Charsets.UTF_8));it.flush()}?:throw IllegalStateException("تعذر إنشاء الملف")
        if(read(c,uri)!=contents)throw IllegalStateException("تعذر التحقق من النسخة المكتوبة")
        prefs(c).edit().putLong("backup_last",System.currentTimeMillis()).putString("backup_status","تم حفظ الملف المشفر والتحقق منه لدى مزود الملفات").apply()
    }
    @Synchronized fun auto(c:Context){
        if(!enabled(c))return
        val p=prefs(c);val uri=Uri.parse(p.getString("backup_tree",null)?:throw IllegalStateException("لم يُحدد مجلد النسخ"))
        val password=LocalCrypto.open(LocalCrypto.decode(p.getString("backup_pass","")!!),"sadad-backup-password-v1")
        val contents=encrypted(c,password)
        if(p.getString("backup_mode","folder")=="document"){
            // Keep a verified encrypted recovery copy locally before replacing the selected cloud file.
            val previous=read(c,uri)
            if(previous.isNotEmpty()){
                NativeCore.obj("restore",JSONObject().put("contents",previous).put("password",password))
                val atomic=android.util.AtomicFile(java.io.File(c.filesDir,"previous-cloud-backup.sadad"))
                val stream=atomic.startWrite()
                try{stream.write(previous.toByteArray(Charsets.UTF_8));atomic.finishWrite(stream)}catch(e:Exception){atomic.failWrite(stream);throw e}
            }
            try{write(c,uri,contents)}catch(e:Exception){
                if(previous.isNotEmpty())runCatching{write(c,uri,previous)}
                throw e
            }
            return
        }
        val name="Sadad-"+ZonedDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))+"-"+UUID.randomUUID().toString().take(6)+".sadad"
        val folder=DocumentsContract.buildDocumentUriUsingTree(uri,DocumentsContract.getTreeDocumentId(uri))
        val file=DocumentsContract.createDocument(c.contentResolver,folder,"application/octet-stream",name)?:throw IllegalStateException("مزود الملفات لا يدعم الإنشاء التلقائي")
        try{write(c,file,contents)}catch(e:Exception){runCatching{DocumentsContract.deleteDocument(c.contentResolver,file)};throw e}
        // Each backup is a new version. Never delete older successful backups.
    }
    fun failed(c:Context,e:Exception){prefs(c).edit().putString("backup_status","النسخ لم يكتمل؛ البيانات المحلية محفوظة. "+(e.message?.take(120)?:"تحقق من المجلد")).apply()}
}
class BackupJob:JobService(){
    @Volatile private var stopped=false
    override fun onStartJob(p:JobParameters):Boolean {
        stopped=false;Thread{
            var retry=false
            try{BackupManager.auto(this)}catch(e:Exception){BackupManager.failed(this,e);retry=true}
            if(!stopped)jobFinished(p,retry&&BackupManager.enabled(this))
        }.start();return true
    }
    override fun onStopJob(p:JobParameters):Boolean{stopped=true;return BackupManager.enabled(this)}
}
object Reminders {
    private const val ID=8102
    fun enabled(c:Context)=BackupManager.prefs(c).getBoolean("reminders",true)
    fun schedule(c:Context){
        val am=c.getSystemService(AlarmManager::class.java)
        val pi=PendingIntent.getBroadcast(c,ID,Intent(c,ReminderReceiver::class.java).setAction("jo.hks.sadad.REMIND"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.cancel(pi);if(!enabled(c))return
        var now=ZonedDateTime.now().withHour(9).withMinute(0).withSecond(0).withNano(0)
        if(now.isBefore(ZonedDateTime.now()))now=now.plusDays(1)
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP,now.toInstant().toEpochMilli(),AlarmManager.INTERVAL_DAY,pi)
    }
    fun notifyDue(c:Context){
        if(!enabled(c))return
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)return
        val db=LedgerStore(c)
        try{
            val data=NativeCore.obj("view",JSONObject().put("ledger",db.load()).put("today",LocalDate.now().toString()))
            val count=data.optInt("overdue")+data.optInt("soon");if(count==0)return
            val nm=c.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel("sadad-due","مواعيد سداد",NotificationManager.IMPORTANCE_HIGH))
            val click=PendingIntent.getActivity(c,ID,Intent(c,MainActivity::class.java).putExtra("reminders",true),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            nm.notify(ID,Notification.Builder(c,"sadad-due").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("سداد: التزامات تحتاج متابعة").setContentText("افتح التطبيق لمراجعة الدفعات القادمة والمتأخرة.").setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(click).setAutoCancel(true).build())
        }finally{db.close()}
    }
}
class ReminderReceiver:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        if(i.action==Intent.ACTION_BOOT_COMPLETED){Reminders.schedule(c);BackupManager.schedule(c);return}
        if(i.action!="jo.hks.sadad.REMIND")return
        val pending=goAsync();Thread{try{Reminders.notifyDue(c)}catch(_:Exception){}finally{pending.finish()}}.start()
    }
}
