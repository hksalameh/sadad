# Synthetic, isolated emulator acceptance test; never use a real device.
import os, re, subprocess, time, xml.etree.ElementTree as ET
ADB=os.environ.get("ADB","adb")
def adb(*args): return subprocess.check_output([ADB,*args],text=True,stderr=subprocess.STDOUT).strip()
def snapshot(name=None):
    for tries in range(4):
        try:
            adb("shell","uiautomator","dump","/sdcard/sadad-test.xml")
            xml=adb("shell","cat","/sdcard/sadad-test.xml")
            root=ET.fromstring(xml)
            if name:
                with open(name+".xml","w",encoding="utf-8") as f:f.write(xml)
                with open(name+".png","wb") as f:f.write(subprocess.check_output([ADB,"exec-out","screencap","-p"]))
            return list(root.iter("node"))
        except Exception:
            time.sleep(2)
    raise RuntimeError("UI dump failed")
def center(n):
    x,y,x2,y2=map(int,re.findall(r"\d+",n.attrib["bounds"]))
    return ((x+x2)//2,(y+y2)//2)
def texts(nodes): return [n.attrib.get("text","") for n in nodes if n.attrib.get("text")]
def tap_node(n):
    x,y=center(n);adb("shell","input","tap",str(x),str(y));time.sleep(.8)
def tap(text,scroll=False):
    for _ in range(7 if scroll else 2):
        nodes=snapshot()
        matches=[n for n in nodes if n.attrib.get("text")==text]
        if matches:tap_node(matches[0]);return
        if scroll:adb("shell","input","swipe","540","1870","540","750","450")
        time.sleep(.8)
    print(texts(nodes));raise AssertionError("Control missing: "+text)
def type_field(label, value):
    nodes=snapshot()
    label_nodes=[n for n in nodes if n.attrib.get("text")==label]
    edits=[n for n in nodes if n.attrib.get("class")=="android.widget.EditText"]
    if label_nodes:
        lx,ly=center(label_nodes[0])
        if edits:tap_node(min(edits,key=lambda n:abs(center(n)[1]-ly)))
        else:tap_node(label_nodes[0])
    else:
        print(texts(nodes));raise AssertionError("Field missing: "+label)
    adb("shell","input","text",value)
    adb("shell","input","keyevent","4")
    time.sleep(.7)
def check(part, name):
    n=snapshot(name);print(name,texts(n));assert any(part in t for t in texts(n)),part
check("إجمالي الالتزامات","sadad-dashboard")
tap("إضافة دين")
check("معلومات الدين","sadad-form")
type_field("اسم الالتزام","DemoDebt")
type_field("الجهة أو الشخص","Test")
type_field("المبلغ الأول (د.أ)","100")
tap("دفعة واحدة",scroll=True)
tap("حفظ الدين",scroll=True)
check("الرصيد المتبقي","sadad-debt")
check("100.000","sadad-debt")
tap("تسجيل دفعة",scroll=True)
check("تسجيل دفعة","sadad-payment")
tap("تسجيل")
check("0.000","sadad-paid")
adb("shell","am","force-stop","jo.hks.sadad")
adb("shell","am","start","-W","-n","jo.hks.sadad/.MainActivity")
time.sleep(3)
check("100.000","sadad-reopened")
print("SADAD_ANDROID_DEBT_PAYMENT_PERSISTENCE_OK")

# Verify the flexible account independently from the scheduled-payment regression.
tap("الديون")
tap("إضافة دين")
type_field("اسم الالتزام","FlexibleAccount")
type_field("الجهة أو الشخص","Fixture")
type_field("المبلغ الأول (د.أ)","100")
tap("حفظ الدين",scroll=True)
check("بدون موعد أو قسط إلزامي","sadad-flexible")
for amount,note in [("40","PurchaseA"),("60","PurchaseB")]:
    tap("إضافة مبلغ")
    type_field("المبلغ الجديد (د.أ)",amount)
    type_field("السبب أو تفاصيل المبلغ",note)
    tap("إضافة")
check("200.000","sadad-flexible-added")
for amount in ["37.125","12.875"]:
    tap("تسجيل دفعة")
    type_field("قيمة الدفعة",amount)
    tap("تسجيل")
check("150.000","sadad-flexible-paid")
adb("shell","am","force-stop","jo.hks.sadad")
adb("shell","am","start","-W","-n","jo.hks.sadad/.MainActivity")
time.sleep(3)
n=snapshot("sadad-flexible-reopened")
t=texts(n)
print(t)
assert any("300.000" in a for a in t)
assert sum("150.000" in a for a in t)>=2
print("SADAD_FLEXIBLE_ACCOUNT_PERSISTENCE_OK")
