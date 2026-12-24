package jo.hks.sadad

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class Sealed(val nonce:ByteArray,val body:ByteArray)
object LocalCrypto {
    private const val ALIAS="sadad.local.aes.v1"
    @Synchronized private fun key(create:Boolean):SecretKey {
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (ks.getKey(ALIAS,null) as? SecretKey)?.let{return it}
        if(!create)throw IllegalStateException("مفتاح البيانات غير متاح؛ استعد النسخة المشفرة")
        val kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore")
        kg.init(KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return kg.generateKey()
    }
    fun seal(text:String,aad:String):Sealed {
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE,key(true));c.updateAAD(aad.toByteArray(Charsets.UTF_8))
        val bytes=text.toByteArray(Charsets.UTF_8)
        try{return Sealed(c.iv,c.doFinal(bytes))}finally{bytes.fill(0)}
    }
    fun open(sealed:Sealed,aad:String):String {
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE,key(false),GCMParameterSpec(128,sealed.nonce));c.updateAAD(aad.toByteArray(Charsets.UTF_8))
        val bytes=c.doFinal(sealed.body)
        try{return bytes.toString(Charsets.UTF_8)}finally{bytes.fill(0)}
    }
    fun encode(s:Sealed):String=Base64.encodeToString(s.nonce,Base64.NO_WRAP)+":"+Base64.encodeToString(s.body,Base64.NO_WRAP)
    fun decode(s:String):Sealed{val p=s.split(':');require(p.size==2);return Sealed(Base64.decode(p[0],Base64.NO_WRAP),Base64.decode(p[1],Base64.NO_WRAP))}
}
class LedgerStore(c:Context):SQLiteOpenHelper(c.applicationContext,"sadad-encrypted.db",null,1){
    override fun onCreate(db:SQLiteDatabase){db.execSQL("CREATE TABLE vault (id INTEGER PRIMARY KEY, nonce BLOB NOT NULL, body BLOB NOT NULL)")}
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int){throw IllegalStateException("ترقية قاعدة غير مدعومة")}
    private fun read(db:SQLiteDatabase,id:Int):Sealed?=db.rawQuery("SELECT nonce,body FROM vault WHERE id=?",arrayOf(id.toString())).use{if(it.moveToFirst())Sealed(it.getBlob(0),it.getBlob(1))else null}
    private fun write(db:SQLiteDatabase,id:Int,s:Sealed){val v=ContentValues();v.put("id",id);v.put("nonce",s.nonce);v.put("body",s.body);db.insertWithOnConflict("vault",null,v,SQLiteDatabase.CONFLICT_REPLACE).also{check(it>=0)}}
    @Synchronized fun load():JSONObject {
        val s=read(readableDatabase,1)?:return NativeCore.obj("empty")
        return NativeCore.obj("validate",JSONObject().put("ledger",JSONObject(LocalCrypto.open(s,"sadad-ledger-v1"))))
    }
    @Synchronized fun save(ledger:JSONObject){
        val valid=NativeCore.obj("validate",JSONObject().put("ledger",ledger))
        val s=LocalCrypto.seal(valid.toString(),"sadad-ledger-v1")
        val db=writableDatabase;db.beginTransaction()
        try{write(db,1,s);db.setTransactionSuccessful()}finally{db.endTransaction()}
    }
    @Synchronized fun replaceFromBackup(ledger:JSONObject){
        val valid=NativeCore.obj("validate",JSONObject().put("ledger",ledger))
        val s=LocalCrypto.seal(valid.toString(),"sadad-ledger-v1")
        val db=writableDatabase;db.beginTransaction()
        try{read(db,1)?.let{write(db,2,it)};write(db,1,s);db.setTransactionSuccessful()}finally{db.endTransaction()}
    }
    @Synchronized fun hasUndo():Boolean=read(readableDatabase,2)!=null
    @Synchronized fun undoRestore():JSONObject{
        val db=writableDatabase;db.beginTransaction()
        try{
            val before=read(db,2)?:throw IllegalStateException("لا توجد نسخة محلية سابقة")
            val ledger=NativeCore.obj("validate",JSONObject().put("ledger",JSONObject(LocalCrypto.open(before,"sadad-ledger-v1"))))
            val now=read(db,1);write(db,1,before);if(now!=null)write(db,2,now)else db.delete("vault","id=2",null)
            db.setTransactionSuccessful();return ledger
        }finally{db.endTransaction()}
    }
}
