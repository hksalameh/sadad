use aes_gcm::{aead::{Aead, KeyInit, Payload}, Aes256Gcm, Nonce};
use base64::{engine::general_purpose::STANDARD, Engine as _};
use chrono::{Datelike, Duration, Months, NaiveDate};
use pbkdf2::pbkdf2_hmac;
use rand_core::{OsRng, RngCore};
use serde::{Deserialize, Serialize};
use serde_json::{json, Value};
use sha2::Sha256;
use std::collections::{BTreeMap, HashSet};
use zeroize::Zeroize;

const LIMIT: i64 = 1_000_000_000_000;
const MAX_BYTES: usize = 8 * 1024 * 1024;
const KDF_ROUNDS: u32 = 600_000;
const AAD: &[u8] = b"Sadad encrypted backup v1";
type R<T> = Result<T, String>;

#[derive(Clone, Debug, Serialize, Deserialize, PartialEq, Eq)]
pub struct Payment { pub id: String, pub amount: i64, pub date: String, #[serde(default)] pub method:String, #[serde(default)] pub note:String }
#[derive(Clone, Debug, Serialize, Deserialize, PartialEq, Eq)]
pub struct Advance { pub id:String, pub amount:i64, pub date:String, #[serde(default)] pub note:String }
#[derive(Clone, Debug, Serialize, Deserialize, PartialEq, Eq)]
pub struct Debt { pub id:String, pub name:String, pub creditor:String, pub amount:i64, pub installment:i64, pub frequency:String, pub start:String, pub due:String, #[serde(default)] pub notes:String, #[serde(default)] pub payments:Vec<Payment>, #[serde(default)] pub advances:Vec<Advance> }
#[derive(Clone, Debug, Serialize, Deserialize, PartialEq, Eq)]
pub struct Ledger { pub version:u32, pub debts:Vec<Debt> }
impl Default for Ledger {fn default()->Self{Self{version:1,debts:vec![]}}}
fn err<T>(s:&str)->R<T>{Err(s.to_string())}
fn date(s:&str)->R<NaiveDate>{let d=NaiveDate::parse_from_str(s,"%Y-%m-%d").map_err(|_|"التاريخ غير صحيح".to_string())?;if !(1900..=2200).contains(&d.year()){return err("التاريخ خارج المجال المسموح")};Ok(d)}
fn bounded(s:&str,max:usize)->bool{s.chars().count()<=max&&!s.contains('\0')}
fn valid_id(s:&str)->bool{!s.is_empty()&&s.len()<=80&&s.bytes().all(|x|x.is_ascii_alphanumeric()||x==b'-'||x==b'_')}
fn add(a:i64,b:i64)->R<i64>{a.checked_add(b).ok_or_else(||"المبلغ خارج المجال".to_string())}
impl Debt{
 pub fn paid(&self)->R<i64>{self.payments.iter().try_fold(0i64,|s,p|add(s,p.amount))}
 pub fn total(&self)->R<i64>{self.advances.iter().try_fold(self.amount,|s,a|add(s,a.amount))}
 pub fn remaining(&self)->R<i64>{Ok(self.total()?-self.paid()?)}
 pub fn validate(&self)->R<()>{
  if !valid_id(&self.id)||self.name.trim().is_empty()||!bounded(&self.name,100)||!bounded(&self.creditor,100)||!bounded(&self.notes,2000){return err("تحقق من اسم الدين والبيانات")}
  if self.amount<=0||self.amount>LIMIT{return err("تحقق من المبلغ الأول")}
  if self.frequency=="open"{if self.installment!=0{return err("الحساب المفتوح لا يحتاج أقساطًا")}}else if self.installment<=0||self.installment>self.amount{return err("أدخل قيمة قسط صالحة")}
  if !["weekly","monthly","quarterly","yearly","once","open"].contains(&self.frequency.as_str()){return err("تكرار غير صحيح")}
  if self.frequency=="once"&&self.installment!=self.amount{return err("الدين دفعة واحدة يجب أن يساوي القسط كامل المبلغ")}
  let start=date(&self.start)?;
  if self.frequency!="open"&&date(&self.due)?<start{return err("الاستحقاق قبل تاريخ البدء")}
  if self.frequency!="open"&&!self.advances.is_empty(){return err("الحساب يحوي مبالغ متعددة؛ اختر حسابًا مفتوحًا")}
  if self.advances.len()>10_000{return err("عدد المبالغ المضافة كبير")}
  let mut advance_ids=HashSet::new();
  for a in &self.advances{if !valid_id(&a.id)||!advance_ids.insert(&a.id)||a.amount<=0||a.amount>LIMIT||date(&a.date)?<start||!bounded(&a.note,1000){return err("بيانات المبلغ المضاف غير صحيحة")}}
  if self.total()?>LIMIT{return err("إجمالي الحساب كبير")}
  if self.payments.len()>10_000{return err("عدد الدفعات كبير")}
  let mut ids=HashSet::new();
  for p in &self.payments{
   if !valid_id(&p.id)||!ids.insert(&p.id)||p.amount<=0||p.amount>LIMIT||date(&p.date)?<date(&self.start)?||!bounded(&p.method,80)||!bounded(&p.note,1000){return err("بيانات دفعة غير صحيحة")}
  }
  if self.frequency!="open"&&self.due_at((self.amount-1)/self.installment)?.year()>2200{return err("خطة السداد تتجاوز المجال الزمني المسموح")}
  if self.paid()?>self.total()?{return err("مجموع الدفعات يتجاوز إجمالي الدين")}
  Ok(())
 }
 pub fn due_at(&self,index:i64)->R<NaiveDate>{
  if index<0||index>1_000_000{return err("موعد خارج المجال")}
  let first=date(&self.due)?;
  let value=match self.frequency.as_str(){
   "weekly"=>first.checked_add_signed(Duration::days(7*index)),
   "monthly"=>first.checked_add_months(Months::new(index as u32)),
   "quarterly"=>first.checked_add_months(Months::new((index*3) as u32)),
   "yearly"=>first.checked_add_months(Months::new((index*12) as u32)),
   "once"=>if index==0{Some(first)}else{None},
   _=>None
  };value.ok_or_else(||"تاريخ الاستحقاق خارج المجال".to_string())
 }
 pub fn due_rows(&self,today:NaiveDate,limit:usize)->R<Vec<Value>>{
  let paid=self.paid()?;let remaining=self.total()?-paid;
  if remaining==0||self.frequency=="open"{return Ok(vec![])}
  let done=paid/self.installment;let mut rows=vec![];let mut left=remaining;
  let mut offset=done;
  while left>0&&rows.len()<limit {
   let expected=if offset==done{self.installment-(paid%self.installment)}else{self.installment};
   let amount=left.min(expected);let due=self.due_at(offset)?;let days=(due-today).num_days();
   rows.push(json!({"debt_id":self.id,"name":self.name,"creditor":self.creditor,"amount":amount,"due":due.to_string(),"days":days,"index":offset+1,"state":if days<0{"overdue"}else if days<=3{"soon"}else{"scheduled"}}));
   left-=amount;offset+=1;
  }Ok(rows)
 }
 pub fn view(&self,today:NaiveDate)->R<Value>{
  let paid=self.paid()?;let total=self.total()?;let remain=total-paid;
  let mut v=serde_json::to_value(self).map_err(|e|e.to_string())?;
  v["principal"]=json!(self.amount);v["amount"]=json!(total);v["paid"]=json!(paid);v["remaining"]=json!(remain);v["progress"]=json!((paid as f64)/(total as f64));
  v["installments_total"]=json!(if self.frequency=="open"{0}else{(self.amount+self.installment-1)/self.installment});
  v["installments_paid"]=json!(if self.frequency=="open"{0}else if remain==0{(self.amount+self.installment-1)/self.installment}else{paid/self.installment});
  v["upcoming"]=json!(self.due_rows(today,3)?);
  Ok(v)
 }
}
impl Ledger{
 pub fn validate(&self)->R<()>{
  if self.version!=1||self.debts.len()>1000{return err("ملف بيانات غير مدعوم")}
  let mut ids=HashSet::new();let mut total=0;
  for d in &self.debts{if !ids.insert(&d.id){return err("معرّف دين مكرر")};d.validate()?;total=add(total,d.total()?)?;if total>LIMIT*1000{return err("إجمالي غير صالح")}}
  Ok(())
 }
 pub fn view(&self,today:NaiveDate)->R<Value>{
  self.validate()?;let(mut total,mut paid)=(0,0);let mut views=vec![];let mut due=vec![];let mut history=vec![];let mut monthly=BTreeMap::<String,i64>::new();
  for d in &self.debts{total=add(total,d.total()?)?;paid=add(paid,d.paid()?)?;views.push(d.view(today)?);due.extend(d.due_rows(today,3)?);
   for p in &d.payments{let month=&p.date[..7];let n=monthly.entry(month.to_string()).or_default();*n=add(*n,p.amount)?;history.push(json!({"id":p.id,"debt_id":d.id,"name":d.name,"amount":p.amount,"date":p.date,"method":p.method,"note":p.note}));}}
  due.sort_by_key(|v|v["due"].as_str().unwrap_or("").to_owned());history.sort_by(|a,b|b["date"].as_str().cmp(&a["date"].as_str()));
  let overdue=due.iter().filter(|x|x["state"]=="overdue").count();let soon=due.iter().filter(|x|x["state"]=="soon").count();let completed=self.debts.iter().filter(|d|d.remaining()==Ok(0)).count();
  let mut months=vec![];let month0=today.with_day(1).unwrap();
  for i in (0..12).rev(){if let Some(day)=month0.checked_sub_months(Months::new(i)){let name=day.format("%Y-%m").to_string();months.push(json!({"month":name,"paid":monthly.get(&name).copied().unwrap_or(0)}));}}
  Ok(json!({"total":total,"paid":paid,"remaining":total-paid,"progress":if total==0{0.0}else{paid as f64/total as f64},"completed":completed,"active":self.debts.len()-completed,"debts":views,"upcoming":due,"history":history,"months":months,"overdue":overdue,"soon":soon}))
 }
}
pub fn parse_amount(raw:&str)->R<i64>{
 let s=raw.trim().chars().map(|c|match c{'٠'..='٩'=>char::from_u32('0' as u32+c as u32-'٠' as u32).unwrap(),'۰'..='۹'=>char::from_u32('0' as u32+c as u32-'۰' as u32).unwrap(),'٫'=>'.',x=>x}).collect::<String>();
 if s.is_empty()||s.len()>20{return err("أدخل مبلغًا صالحًا")}
 let mut parts=s.split('.');let whole=parts.next().unwrap_or("");let frac=parts.next().unwrap_or("");
 if parts.next().is_some()||whole.is_empty()||!whole.bytes().all(|b|b.is_ascii_digit())||frac.len()>3||!frac.bytes().all(|b|b.is_ascii_digit()){return err("أدخل مبلغًا موجبًا بحد أقصى 3 منازل عشرية")}
 let w=whole.parse::<i64>().map_err(|_|"المبلغ غير صحيح".to_string())?;
 let f=if frac.is_empty(){0}else{frac.parse::<i64>().map_err(|_|"المبلغ غير صحيح".to_string())?*10_i64.pow((3-frac.len()) as u32)};
 let v=w.checked_mul(1000).and_then(|x|x.checked_add(f)).ok_or_else(||"المبلغ كبير".to_string())?;
 if v<=0||v>LIMIT{return err("المبلغ خارج المجال")};Ok(v)
}
fn read_ledger(v:&Value)->R<Ledger>{let l:Ledger=serde_json::from_value(v.clone()).map_err(|_|"بيانات غير صالحة".to_string())?;l.validate()?;Ok(l)}
fn field<'a>(v:&'a Value,k:&str)->R<&'a str>{v[k].as_str().ok_or_else(||format!("حقل ناقص: {}",k))}
#[derive(Serialize,Deserialize)]struct Envelope{format:String,version:u32,iterations:u32,salt:String,nonce:String,ciphertext:String}
fn key(pass:&str,salt:&[u8])->R<[u8;32]>{if pass.chars().count()<12||pass.len()>1024{return err("كلمة مرور النسخة لا تقل عن 12 حرفًا")};let mut k=[0u8;32];pbkdf2_hmac::<Sha256>(pass.as_bytes(),salt,KDF_ROUNDS,&mut k);Ok(k)}
pub fn backup(l:&Ledger,pass:&str)->R<String>{l.validate()?;let bytes=serde_json::to_vec(l).map_err(|e|e.to_string())?;if bytes.len()>MAX_BYTES{return err("النسخة كبيرة")};let mut salt=[0u8;16];let mut nonce=[0u8;12];OsRng.try_fill_bytes(&mut salt).map_err(|_|"تعذر توليد مفتاح آمن".to_string())?;OsRng.try_fill_bytes(&mut nonce).map_err(|_|"تعذر توليد مفتاح آمن".to_string())?;
 let mut k=key(pass,&salt)?;let cipher=Aes256Gcm::new_from_slice(&k).map_err(|_|"تعذر التشفير".to_string())?;k.zeroize();let encrypted=cipher.encrypt(Nonce::from_slice(&nonce),Payload{msg:&bytes,aad:AAD}).map_err(|_|"تعذر التشفير".to_string())?;
 serde_json::to_string(&Envelope{format:"sadad-backup".into(),version:1,iterations:KDF_ROUNDS,salt:STANDARD.encode(salt),nonce:STANDARD.encode(nonce),ciphertext:STANDARD.encode(encrypted)}).map_err(|e|e.to_string())
}
pub fn restore(contents:&str,pass:&str)->R<Ledger>{
 if contents.len()>MAX_BYTES*2{return err("النسخة كبيرة")}
 let e:Envelope=serde_json::from_str(contents).map_err(|_|"الملف ليس نسخة سداد صالحة".to_string())?;
 if e.format!="sadad-backup"||e.version!=1||e.iterations!=KDF_ROUNDS{return err("إصدار نسخة غير مدعوم")}
 let salt=STANDARD.decode(e.salt).map_err(|_|"ملف غير صالح".to_string())?;let nonce=STANDARD.decode(e.nonce).map_err(|_|"ملف غير صالح".to_string())?;let ct=STANDARD.decode(e.ciphertext).map_err(|_|"ملف غير صالح".to_string())?;
 if salt.len()!=16||nonce.len()!=12||ct.len()>MAX_BYTES+16{return err("ملف غير صالح")}
 let mut k=key(pass,&salt)?;let cipher=Aes256Gcm::new_from_slice(&k).map_err(|_|"تعذر التحقق".to_string())?;k.zeroize();let mut bytes=cipher.decrypt(Nonce::from_slice(&nonce),Payload{msg:&ct,aad:AAD}).map_err(|_|"كلمة المرور خطأ أو النسخة تالفة".to_string())?;
 let result=serde_json::from_slice::<Ledger>(&bytes).map_err(|_|"بيانات نسخة غير صالحة".to_string());bytes.zeroize();let l=result?;l.validate()?;Ok(l)
}
pub fn execute(action:&str,v:Value)->R<Value>{
 match action{
  "empty"=>Ok(json!(Ledger::default())),
  "parse_amount"=>Ok(json!(parse_amount(field(&v,"text")?)?)),
  "view"=>read_ledger(&v["ledger"])?.view(date(field(&v,"today")?)?),
  "validate"=>Ok(json!(read_ledger(&v["ledger"])?)),
  "backup"=>Ok(json!(backup(&read_ledger(&v["ledger"])?,field(&v,"password")?)?)),
  "restore"=>Ok(json!(restore(field(&v,"contents")?,field(&v,"password")?)?)),
  "add_debt"|"edit_debt"|"add_payment"|"delete_payment"|"add_advance"|"delete_advance"|"delete_debt"=>{
   let mut l=read_ledger(&v["ledger"])?;
   match action{
    "add_debt"=>{let d:Debt=serde_json::from_value(v["debt"].clone()).map_err(|_|"بيانات الدين ناقصة".to_string())?;if !d.payments.is_empty()||!d.advances.is_empty(){return err("أضف الحركات بعد إنشاء الدين")};l.debts.push(d)},
    "edit_debt"=>{let mut d:Debt=serde_json::from_value(v["debt"].clone()).map_err(|_|"بيانات الدين ناقصة".to_string())?;let old=l.debts.iter_mut().find(|x|x.id==d.id).ok_or("الدين غير موجود")?;d.payments=old.payments.clone();d.advances=old.advances.clone();*old=d;},
    "add_payment"=>{let d=l.debts.iter_mut().find(|x|Some(x.id.as_str())==v["debt_id"].as_str()).ok_or("الدين غير موجود")?;let p:Payment=serde_json::from_value(v["payment"].clone()).map_err(|_|"بيانات الدفعة ناقصة".to_string())?;if date(&p.date)?>date(field(&v,"today")?)?{return err("لا تسجل دفعة بتاريخ مستقبلي")};d.payments.push(p)},
    "add_advance"=>{let d=l.debts.iter_mut().find(|x|Some(x.id.as_str())==v["debt_id"].as_str()).ok_or("الدين غير موجود")?;if d.frequency!="open"{return err("حوّل خطة السداد إلى حساب مفتوح أولًا")};let a:Advance=serde_json::from_value(v["advance"].clone()).map_err(|_|"بيانات المبلغ ناقصة".to_string())?;if date(&a.date)?>date(field(&v,"today")?)?{return err("لا تسجل مبلغًا بتاريخ مستقبلي")};d.advances.push(a)},
    "delete_advance"=>{let d=l.debts.iter_mut().find(|x|Some(x.id.as_str())==v["debt_id"].as_str()).ok_or("الدين غير موجود")?;let old=d.advances.len();d.advances.retain(|x|Some(x.id.as_str())!=v["advance_id"].as_str());if d.advances.len()==old{return err("المبلغ غير موجود")}},
    "delete_payment"=>{let d=l.debts.iter_mut().find(|x|Some(x.id.as_str())==v["debt_id"].as_str()).ok_or("الدين غير موجود")?;let old=d.payments.len();d.payments.retain(|x|Some(x.id.as_str())!=v["payment_id"].as_str());if d.payments.len()==old{return err("الدفعة غير موجودة")}},
    "delete_debt"=>{let old=l.debts.len();l.debts.retain(|x|Some(x.id.as_str())!=v["debt_id"].as_str());if l.debts.len()==old{return err("الدين غير موجود")}},_=>unreachable!()
   }l.validate()?;Ok(json!(l))
  },_=>err("عملية غير معروفة")
 }
}
pub fn dispatch(action:&str,input:&str)->String{
 let res=if input.len()>MAX_BYTES*3{err("الطلب كبير")}else{serde_json::from_str(input).map_err(|_|"طلب غير صالح".to_string()).and_then(|v|execute(action,v))};
 match res{Ok(v)=>json!({"ok":true,"data":v}).to_string(),Err(e)=>json!({"ok":false,"error":e}).to_string()}
}
#[cfg(target_os="android")]
#[no_mangle]
pub extern "system" fn Java_jo_hks_sadad_NativeCore_call(mut env:jni::JNIEnv,_class:jni::objects::JClass,action:jni::objects::JString,input:jni::objects::JString)->jni::sys::jstring{
 let res=std::panic::catch_unwind(std::panic::AssertUnwindSafe(||{
  let a:String=env.get_string(&action).map(|x|x.into()).unwrap_or_default();let i:String=env.get_string(&input).map(|x|x.into()).unwrap_or_default();dispatch(&a,&i)
 })).unwrap_or_else(|_|"{\"ok\":false,\"error\":\"تعذر معالجة الطلب\"}".into());
 env.new_string(res).map(|x|x.into_raw()).unwrap_or(std::ptr::null_mut())
}
#[cfg(test)]
mod tests{
 use super::*;
 fn example()->Debt{Debt{id:"d1".into(),name:"Test debt".into(),creditor:"Test".into(),amount:100001,installment:25000,frequency:"monthly".into(),start:"2026-01-01".into(),due:"2026-01-31".into(),notes:"".into(),payments:vec![],advances:vec![]}}
 #[test]fn flexible_account_multiple_transactions(){
  let mut d=example();d.amount=100_000;d.installment=0;d.frequency="open".into();d.due="".into();
  let l=Ledger{version:1,debts:vec![d]};
  let a=json!({"id":"a1","amount":40_000,"date":"2026-01-10","note":"Purchase A"});
  let b=json!({"id":"a2","amount":60_000,"date":"2026-01-12","note":"Purchase B"});
  let l=execute("add_advance",json!({"ledger":l,"debt_id":"d1","advance":a,"today":"2026-01-20"})).unwrap();
  let l=execute("add_advance",json!({"ledger":l,"debt_id":"d1","advance":b,"today":"2026-01-20"})).unwrap();
  let l=execute("add_payment",json!({"ledger":l,"debt_id":"d1","payment":{"id":"p1","amount":37_125,"date":"2026-01-11"},"today":"2026-01-20"})).unwrap();
  let l=execute("add_payment",json!({"ledger":l,"debt_id":"d1","payment":{"id":"p2","amount":12_875,"date":"2026-01-20"},"today":"2026-01-20"})).unwrap();
  let o=read_ledger(&l).unwrap();let v=o.view(date("2026-01-20").unwrap()).unwrap();
  assert_eq!(v["total"],200_000);assert_eq!(v["paid"],50_000);assert_eq!(v["remaining"],150_000);assert_eq!(v["debts"][0]["principal"],100_000);
  assert_eq!(v["upcoming"],json!([]));assert_eq!(v["debts"][0]["advances"].as_array().unwrap().len(),2);
  let encrypted=backup(&o,"synthetic-passphrase").unwrap();assert_eq!(restore(&encrypted,"synthetic-passphrase").unwrap(),o);
  let mut legacy=json!(example());legacy.as_object_mut().unwrap().remove("advances");assert!(read_ledger(&json!({"version":1,"debts":[legacy]})).is_ok());
 }
 #[test]fn exact_fils(){assert_eq!(parse_amount("١٢٫٣٤٥"),Ok(12345));assert!(parse_amount("0.0001").is_err());assert!(parse_amount("-1").is_err());assert!(parse_amount("NaN").is_err());}
 #[test]fn calendar_and_partial(){let mut d=example();d.payments.push(Payment{id:"p".into(),amount:30000,date:"2026-01-06".into(),method:"".into(),note:"".into()});d.validate().unwrap();assert_eq!(d.remaining(),Ok(70001));let r=d.due_rows(date("2026-02-01").unwrap(),3).unwrap();assert_eq!(r[0]["due"],"2026-02-28");assert_eq!(r[0]["amount"],20000);assert_eq!(r[1]["due"],"2026-03-31");}
 #[test]fn overpayment_rejected(){let mut d=example();d.payments.push(Payment{id:"p".into(),amount:100002,date:"2026-01-06".into(),method:"".into(),note:"".into()});assert!(d.validate().is_err());}
 #[test]fn final_partial(){let mut d=example();d.payments.push(Payment{id:"p".into(),amount:100000,date:"2026-01-06".into(),method:"".into(),note:"".into()});let r=d.due_rows(date("2026-06-01").unwrap(),3).unwrap();assert_eq!(r[0]["amount"],1);assert_eq!(r.len(),1)}
 #[test]fn zero_and_summary(){let l=Ledger{version:1,debts:vec![example()]};let v=l.view(date("2026-02-02").unwrap()).unwrap();assert_eq!(v["total"],100001);assert_eq!(v["paid"],0);assert_eq!(v["overdue"],1);}
 #[test]fn portable_backup(){let l=Ledger{version:1,debts:vec![example()]};let data=backup(&l,"sufficient-passphrase").unwrap();assert!(!data.contains("Test debt"));assert_eq!(restore(&data,"sufficient-passphrase").unwrap(),l);assert!(restore(&data,"wrong-passphrase").is_err());let mut v:Value=serde_json::from_str(&data).unwrap();v["ciphertext"]=json!("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA");assert!(restore(&v.to_string(),"sufficient-passphrase").is_err());}
}
