package jo.hks.sadad
import org.json.JSONObject

object NativeCore {
    init { System.loadLibrary("sadad_core") }
    @JvmStatic external fun call(action:String, input:String):String
    fun run(action:String, input:JSONObject=JSONObject()):Any {
        val response=JSONObject(call(action,input.toString()))
        if(!response.optBoolean("ok")) throw IllegalArgumentException(response.optString("error","تعذرت العملية"))
        return response.get("data")
    }
    fun obj(action:String,input:JSONObject=JSONObject())=run(action,input) as JSONObject
    fun amount(text:String)=(run("parse_amount",JSONObject().put("text",text)) as Number).toLong()
}
