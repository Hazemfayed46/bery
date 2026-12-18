<?php
error_reporting(E_ALL); ini_set('display_errors','0'); date_default_timezone_set('Africa/Cairo');
header('Cache-Control: no-store, no-cache, must-revalidate');
$DB_PATH=__DIR__.'/data/arqoven.db'; $UPLOAD_DIR=__DIR__.'/data/uploads/'; $PAGE=20;
$MAX_IMAGE=5*1024*1024; $MAX_GIF=1.5*1024*1024; $MAX_VIDEO=10*1024*1024; $MAX_AUDIO=2*1024*1024;
$THIRTY_DAYS=30*24*60*60*1000;
if(!is_dir($UPLOAD_DIR)) @mkdir($UPLOAD_DIR,0775,true);
const REGIONS=['ARAB'=>['SA','AE','EG','IQ','JO','KW','QA','BH','OM','YE','SY','LB','PS','SD','LY','TN','DZ','MA','MR','SO','DJ','KM'],'EU'=>['DE','FR','ES','IT','NL','BE','AT','PT','GR','IE','PL','SE','DK','FI','CZ','RO','HU','BG','HR'],'NORDIC'=>['SE','NO','DK','FI','IS'],'LATAM'=>['MX','BR','AR','CO','CL','PE','VE','EC','UY','PY','BO','CR','PA','DO','GT']];
function get_region($c){ if(!$c) return null; foreach(REGIONS as $k=>$v) if(in_array($c,$v)) return $k; return null; }
function db(){
 global $DB_PATH; static $pdo=null; if($pdo) return $pdo;
 $dir=dirname($DB_PATH); if(!is_dir($dir)) @mkdir($dir,0775,true);
 $pdo=new PDO('sqlite:'.$DB_PATH);
 $pdo->setAttribute(PDO::ATTR_ERRMODE,PDO::ERRMODE_EXCEPTION);
 $pdo->setAttribute(PDO::ATTR_DEFAULT_FETCH_MODE,PDO::FETCH_ASSOC);
 $pdo->exec('PRAGMA journal_mode=WAL');
 $pdo->exec("CREATE TABLE IF NOT EXISTS posts(id TEXT PRIMARY KEY,parent_id TEXT NULL,reply_to_id TEXT NULL,device_id TEXT,name TEXT NOT NULL,avatar TEXT,country TEXT,subject TEXT,content TEXT,media_json TEXT,quoted_json TEXT,layout TEXT,size TEXT,reactions INTEGER DEFAULT 0,reacted_me INTEGER DEFAULT 0,created_at INTEGER NOT NULL);
 CREATE INDEX IF NOT EXISTS idx_p ON posts(parent_id); CREATE INDEX IF NOT EXISTS idx_T ON posts(created_at DESC);
 CREATE TABLE IF NOT EXISTS subscribers(user_name TEXT PRIMARY KEY,created_at INTEGER NOT NULL);
 CREATE TABLE IF NOT EXISTS users(device_id TEXT PRIMARY KEY,name TEXT UNIQUE NOT NULL,avatar TEXT,last_name_change INTEGER DEFAULT 0,created_at INTEGER NOT NULL);
 CREATE TABLE IF NOT EXISTS name_changes(id INTEGER PRIMARY KEY AUTOINCREMENT,device_id TEXT NOT NULL,old_name TEXT NOT NULL,new_name TEXT NOT NULL,changed_at INTEGER NOT NULL);
 CREATE INDEX IF NOT EXISTS idx_nc_dev ON name_changes(device_id,changed_at DESC);
 CREATE TABLE IF NOT EXISTS notifications(id TEXT PRIMARY KEY,user_name TEXT NOT NULL,type TEXT NOT NULL,post_id TEXT NOT NULL,reply_id TEXT,from_name TEXT,content TEXT,read INTEGER DEFAULT 0,created_at INTEGER NOT NULL);");
 $pdo->exec("CREATE INDEX IF NOT EXISTS idx_notif_user ON notifications(user_name,read,created_at DESC)");
 $cols=$pdo->query("PRAGMA table_info(posts)")->fetchAll(PDO::FETCH_COLUMN,1);
 if(!in_array('device_id',$cols)){ try{$pdo->exec("ALTER TABLE posts ADD COLUMN device_id TEXT");}catch(Throwable $e){} }
 if(!in_array('reply_to_id',$cols)){ try{$pdo->exec("ALTER TABLE posts ADD COLUMN reply_to_id TEXT");}catch(Throwable $e){} }
 return $pdo;
}
function json_out($d,$c=200){ http_response_code($c); header('Content-Type: application/json; charset=utf-8'); echo json_encode($d,JSON_UNESCAPED_UNICODE|JSON_UNESCAPED_SLASHES); exit; }
function uid(){ return bin2hex(random_bytes(16)); }
function now_ms(){ return (int)(microtime(true)*1000); }
function post_arr($r){
 global $THIRTY_DAYS;
 $p=['id'=>$r['id'],'parent_id'=>$r['parent_id'],'reply_to_id'=>$r['reply_to_id']??null,'device_id'=>$r['device_id']??null,'name'=>$r['name'],'avatar'=>$r['avatar'],'country'=>$r['country'],'subject'=>$r['subject'],'content'=>$r['content'],'media'=>$r['media_json']?json_decode($r['media_json'],true):[],'quoted'=>$r['quoted_json']?json_decode($r['quoted_json'],true):null,'layout'=>$r['layout'],'size'=>$r['size'],'reactions'=>(int)$r['reactions'],'reacted_me'=>(bool)$r['reacted_me'],'time'=>(int)$r['created_at']];
 if(!empty($r['device_id'])){
  $pdo=db();
  $s=$pdo->prepare("SELECT old_name FROM name_changes WHERE device_id=:d AND changed_at > :cut ORDER BY changed_at DESC LIMIT 1");
  $s->execute([':d'=>$r['device_id'],':cut'=>now_ms()-$THIRTY_DAYS]);
  $nc=$s->fetchColumn();
  if($nc && $nc!==$r['name']) $p['renamed_from']=$nc;
 }
 return $p;
}
function compute_score($row,$subs,$myCountry,$myRegion){
 $age=(now_ms()-$row['created_at'])/3600000.0; $recency=-$age*1.2;
 $interactions=($row['reactions']??0)+($row['replies_count']??0)*4;
 $subBoost=in_array($row['name'],$subs)?50:0; $geoBoost=0;
 if($myCountry&&$row['country']){ if($row['country']===$myCountry) $geoBoost=40; elseif($myRegion&&get_region($row['country'])===$myRegion) $geoBoost=12; }
 $rand=mt_rand(0,3000)/100.0;
 return $recency+$interactions*3+$subBoost+$geoBoost+$rand;
}
function rank_score($r,$q){
 $fields=[$r['content']??'',$r['subject']??'',$r['name']??'']; $best=999; $q=mb_strtolower($q);
 foreach($fields as $t){ if($t===''||$t===null) continue; $t=mb_substr($t,0,300); if(mb_stripos($t,$q)!==false) return 0; foreach(preg_split('/\s+/u',$t,-1,PREG_SPLIT_NO_EMPTY) as $w){ $w=mb_substr($w,0,30); $d=levenshtein($q,mb_strtolower($w)); if($d<$best) $best=$d; } }
 return $best;
}
function save_upload($tmp,$origName,$mime){
 global $UPLOAD_DIR;
 $id=bin2hex(random_bytes(12));
 $isGif=($mime==='image/gif'); $isImage=(strpos($mime,'image/')===0); $isVideo=(strpos($mime,'video/')===0); $isAudio=(strpos($mime,'audio/')===0);
 $ext=$isGif?'gif':($isImage?'jpg':($isVideo?'mp4':'webm'));
 $path=$UPLOAD_DIR.$id.'.'.$ext; $w=0; $h=0;
 if($isImage&&!$isGif&&function_exists('imagecreatefromstring')){
  $data=@file_get_contents($tmp); $src=$data?@imagecreatefromstring($data):null;
  if($src){
   $w=imagesx($src); $h=imagesy($src); $maxW=1200;
   if($w>$maxW||$h>$maxW){ $ratio=min($maxW/$w,$maxW/$h); $nw=(int)($w*$ratio); $nh=(int)($h*$ratio); $dst=imagecreatetruecolor($nw,$nh); imagecopyresampled($dst,$src,0,0,0,0,$nw,$nh,$w,$h); imagejpeg($dst,$path,82); imagedestroy($dst); imagedestroy($src); $w=$nw; $h=$nh; }
   else { imagejpeg($src,$path,82); imagedestroy($src); }
   return ['id'=>$id,'src'=>'?action=file&f='.$id.'.'.$ext,'width'=>$w,'height'=>$h];
  }
 }
 if(!move_uploaded_file($tmp,$path)) return null;
 if($isImage){ $info=@getimagesize($path); if($info){$w=$info[0];$h=$info[1];} }
 return ['id'=>$id,'src'=>'?action=file&f='.$id.'.'.$ext,'width'=>$w,'height'=>$h];
}
$action=$_GET['action']??$_POST['action']??'';
if($action!==''){
 try{
 if($action==='file'){
  $f=basename($_GET['f']??''); $path=$UPLOAD_DIR.$f;
  if(!file_exists($path)){ http_response_code(404); exit; }
  $mime=mime_content_type($path)?:'application/octet-stream';
  header('Content-Type: '.$mime); header('Cache-Control: public, max-age=31536000, immutable'); header('Content-Length: '.filesize($path));
  readfile($path); exit;
 }
 if($action==='upload'){
  if(empty($_FILES['files'])) json_out(['error'=>'لا ملفات'],400);
  $out=[];
  foreach($_FILES['files']['tmp_name'] as $i=>$tmp){
   if($_FILES['files']['error'][$i]!==UPLOAD_ERR_OK) continue;
   $sz=$_FILES['files']['size'][$i]; $nm=$_FILES['files']['name'][$i];
   $mime=@mime_content_type($tmp)?:'application/octet-stream';
   if(strpos($mime,'image/')===0){ if($mime==='image/gif'&&$sz>$MAX_GIF){$out[]=['error'=>'GIF كبير'];continue;} if($mime!=='image/gif'&&$sz>$MAX_IMAGE){$out[]=['error'=>'صورة كبيرة'];continue;} }
   elseif(strpos($mime,'video/')===0){ if($sz>$MAX_VIDEO){$out[]=['error'=>'فيديو كبير (>10MB)'];continue;} }
   elseif(strpos($mime,'audio/')===0){ if($sz>$MAX_AUDIO){$out[]=['error'=>'صوت كبير'];continue;} }
   else{ $out[]=['error'=>'نوع غير مدعوم'];continue; }
   $r=save_upload($tmp,$nm,$mime);
   if(!$r){ $out[]=['error'=>'فشل الحفظ'];continue; }
   $type=strpos($mime,'image/')===0?'image':(strpos($mime,'video/')===0?'video':'audio');
   $r['type']=$type; $r['name']=$nm; $out[]=$r;
  }
  json_out(['ok'=>true,'files'=>$out]);
 }
 if($action==='top_users'){
  $pdo=db();
  $s=$pdo->query("SELECT name,SUM(reactions) as total FROM posts WHERE parent_id IS NULL GROUP BY name HAVING total>0 ORDER BY total DESC LIMIT 3");
  $out=[];
  foreach($s->fetchAll() as $r) $out[]=['name'=>$r['name'],'likes'=>(int)$r['total']];
  json_out(['ok'=>true,'users'=>$out]);
 }
 if($action==='name_status'){
  $did=trim($_GET['device_id']??''); 
  if(!$did) json_out(['error'=>'device_id مطلوب'],422);
  $pdo=db();
  $s=$pdo->prepare("SELECT name,last_name_change FROM users WHERE device_id=:d"); 
  $s->execute([':d'=>$did]);
  $u=$s->fetch();
  if(!$u){ 
   json_out(['ok'=>true,'can_change'=>true,'days_left'=>0,'current_name'=>null]); 
  }
  $last=(int)$u['last_name_change']; 
  $elapsed=now_ms()-$last;
  $canChange=($last===0)||($elapsed>=$THIRTY_DAYS);
  $daysLeft=$canChange?0:(int)ceil(($THIRTY_DAYS-$elapsed)/86400000);
  json_out(['ok'=>true,'can_change'=>$canChange,'days_left'=>$daysLeft,'current_name'=>$u['name']]);
 }
 if($action==='change_name'){
  $in=json_decode(file_get_contents('php://input'),true)?:$_POST;
  $did=trim($in['device_id']??''); $nn=trim($in['new_name']??'');
  if(!$did||!$nn) json_out(['error'=>'بيانات ناقصة'],422);
  if(mb_strlen($nn)<2||mb_strlen($nn)>30) json_out(['error'=>'الاسم غير صالح (2-30 حرف)'],422);
  $pdo=db();
  $s=$pdo->prepare("SELECT name,last_name_change FROM users WHERE device_id=:d"); 
  $s->execute([':d'=>$did]);
  $u=$s->fetch();
  $old=$u['name']??null;
  if($old && $old===$nn) json_out(['ok'=>true,'new_name'=>$nn,'no_change'=>true]);
  if($u){
   $last=(int)$u['last_name_change'];
   if($last && (now_ms()-$last)<$THIRTY_DAYS){
    $left=(int)ceil(($THIRTY_DAYS-(now_ms()-$last))/86400000);
    json_out(['error'=>"لا يمكن التغيير قبل $left يوم"],429);
   }
  }
  $s=$pdo->prepare("SELECT device_id FROM users WHERE name=:n"); 
  $s->execute([':n'=>$nn]);
  $existing=$s->fetchColumn();
  if($existing!==false && $existing!==$did) json_out(['error'=>'الاسم مستخدم من شخص آخر'],409);
  if($u){
   $pdo->prepare("UPDATE users SET name=:nn,last_name_change=:t WHERE device_id=:d")
    ->execute([':nn'=>$nn,':t'=>now_ms(),':d'=>$did]);
  } else {
   $pdo->prepare("INSERT INTO users(device_id,name,last_name_change,created_at) VALUES(:d,:n,:t,:t)")
    ->execute([':d'=>$did,':n'=>$nn,':t'=>now_ms()]);
  }
  $pdo->prepare("UPDATE posts SET name=:nn WHERE device_id=:d")
   ->execute([':nn'=>$nn,':d'=>$did]);
  if($old && $old!==$nn){
   $pdo->prepare("INSERT INTO name_changes(device_id,old_name,new_name,changed_at) VALUES(:d,:o,:n,:t)")
    ->execute([':d'=>$did,':o'=>$old,':n'=>$nn,':t'=>now_ms()]);
  }
  json_out(['ok'=>true,'new_name'=>$nn]);
 }
 if($action==='posts'){
  $page=max(0,(int)($_GET['page']??0));
  $subsRaw=trim($_GET['subs']??''); $subs=$subsRaw?explode(',',$subsRaw):[];
  $myCountry=trim($_GET['country']??''); $myRegion=get_region($myCountry);
  $pdo=db();
  $all=$pdo->query("SELECT * FROM posts WHERE parent_id IS NULL")->fetchAll();
  foreach($all as &$r){ 
   $s=$pdo->prepare("SELECT COUNT(*) FROM posts WHERE parent_id=:p"); 
   $s->execute([':p'=>$r['id']]); 
   $r['replies_count']=(int)$s->fetchColumn(); 
   $r['_score']=compute_score($r,$subs,$myCountry,$myRegion); 
  } unset($r);
  usort($all,fn($a,$b)=>$b['_score']<=>$a['_score']);
  $slice=array_slice($all,$page*$PAGE,$PAGE+1);
  $hasMore=count($slice)>$PAGE; $slice=array_slice($slice,0,$PAGE);
  $out=[];
  foreach($slice as $r){
   $p=post_arr($r); $p['replies_count']=$r['replies_count'];
   $s=$pdo->prepare("SELECT * FROM posts WHERE parent_id=:p AND media_json IS NOT NULL AND media_json!='[]' AND media_json!='' ORDER BY created_at DESC LIMIT 2");
   $s->execute([':p'=>$p['id']]);
   $previews=array_map('post_arr',$s->fetchAll());
   if(count($previews)<2){
    $needed=2-count($previews); 
    $ex=array_column($previews,'id');
    $sql="SELECT * FROM posts WHERE parent_id=:p";
    if($ex){ $sql.=" AND id NOT IN (".implode(',',array_fill(0,count($ex),'?')).")"; }
    $sql.=" ORDER BY created_at DESC LIMIT $needed";
    $s=$pdo->prepare($sql);
    $s->execute($ex?array_merge([$p['id']],$ex):[$p['id']]);
    $previews=array_merge($previews,array_map('post_arr',$s->fetchAll()));
   }
   $p['replies_preview']=$previews;
   $p['replies_has_more']=$p['replies_count']>count($previews);
   $out[]=$p;
  }
  json_out(['ok'=>true,'posts'=>$out,'has_more'=>$hasMore]);
 }
 if($action==='replies'){
  $pid=$_GET['post_id']??''; 
  $offset=max(0,(int)($_GET['offset']??0));
  $pdo=db();
  $s=$pdo->prepare("SELECT * FROM posts WHERE parent_id=:p ORDER BY created_at DESC LIMIT :l OFFSET :o");
  $s->bindValue(':p',$pid); $s->bindValue(':l',$PAGE+1,PDO::PARAM_INT); $s->bindValue(':o',$offset,PDO::PARAM_INT); $s->execute();
  $rows=$s->fetchAll(); $hasMore=count($rows)>$PAGE; $rows=array_slice($rows,0,$PAGE);
  json_out(['ok'=>true,'replies'=>array_map('post_arr',$rows),'has_more'=>$hasMore,'next_offset'=>$offset+count($rows)]);
 }
 if($action==='create'){
  $in=json_decode(file_get_contents('php://input'),true)?:$_POST;
  $name=trim($in['name']??''); if($name==='') json_out(['error'=>'الاسم إجباري'],422);
  $deviceId=trim($in['device_id']??''); if($deviceId==='') json_out(['error'=>'معرّف الجهاز مفقود'],422);
  $pdo=db();
  $st=$pdo->prepare("SELECT device_id FROM users WHERE name=:n"); 
  $st->execute([':n'=>$name]); $existing=$st->fetchColumn();
  if($existing!==false&&$existing!==$deviceId) json_out(['error'=>'هذا الاسم مستخدم من مستخدم آخر'],409);
  if($existing===false){ 
   try{ $pdo->prepare("INSERT INTO users(device_id,name,avatar,created_at) VALUES(:d,:n,:a,:t)")->execute([':d'=>$deviceId,':n'=>$name,':a'=>$in['avatar']??null,':t'=>now_ms()]); }catch(Throwable $e){}
  } elseif(!empty($in['avatar'])){ 
   $pdo->prepare("UPDATE users SET avatar=:a WHERE name=:n")->execute([':a'=>$in['avatar'],':n'=>$name]); 
  }
  $id=uid(); $media=$in['media']??[]; $quoted=$in['quoted']??null;
  $parentId=$in['parent_id']??null; $replyToId=$in['reply_to_id']??null;
  $s=$pdo->prepare("INSERT INTO posts(id,parent_id,reply_to_id,device_id,name,avatar,country,subject,content,media_json,quoted_json,layout,size,created_at) VALUES(:id,:parent,:reply_to,:dev,:name,:avatar,:country,:subject,:content,:media,:quoted,:layout,:size,:time)");
  $s->execute([':id'=>$id,':parent'=>$parentId,':reply_to'=>$replyToId,':dev'=>$deviceId,':name'=>$name,':avatar'=>$in['avatar']??null,':country'=>$in['country']??null,':subject'=>$in['subject']??null,':content'=>$in['content']??null,':media'=>$media?json_encode($media,JSON_UNESCAPED_UNICODE):null,':quoted'=>$quoted?json_encode($quoted,JSON_UNESCAPED_UNICODE):null,':layout'=>$in['layout']??null,':size'=>$in['size']??null,':time'=>now_ms()]);
  $notifyTargetId=$replyToId?:$parentId;
  if($notifyTargetId){
   $s=$pdo->prepare("SELECT name FROM posts WHERE id=:id"); $s->execute([':id'=>$notifyTargetId]);
   $targetName=$s->fetchColumn();
   if($targetName && $targetName!==$name){
    $nid=uid(); $contentExcerpt=mb_substr($in['content']??'',0,80);
    $pdo->prepare("INSERT INTO notifications(id,user_name,type,post_id,reply_id,from_name,content,read,created_at) VALUES(:id,:un,:tp,:pid,:rid,:fn,:c,0,:t)")
     ->execute([':id'=>$nid,':un'=>$targetName,':tp'=>$replyToId?'reply_to_reply':'reply_to_post',':pid'=>$parentId?:$notifyTargetId,':rid'=>$id,':fn'=>$name,':c'=>$contentExcerpt,':t'=>now_ms()]);
   }
  }
  $s=$pdo->prepare("SELECT * FROM posts WHERE id=:id"); $s->execute([':id'=>$id]);
  $p=post_arr($s->fetch()); $p['replies_count']=0; $p['replies_preview']=[]; $p['replies_has_more']=false;
  json_out(['ok'=>true,'post'=>$p]);
 }
 if($action==='notifications'){
  $name=trim($_GET['name']??''); if(!$name) json_out(['error'=>'name مطلوب'],422);
  $last=(int)($_GET['since']??0); $pdo=db();
  $s=$pdo->prepare("SELECT * FROM notifications WHERE user_name=:n AND created_at>:t ORDER BY created_at DESC LIMIT 20");
  $s->execute([':n'=>$name,':t'=>$last]);
  json_out(['ok'=>true,'notifications'=>$s->fetchAll()]);
 }
 if($action==='react'){ $id=$_POST['id']??''; $pdo=db(); $s=$pdo->prepare("SELECT reactions,reacted_me FROM posts WHERE id=:id"); $s->execute([':id'=>$id]); $r=$s->fetch(); if(!$r) json_out(['error'=>'غير موجود'],404); $liked=!$r['reacted_me']; $reactions=max(0,(int)$r['reactions']+($liked?1:-1)); $pdo->prepare("UPDATE posts SET reactions=:r,reacted_me=:m WHERE id=:id")->execute([':r'=>$reactions,':m'=>(int)$liked,':id'=>$id]); json_out(['ok'=>true,'reactions'=>$reactions,'liked'=>$liked]); }
 if($action==='delete'){ $id=$_POST['id']??''; db()->prepare("DELETE FROM posts WHERE id=:id OR parent_id=:id")->execute([':id'=>$id]); json_out(['ok'=>true]); }
 if($action==='edit'){ $id=$_POST['id']??''; db()->prepare("UPDATE posts SET subject=:s,content=:c WHERE id=:id")->execute([':s'=>$_POST['subject']??null,':c'=>$_POST['content']??null,':id'=>$id]); json_out(['ok'=>true]); }
 if($action==='subscribe'){ $name=trim($_POST['name']??''); if($name==='') json_out(['error'=>'فارغ'],422); $pdo=db(); $s=$pdo->prepare("SELECT 1 FROM subscribers WHERE user_name=:n"); $s->execute([':n'=>$name]); if($s->fetchColumn()){ $pdo->prepare("DELETE FROM subscribers WHERE user_name=:n")->execute([':n'=>$name]); json_out(['ok'=>true,'subscribed'=>false]); } $pdo->prepare("INSERT INTO subscribers(user_name,created_at) VALUES(:n,:t)")->execute([':n'=>$name,':t'=>now_ms()]); json_out(['ok'=>true,'subscribed'=>true]); }
 if($action==='user_stats'){ $name=$_GET['name']??''; $pdo=db(); $s=$pdo->prepare("SELECT COUNT(*) p,COALESCE(SUM(reactions),0) r FROM posts WHERE name=:n AND parent_id IS NULL"); $s->execute([':n'=>$name]); $st=$s->fetch(); $s=$pdo->prepare("SELECT COUNT(*) FROM posts WHERE name=:n AND parent_id IS NOT NULL"); $s->execute([':n'=>$name]); $st['replies']=(int)$s->fetchColumn(); $s=$pdo->prepare("SELECT avatar FROM posts WHERE name=:n ORDER BY created_at DESC LIMIT 1"); $s->execute([':n'=>$name]); $st['avatar']=$s->fetchColumn()?:null; json_out(['ok'=>true,'stats'=>$st]); }
 if($action==='search'){
  $q=trim($_GET['q']??''); $page=max(0,(int)($_GET['page']??0)); $type=$_GET['type']??'posts'; $field=$_GET['field']??'all';
  $hasMedia=($_GET['has_media']??'0')==='1'; $minRe=max(0,(int)($_GET['min_reactions']??0)); $orderBy=$_GET['order']??'relevance';
  $dFrom=(int)($_GET['from']??0); $dTo=(int)($_GET['to']??0); $country=trim($_GET['country']??'');
  $pdo=db(); $where=[]; $params=[];
  if($type==='posts') $where[]="parent_id IS NULL"; elseif($type==='replies') $where[]="parent_id IS NOT NULL";
  if($q!==''){ $lf=[]; if($field==='all'||$field==='content') $lf[]='content LIKE :q'; if($field==='all'||$field==='subject') $lf[]='subject LIKE :q'; if($field==='all'||$field==='name') $lf[]='name LIKE :q'; if($lf){ $where[]='('.implode(' OR ',$lf).')'; $params[':q']='%'.$q.'%'; } }
  if($hasMedia) $where[]="(media_json IS NOT NULL AND media_json!='[]' AND media_json!='')";
  if($minRe>0){ $where[]="reactions>=:mr"; $params[':mr']=$minRe; }
  if($dFrom>0){ $where[]="created_at>=:df"; $params[':df']=$dFrom; }
  if($dTo>0){ $where[]="created_at<=:dt"; $params[':dt']=$dTo; }
  if($country!==''){ $where[]="country=:c"; $params[':c']=$country; }
  $sql="SELECT * FROM posts"; if($where) $sql.=" WHERE ".implode(' AND ',$where);
  if($orderBy==='newest') $sql.=" ORDER BY created_at DESC"; elseif($orderBy==='reactions') $sql.=" ORDER BY reactions DESC,created_at DESC"; else $sql.=" ORDER BY created_at DESC";
  $sql.=" LIMIT ".($q!==''?500:($PAGE+1)." OFFSET ".($page*$PAGE));
  $st=$pdo->prepare($sql); foreach($params as $k=>$v) $st->bindValue($k,$v); $st->execute();
  $rows=$st->fetchAll();
  if($q!==''){ usort($rows,fn($a,$b)=>rank_score($a,$q)-rank_score($b,$q)); $hasMore=count($rows)>($page+1)*$PAGE; $rows=array_slice($rows,$page*$PAGE,$PAGE); } else { $hasMore=count($rows)>$PAGE; $rows=array_slice($rows,0,$PAGE); }
  $out=[];
  foreach($rows as $r){ $p=post_arr($r); if($p['parent_id']===null){ $s=$pdo->prepare("SELECT COUNT(*) FROM posts WHERE parent_id=:p"); $s->execute([':p'=>$p['id']]); $p['replies_count']=(int)$s->fetchColumn(); $s=$pdo->prepare("SELECT * FROM posts WHERE parent_id=:p ORDER BY created_at DESC LIMIT 20"); $s->execute([':p'=>$p['id']]); $p['replies_preview']=array_map('post_arr',$s->fetchAll()); $p['replies_has_more']=$p['replies_count']>20; } $out[]=$p; }
  json_out(['ok'=>true,'posts'=>$out,'has_more'=>$hasMore]);
 }
 json_out(['error'=>'غير معروف'],400);
 }catch(Throwable $e){ json_out(['error'=>$e->getMessage()],500); }
}
?>
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0">
<title>ARQOVEN</title>
<style>
*{box-sizing:border-box;margin:0;padding:0}
body{background:#000;color:#d4d4d4;font-family:'Segoe UI',Tahoma,Arial,sans-serif;font-size:14px;line-height:1.55;padding:12px;min-height:100vh}
.container{max-width:960px;margin:0 auto}
.brand-header{display:flex;align-items:center;justify-content:center;gap:14px;padding:10px 0 22px}
.brand-logo{width:52px;height:52px;flex-shrink:0}
.brand-logo path{transform-box:fill-box;transform-origin:50% 50%;animation:pi .7s ease both}
.brand-logo path:nth-child(1){animation-delay:.08s}.brand-logo path:nth-child(2){animation-delay:.14s}.brand-logo path:nth-child(3){animation-delay:.20s}.brand-logo path:nth-child(4){animation-delay:.26s}.brand-logo path:nth-child(5){animation-delay:.32s}.brand-logo path:nth-child(6){animation-delay:.38s}.brand-logo path:nth-child(7){animation-delay:.44s}
@keyframes pi{0%{opacity:0;transform:scale(.2) rotate(-40deg)}100%{opacity:1;transform:scale(1) rotate(0deg)}}
.brand-text{text-align:right}
.brand-name-text{display:block;font-size:22px;font-weight:800;letter-spacing:3px;line-height:1.1;background:linear-gradient(105deg,#4D8FE5,#9CC6FF,#4D8FE5);-webkit-background-clip:text;background-clip:text;-webkit-text-fill-color:transparent;background-size:200% 100%;animation:bs 4s ease-in-out infinite}
@keyframes bs{0%,100%{background-position:0% 50%}50%{background-position:100% 50%}}
.brand-tagline{display:block;color:#4D8FE5;font-size:9px;font-weight:700;letter-spacing:2.5px;margin-top:3px}
.post-form{padding:10px 0 20px;position:relative}
.form-row{display:flex;gap:12px;align-items:flex-start;margin-bottom:10px}
.avatar-btn{width:48px;height:48px;border-radius:50%;background:#141414;cursor:pointer;overflow:hidden;flex-shrink:0;padding:0;display:flex;align-items:center;justify-content:center;color:#555;font-size:20px;position:relative}
.avatar-btn img{width:100%;height:100%;object-fit:cover;display:block}
.avatar-loading{position:absolute;inset:0;background:rgba(0,0,0,.75);display:none;align-items:center;justify-content:center;border-radius:50%;font-size:11px;color:#ff9800;font-weight:bold}
.form-fields{flex:1;min-width:0;display:flex;flex-direction:column;gap:8px}
input[type=text],textarea{width:100%;background:transparent;border:1px solid #2a2a2a;color:#eee;padding:8px 10px;border-radius:4px;font-family:inherit;font-size:13px;outline:none}
input[type=text]:focus,textarea:focus{border-color:#ff9800}
#nameInput{cursor:pointer}
#nameInput:hover{border-color:#ff9800}
textarea{min-height:76px;resize:vertical}
.btn{background:#ff9800;color:#000;border:none;padding:8px 18px;cursor:pointer;border-radius:4px;font-weight:bold;font-size:13px;font-family:inherit}
.btn:hover:not(:disabled){background:#ffb74d}
.btn:disabled{background:#444;cursor:not-allowed;color:#888}
.btn.ghost{background:transparent;color:#aaa;border:none;padding:7px 12px;font-size:12px}
.btn.ghost:hover{color:#ff9800}
.btn.recording{background:#c62828;color:#fff;animation:pl 1s infinite}
@keyframes pl{0%,100%{opacity:1}50%{opacity:.7}}
.form-actions{display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin-top:8px}
.media-preview{display:flex;gap:6px;flex-wrap:wrap}
.media-thumb-wrap{position:relative;width:52px;height:52px;border-radius:4px;overflow:hidden;background:#0a0a0a;flex-shrink:0}
.media-thumb-wrap img{width:100%;height:100%;object-fit:cover;display:block}
.media-thumb-wrap .vid-icon,.media-thumb-wrap .aud-icon{display:flex;align-items:center;justify-content:center;width:100%;height:100%;color:#ff9800;font-size:18px;background:#111}
.media-remove{position:absolute;top:2px;left:2px;width:16px;height:16px;border-radius:50%;background:rgba(198,40,40,.9);color:#fff;border:none;font-size:10px;padding:0;cursor:pointer;display:flex;align-items:center;justify-content:center}
.loading-circle{width:36px;height:36px;border:3px solid rgba(255,152,0,.15);border-top-color:#ff9800;border-right-color:#ffb74d;border-radius:50%;animation:sp .8s linear infinite;display:inline-block}
@keyframes sp{to{transform:rotate(360deg)}}
.media-item .loading-circle{display:none;position:absolute;top:50%;left:50%;transform:translate(-50%,-50%);z-index:2;pointer-events:none}
.media-item.loading .loading-circle{display:block}
.media-item.loading img{opacity:.3}
.form-processing{display:none;align-items:center;gap:10px;padding:10px;margin-top:8px;background:rgba(255,152,0,.06);border-radius:6px;color:#ff9800;font-size:12px}
.form-processing.show{display:flex}
.upload-progress{height:3px;background:#1a1a1a;border-radius:2px;overflow:hidden;margin-top:6px;display:none;width:100%}
.upload-progress.show{display:block}
.upload-progress-fill{height:100%;background:linear-gradient(90deg,#ff9800,#ffb74d);width:0;transition:width .2s}
.search-mini-wrap{display:flex;justify-content:center;margin-top:14px}
.search-mini-btn{background:transparent;color:#ff9800;border:none;padding:8px 16px;cursor:pointer;font-family:inherit;font-size:13px;display:inline-flex;align-items:center;gap:6px}
.search-mini-btn:hover{color:#ffb74d}
.search-mini-btn svg{width:14px;height:14px;fill:currentColor}
.search-panel{display:none;background:#0d0d0d;border-radius:10px;padding:16px;margin:14px 0 18px;flex-direction:column;gap:10px}
.search-panel.show{display:flex}
.search-row{display:flex;gap:8px;flex-wrap:wrap;align-items:center}
.search-row input,.search-row select{background:#000;border:1px solid #2a2a2a;color:#eee;padding:7px 10px;border-radius:4px;font-family:inherit;font-size:12px;outline:none;flex:1;min-width:100px}
.search-tag{font-size:11px;color:#888;padding:4px 8px;display:flex;align-items:center;gap:4px}
.search-actions{display:flex;gap:8px;margin-top:4px}
.platform-btns{display:flex;gap:6px;flex-wrap:wrap;margin-top:6px}
.platform-btn{display:inline-flex;align-items:center;gap:5px;padding:5px 10px;border-radius:4px;text-decoration:none;color:#fff;font-size:11px;font-weight:bold}
.platform-btn:hover{opacity:.8}
.platform-btn.extra{display:none}
.platform-btns.expanded .platform-btn.extra{display:inline-flex}
.platform-btns.expanded .platform-more-btn{display:none}
.platform-icon{display:inline-flex;align-items:center;justify-content:center;width:16px;height:16px;font-size:10px;background:rgba(255,255,255,.2);border-radius:3px}
.platform-more-btn{background:#333;color:#fff;border:none;padding:5px 12px;border-radius:4px;cursor:pointer;font-weight:bold;font-size:14px;line-height:1}
.quote-preview{padding:8px 10px;margin:8px 0;background:rgba(255,152,0,.06);border-radius:4px;display:none;position:relative}
.quote-preview.show{display:block}
.quote-preview .q-header{display:flex;align-items:center;gap:6px;font-size:11px;color:#6a9e3e;margin-bottom:4px}
.quote-preview .q-header img{width:18px;height:18px;border-radius:50%;object-fit:cover}
.quote-preview .q-content{font-size:12px;color:#aaa;max-height:4em;overflow:hidden}
.q-close{position:absolute;top:4px;left:4px;width:18px;height:18px;border-radius:50%;background:#444;color:#fff;border:none;cursor:pointer;font-size:10px}
.q-thumbs{display:flex;gap:4px;margin-top:6px;flex-wrap:wrap}
.q-thumb{width:52px;height:52px;border-radius:4px;overflow:hidden;background:#111;flex-shrink:0;position:relative}
.q-thumb img{width:100%;height:100%;object-fit:cover;display:block}
.q-thumb.video::after{content:'▶';position:absolute;inset:0;display:flex;align-items:center;justify-content:center;color:#ff9800;background:rgba(0,0,0,.4);font-size:16px}
.post{padding:22px 0;display:grid;gap:14px;position:relative;animation:fi .3s ease}
@keyframes fi{from{opacity:0;transform:translateY(6px)}to{opacity:1;transform:none}}
.post.highlighted{background:rgba(255,152,0,.06)}
.post[data-layout="stack"]{grid-template-columns:1fr;grid-template-areas:"main" "replies"}
.post[data-layout="side"]{grid-template-columns:1fr 280px;grid-template-areas:"main replies"}
.post[data-layout="side-rev"]{grid-template-columns:280px 1fr;grid-template-areas:"replies main"}
.post[data-size="xs"]{max-width:420px}.post[data-size="s"]{max-width:540px}.post[data-size="m"]{max-width:780px}.post[data-size="l"]{max-width:100%}
@media(max-width:720px){.post[data-layout="side"],.post[data-layout="side-rev"]{grid-template-columns:1fr;grid-template-areas:"main" "replies"}}
.post-main{grid-area:main;min-width:0}.post-replies{grid-area:replies;min-width:0}
.post-header{display:flex;align-items:center;gap:10px;margin-bottom:8px;flex-wrap:wrap}
.post-avatar{width:38px;height:38px;border-radius:50%;object-fit:cover;background:#111;flex-shrink:0;cursor:pointer}
.post-meta{flex:1;min-width:0;display:flex;align-items:center;gap:8px;flex-wrap:wrap}
.post-name{color:#6a9e3e;font-size:13px;font-weight:bold;cursor:pointer;display:inline-flex;align-items:center;gap:3px}
.post-name:hover{color:#8ec556;text-decoration:underline}
.post-name .fire-badge{color:#ff5722;font-size:12px}
.post-name .renamed-hint{color:#666;font-size:10px;font-weight:normal;font-style:italic}
.post-time-inline{color:#666;font-size:11px}
.subscribe-btn{background:transparent;border:none;color:#8ec556;padding:2px 6px;font-size:11px;cursor:pointer;font-family:inherit;font-weight:normal}
.subscribe-btn:hover{color:#ffb74d;text-decoration:underline}
.subscribe-btn.subscribed{color:#ff9800;text-decoration:underline}
.post-subject{color:#ff9800;font-weight:bold;font-size:14px;margin-bottom:4px}
.text-content{white-space:pre-wrap;word-wrap:break-word;color:#ccc;margin-bottom:6px;position:relative}
.text-content.collapsed{max-height:5.5em;overflow:hidden}
.text-content.collapsed::after{content:'';position:absolute;bottom:0;left:0;right:0;height:1.5em;background:linear-gradient(transparent,rgba(0,0,0,.9));pointer-events:none}
.show-more-btn{background:transparent;border:none;color:#ff9800;font-size:11px;cursor:pointer;padding:2px 0;margin-bottom:6px;font-family:inherit}
.show-more-btn:hover{text-decoration:underline}
.quoted-post{padding:8px 10px;margin-bottom:8px;background:rgba(255,255,255,.03);border-radius:4px;cursor:pointer;transition:background .2s}
.quoted-post:hover{background:rgba(255,152,0,.06)}
.quoted-post .qp-header{display:flex;align-items:center;gap:6px;font-size:11px;color:#6a9e3e;margin-bottom:4px}
.quoted-post .qp-header img{width:18px;height:18px;border-radius:50%;object-fit:cover}
.qp-time{color:#555;font-size:10px;margin-right:4px}
.qp-content{font-size:12px;color:#888;white-space:pre-wrap;word-wrap:break-word;max-height:4.5em;overflow:hidden}
.media-grid{display:grid;gap:4px;margin-bottom:8px;align-items:start}
.media-grid.count-1{grid-template-columns:1fr;max-width:min(100%,500px)}
.media-grid.count-2{grid-template-columns:1fr 1fr;max-width:500px}
.media-grid.count-3{grid-template-columns:1fr 1fr;max-width:500px}
.media-grid.count-4{grid-template-columns:1fr 1fr;max-width:500px}
.media-grid.count-many{grid-template-columns:repeat(3,1fr);max-width:560px}
.post[data-size="l"] .media-grid.count-1{max-width:100%}
.post[data-size="l"] .media-grid.count-2,.post[data-size="l"] .media-grid.count-3,.post[data-size="l"] .media-grid.count-4,.post[data-size="l"] .media-grid.count-many{max-width:700px}
.media-item{position:relative;overflow:hidden;border-radius:4px;cursor:pointer;align-self:start}
.media-item img{display:block;width:100%;height:auto;max-height:560px;object-fit:contain;border-radius:4px}
.media-item.video-item{aspect-ratio:16/9;background:#000;border:1px solid #2a2a2a}
.media-item.video-item video{width:100%;height:100%;object-fit:cover;display:block}
.video-play-overlay{position:absolute;inset:0;display:flex;align-items:center;justify-content:center;background:rgba(0,0,0,.35);color:#ff9800;font-size:32px;pointer-events:none}
.media-item.video-item.playing{grid-column:1/-1;aspect-ratio:auto}
.media-item.video-item.playing video{height:auto;max-height:70vh;object-fit:contain}
.media-item.video-item.playing .video-play-overlay{display:none}
.video-close{position:absolute;top:6px;right:6px;width:26px;height:26px;border-radius:50%;background:rgba(198,40,40,.9);color:#fff;border:none;cursor:pointer;z-index:5;display:none;align-items:center;justify-content:center;font-size:12px;padding:0}
.media-item.video-item.playing .video-close{display:flex}
.audio-list{display:flex;flex-direction:column;gap:6px;margin-bottom:8px;max-width:480px}
.custom-audio{display:flex;align-items:center;gap:10px;padding:8px 12px;background:rgba(255,152,0,.05);border-radius:8px;position:relative}
.audio-play-btn{width:34px;height:34px;border-radius:50%;background:#ff9800;color:#000;border:none;cursor:pointer;display:flex;align-items:center;justify-content:center;flex-shrink:0}
.audio-play-btn svg{width:14px;height:14px;fill:currentColor}
.audio-body{flex:1;min-width:0;display:flex;flex-direction:column;gap:5px}
.audio-progress-bar{height:4px;background:#222;border-radius:2px;cursor:pointer}
.audio-progress-fill{height:100%;background:#ff9800;border-radius:2px;width:0;transition:width .1s}
.audio-info{display:flex;justify-content:space-between;font-size:10px;color:#888}
.audio-settings-btn{background:transparent;border:none;color:#888;cursor:pointer;padding:4px;flex-shrink:0}
.audio-settings-btn svg{width:16px;height:16px;fill:currentColor}
.audio-settings-panel{position:absolute;bottom:100%;left:0;background:#1a1a1a;border-radius:6px;padding:10px;display:none;flex-direction:column;gap:10px;min-width:200px;z-index:50;box-shadow:0 4px 16px rgba(0,0,0,.5);margin-bottom:4px}
.audio-settings-panel.show{display:flex}
.audio-setting-row{display:flex;align-items:center;justify-content:space-between;gap:12px;font-size:12px;color:#ccc}
.audio-setting-row select{background:#0d0d0d;color:#ff9800;border:none;padding:4px 8px;border-radius:4px;font-family:inherit;font-size:12px}
.audio-setting-row input[type=range]{width:100px;accent-color:#ff9800}
.embed-container{display:flex;flex-direction:column;gap:8px;margin-bottom:8px;max-width:100%}
.embed-wrap{position:relative;width:100%;max-width:720px;aspect-ratio:16/9;background:#000;border-radius:4px;overflow:hidden}
.embed-wrap iframe{width:100%;height:100%;border:0;display:block}
.post-actions{display:flex;gap:16px;flex-wrap:wrap;margin-top:10px;align-items:center;position:relative}
.action-text-btn{background:transparent;color:#888;border:none;padding:4px 0;font-size:12px;cursor:pointer;font-family:inherit}
.action-text-btn:hover{color:#ff9800}
.more-menu-wrap{position:relative;display:inline-flex}
.more-menu-btn{background:transparent;color:#888;border:none;padding:4px 8px;cursor:pointer;border-radius:4px;display:flex;align-items:center;justify-content:center}
.more-menu-btn:hover{color:#ff9800;background:rgba(255,152,0,.08)}
.more-menu-btn svg{width:18px;height:18px;fill:currentColor}
.more-menu{position:absolute;top:100%;left:0;background:#1a1a1a;border-radius:6px;padding:4px;display:none;flex-direction:column;gap:2px;min-width:170px;z-index:100;box-shadow:0 4px 16px rgba(0,0,0,.6);margin-top:4px}
.more-menu.show{display:flex}
.more-menu-item{display:flex;align-items:center;gap:10px;padding:8px 12px;color:#ccc;background:transparent;border:none;border-radius:4px;cursor:pointer;font-family:inherit;font-size:12px;text-align:right;width:100%}
.more-menu-item:hover{background:#2a2a2a;color:#fff}
.more-menu-item.liked{color:#ff5722}
.more-menu-item.danger{color:#ef5350}
.more-menu-item svg{width:16px;height:16px;fill:currentColor;flex-shrink:0}
.country-item{background:rgba(77,143,229,.08);color:#9CC6FF;cursor:default;font-size:11px}
.mm-count{margin-right:auto;font-size:11px;color:#888;background:rgba(255,255,255,.08);padding:0 6px;border-radius:10px;min-width:20px;text-align:center}
.replies-header{color:#777;font-size:11px;margin-bottom:8px;display:flex;align-items:center;gap:6px}
.reply{display:grid;grid-template-columns:1fr auto;grid-template-areas:"head head" "content media" "actions actions";gap:6px 12px;padding:10px 0;position:relative;font-size:13px}
.reply:last-child{padding-bottom:0}
.reply.no-media{grid-template-areas:"head head" "content content" "actions actions"}
.reply-header{grid-area:head;display:flex;align-items:center;gap:8px;flex-wrap:wrap;font-size:12px}
.reply-avatar{width:20px;height:20px;border-radius:50%;object-fit:cover;background:#111;flex-shrink:0;cursor:pointer}
.reply-name{color:#6a9e3e;font-weight:bold;cursor:pointer;display:inline-flex;align-items:center;gap:3px}
.reply-name:hover{color:#8ec556;text-decoration:underline}
.reply-name .fire-badge{color:#ff5722;font-size:11px}
.reply-name .renamed-hint{color:#666;font-size:10px;font-weight:normal;font-style:italic}
.reply-time{color:#555;font-size:10px}
.reply-num{color:#666;font-size:10px;font-family:monospace}
.reply-content-wrap{grid-area:content;min-width:0;color:#ccc}
.reply-content{white-space:pre-wrap;word-wrap:break-word;position:relative}
.reply-content.collapsed{max-height:5em;overflow:hidden}
.reply-content.collapsed::after{content:'';position:absolute;bottom:0;left:0;right:0;height:1.2em;background:linear-gradient(transparent,rgba(0,0,0,.9));pointer-events:none}
.reply-quote-ref{display:inline-block;color:#6a9e3e;text-decoration:none;font-size:12px;padding:1px 4px;background:rgba(106,158,62,.1);border-radius:3px;cursor:pointer;margin-left:2px}
.reply-quote-ref:hover{background:rgba(106,158,62,.25)}
.reply .media-grid{grid-area:media;justify-self:end;align-self:start;max-width:180px !important;margin:0 !important;grid-template-columns:1fr 1fr !important}
.reply .media-grid.count-1{grid-template-columns:1fr !important;max-width:180px !important}
.reply .media-grid.count-2,.reply .media-grid.count-3,.reply .media-grid.count-4,.reply .media-grid.count-many{max-width:180px !important;grid-template-columns:1fr 1fr !important}
.reply .media-item{background:transparent !important}
.reply .media-item img{max-height:150px}
.reply .media-item.video-item{border:none !important;background:transparent !important}
.reply .media-item.video-item.playing{grid-column:1/-1}
.reply .media-item.video-item.playing video{max-height:40vh}
.reply .audio-list{grid-area:media;max-width:200px !important}
.reply .audio-list .custom-audio{background:transparent !important;padding:0 !important}
.reply .audio-list .custom-audio .audio-play-btn{width:28px;height:28px}
.reply .audio-list .custom-audio .audio-play-btn svg{width:12px;height:12px}
.reply .embed-container{grid-area:content;margin-top:4px;max-width:340px}
.reply-actions{grid-area:actions;display:flex;gap:10px;font-size:11px;color:#666;align-items:center;flex-wrap:wrap}
.reply-action-btn{background:transparent;border:none;color:#666;cursor:pointer;font-size:11px;font-family:inherit;padding:2px 0}
.reply-action-btn:hover{color:#ff9800}
.reply.reply-flash{background:rgba(255,152,0,.1);transition:background .5s;border-radius:4px}
/* ===== الجوال: الوسائط تبقى في الجانب ===== */
@media(max-width:600px){
 .reply{grid-template-columns:1fr 100px;grid-template-areas:"head head" "content media" "actions actions";gap:6px 8px}
 .reply.no-media{grid-template-columns:1fr;grid-template-areas:"head" "content" "actions"}
 .reply .media-grid,.reply .media-grid.count-1,.reply .media-grid.count-2,.reply .media-grid.count-3,.reply .media-grid.count-4,.reply .media-grid.count-many{max-width:100px !important;justify-self:end;grid-template-columns:1fr 1fr !important}
 .reply .media-grid.count-1{grid-template-columns:1fr !important}
 .reply .media-item img{max-height:100px}
 .reply .audio-list{max-width:100px !important}
 .reply .audio-list .custom-audio{flex-direction:column;gap:4px;align-items:stretch}
 .reply .audio-list .custom-audio .audio-play-btn{width:24px;height:24px;align-self:flex-end}
 .reply .audio-list .custom-audio .audio-body .audio-info{font-size:9px}
 .reply .audio-list .custom-audio .audio-settings-btn{display:none}
 .reply .embed-wrap{max-width:100%}
}
.reply-form{margin-bottom:12px;display:none;flex-direction:column;gap:6px;padding:10px;background:rgba(255,152,0,.04);border-radius:6px}
.reply-form.open{display:flex}
.reply-form textarea{min-height:60px;font-size:12px;padding:6px 8px}
.reply-to-indicator{display:none;align-items:center;gap:6px;padding:4px 8px;background:rgba(106,158,62,.15);border-radius:4px;color:#8ec556;font-size:11px;margin-bottom:4px}
.reply-to-indicator.show{display:flex}
.reply-to-indicator .close-to{background:transparent;border:none;color:#aaa;cursor:pointer;font-size:14px;padding:0;margin-right:auto}
.more-replies-btn{display:block;width:100%;background:transparent;color:#888;padding:7px 12px;border-radius:4px;font-size:11px;cursor:pointer;margin-top:6px;font-family:inherit;border:none}
.more-replies-btn:hover{color:#ff9800}
.empty{text-align:center;color:#555;padding:50px 20px;font-style:italic}
.toast{position:fixed;bottom:24px;left:50%;transform:translate(-50%,120px);background:#ff9800;color:#000;padding:10px 22px;border-radius:4px;font-weight:bold;font-size:13px;transition:transform .35s ease;z-index:3000;max-width:80vw;text-align:center}
.toast.show{transform:translate(-50%,0)}
.load-more-wrap{text-align:center;padding:20px 0}
.zoom-bar{position:fixed;bottom:20px;right:20px;background:rgba(20,20,20,.95);border-radius:10px;padding:6px 8px;display:flex;gap:4px;align-items:center;z-index:500;transition:opacity .3s,transform .3s}
.zoom-bar.hide{opacity:0;pointer-events:none;transform:translateY(20px)}
.zoom-bar button{width:30px;height:30px;border-radius:6px;background:#1a1a1a;color:#ff9800;font-size:18px;padding:0;border:none;cursor:pointer;font-family:inherit}
.zoom-bar button:hover{background:#ff9800;color:#000}
.zoom-val{color:#ff9800;font-size:11px;padding:0 4px;min-width:40px;text-align:center}
.scroll-top{position:fixed;bottom:70px;left:20px;width:44px;height:44px;border-radius:50%;background:#ff9800;color:#000;border:none;font-size:22px;font-weight:bold;cursor:pointer;z-index:400;opacity:0;pointer-events:none;transform:translateY(10px);transition:opacity .3s,transform .3s;box-shadow:0 4px 16px rgba(255,152,0,.4);display:flex;align-items:center;justify-content:center}
.scroll-top.show{opacity:1;pointer-events:auto;transform:translateY(0)}
.notif-badge{position:fixed;top:20px;left:20px;background:#ff9800;color:#000;padding:10px 16px;border-radius:8px;font-size:12px;font-weight:bold;z-index:3000;display:none;cursor:pointer;box-shadow:0 4px 16px rgba(255,152,0,.4);max-width:300px}
.notif-badge.show{display:block;animation:sd .4s}
@keyframes sd{from{transform:translateY(-100%);opacity:0}to{transform:none;opacity:1}}
.rec-indicator{display:none;align-items:center;gap:8px;color:#ff5252;font-size:12px;font-weight:bold;margin-top:8px}
.rec-indicator.show{display:flex}
.rec-dot{width:8px;height:8px;border-radius:50%;background:#ff5252;animation:pl 1s infinite}
.media-modal,.edit-modal,.user-modal,.name-modal{position:fixed;inset:0;background:rgba(0,0,0,.92);display:none;align-items:center;justify-content:center;z-index:2000;padding:20px}
.media-modal.show,.edit-modal.show,.user-modal.show,.name-modal.show{display:flex}
.modal-media{display:flex;align-items:center;justify-content:center}
.modal-media img,.modal-media video{max-width:90vw;max-height:85vh;border-radius:4px;object-fit:contain;background:#000;display:block}
.modal-close{position:fixed;top:18px;left:18px;width:40px;height:40px;border-radius:50%;background:#1a1a1a;color:#fff;font-size:16px;z-index:2100;padding:0;border:none;cursor:pointer}
.modal-nav{position:fixed;top:50%;transform:translateY(-50%);width:44px;height:44px;border-radius:50%;background:rgba(40,40,40,.85);color:#fff;font-size:22px;border:none;cursor:pointer;z-index:2100;display:flex;align-items:center;justify-content:center}
.modal-nav:hover{background:#ff9800;color:#000}
.modal-nav.prev{right:18px}.modal-nav.next{left:18px}
.modal-counter{position:fixed;bottom:20px;left:50%;transform:translateX(-50%);background:rgba(20,20,20,.9);color:#ff9800;padding:6px 16px;border-radius:20px;font-size:12px;z-index:2100}
.edit-modal-box,.name-modal-box{background:#111;border-radius:8px;padding:20px;width:100%;max-width:520px;display:flex;flex-direction:column;gap:10px}
.edit-modal-box h3,.name-modal-box h3{color:#ff9800;font-size:16px}
.edit-actions{display:flex;gap:8px}
.name-hint{font-size:12px;color:#888;line-height:1.6}
.name-hint strong{color:#ff9800}
.user-modal-box{background:#111;border-radius:12px;padding:24px;width:100%;max-width:360px;text-align:center;position:relative}
.user-modal-avatar{width:72px;height:72px;border-radius:50%;object-fit:cover;margin:0 auto 10px;background:#222;display:block}
.user-modal-name{color:#6a9e3e;font-size:18px;font-weight:bold;margin-bottom:16px;display:inline-flex;align-items:center;gap:4px}
.user-modal-name .fire-badge{color:#ff5722}
.user-modal-stats{display:flex;justify-content:space-around;gap:8px}
.user-modal-stats .stat{display:flex;flex-direction:column;gap:4px;padding:10px 6px;background:rgba(255,255,255,.04);border-radius:8px;flex:1}
.stat-val{color:#ff9800;font-size:20px;font-weight:bold}
.stat-label{color:#888;font-size:11px}
.user-modal-close{position:absolute;top:10px;left:10px;width:26px;height:26px;border-radius:50%;background:#222;color:#fff;border:none;cursor:pointer;font-size:12px;padding:0;display:flex;align-items:center;justify-content:center}
</style>
</head>
<body>
<button class="scroll-top" id="scrollTop">↑</button>
<div class="notif-badge" id="notifBadge"></div>
<div class="zoom-bar" id="zoomBar"><button id="zoomOut">−</button><span class="zoom-val" id="zoomVal">100%</span><button id="zoomIn">+</button></div>
<div class="container">
<header class="brand-header">
<svg class="brand-logo" viewBox="0 0 220 220"><defs><linearGradient id="ag" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#4D8FE5"/><stop offset="50%" stop-color="#245FA8"/><stop offset="100%" stop-color="#0B2F65"/></linearGradient></defs><g transform="translate(110 104)" fill="url(#ag)"><path d="M-8 -9 C-27 -29 -28 -55 -14 -76 C7 -55 5 -29 0 -13 Z"/><path d="M4 -13 C2 -40 17 -62 38 -72 C45 -48 29 -27 13 -8 Z"/><path d="M13 -7 C34 -28 57 -31 76 -19 C63 1 40 6 15 2 Z"/><path d="M15 5 C38 0 61 11 68 31 C46 38 28 24 12 14 Z"/><path d="M8 15 C21 35 16 57 0 72 C-12 51 -5 32 0 14 Z"/><path d="M-9 13 C-17 35 -37 47 -58 42 C-51 22 -32 12 -13 5 Z"/><path d="M-14 1 C-37 7 -56 -6 -63 -25 C-42 -33 -26 -19 -12 -7 Z"/></g><circle cx="110" cy="104" r="5" fill="#fff"/></svg>
<div class="brand-text"><span class="brand-name-text">ARQOVEN</span><span class="brand-tagline">TECHNOLOGY GROUP</span></div>
</header>
<div class="post-form">
<div class="form-row"><button type="button" class="avatar-btn" id="avatarBtn"><span id="avatarPlaceholder">👤</span><img id="avatarImg" alt="" style="display:none"><div class="avatar-loading" id="avatarLoading">0%</div></button><div class="form-fields"><input type="text" id="nameInput" placeholder="الاسم (إجباري - فريد)" readonly title="اضغط لتغيير الاسم"><input type="text" id="subjectInput" placeholder="الموضوع (اختياري)"></div></div>
<textarea id="contentInput" placeholder="اكتب رسالتك..."></textarea>
<div class="quote-preview" id="quotePreview"><button class="q-close" id="quoteClose" type="button">✕</button><div class="q-header" id="quoteHeader"></div><div class="q-content" id="quoteContent"></div><div class="q-thumbs" id="quoteThumbs"></div></div>
<div id="linkButtons" class="platform-btns"></div>
<div class="media-preview" id="mainMediaPreview"></div>
<div class="form-processing" id="formProcessing"><div class="loading-circle" style="width:20px;height:20px;border-width:2px"></div><span id="formProcessingText">جارٍ الرفع...</span></div>
<div class="upload-progress" id="uploadProgress"><div class="upload-progress-fill" id="uploadProgressFill"></div></div>
<input type="file" id="avatarInput" accept="image/*" style="display:none">
<div class="form-actions"><label class="btn ghost" for="fileInput">📎 وسائط</label><input type="file" id="fileInput" accept="image/*,video/*,audio/*" multiple style="display:none"><button class="btn ghost" id="recordBtn" type="button">🎤 تسجيل</button><button class="btn ghost" id="notifBtn" type="button" style="display:none">🔔 إشعارات</button><button class="btn" id="postBtn" type="button" style="margin-right:auto">نشر</button></div>
<div class="rec-indicator" id="recIndicator"><span class="rec-dot"></span><span>تسجيل... <span id="recTimer">0:00</span></span></div>
<div class="search-mini-wrap"><button class="search-mini-btn" id="searchToggle"><svg viewBox="0 0 24 24"><path d="M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z"/></svg> بحث متقدم</button></div>
</div>
<div class="search-panel" id="searchPanel">
<div class="search-row"><input type="text" id="srchQ" placeholder="كلمة البحث (بحث تقريبي)"></div>
<div class="search-row"><select id="srchType"><option value="posts">منشورات</option><option value="replies">ردود</option><option value="all">الكل</option></select><select id="srchField"><option value="all">جميع الحقول</option><option value="content">المحتوى</option><option value="subject">الموضوع</option><option value="name">الاسم</option></select><select id="srchOrder"><option value="relevance">ملاءمة</option><option value="newest">الأحدث</option><option value="reactions">الأكثر إعجاباً</option></select></div>
<div class="search-row"><label class="search-tag"><input type="checkbox" id="srchMedia"> وسائط</label><label class="search-tag">إعجابات ≥ <input type="text" id="srchMin" style="width:50px" value="0"></label><input type="date" id="srchFrom"><input type="date" id="srchTo"><input type="text" id="srchCountry" placeholder="SA,EG,.."></div>
<div class="search-actions"><button class="btn" id="srchGo">بحث</button><button class="btn ghost" id="srchClear">مسح</button></div>
</div>
<div id="postsContainer"></div>
<div class="load-more-wrap" id="loadMoreWrap" style="display:none"><button class="btn ghost" id="loadMoreBtn" type="button">عرض المزيد</button></div>
</div>
<div class="media-modal" id="mediaModal"><button class="modal-close" id="modalClose">✕</button><button class="modal-nav prev" id="modalPrev">‹</button><button class="modal-nav next" id="modalNext">›</button><div class="modal-media" id="modalMedia"></div><div class="modal-counter" id="modalCounter"></div></div>
<div class="edit-modal" id="editModal"><div class="edit-modal-box"><h3>✏️ تعديل</h3><input type="text" id="editSubject" placeholder="الموضوع"><textarea id="editContent" placeholder="المحتوى" style="min-height:120px"></textarea><div class="edit-actions"><button class="btn" id="editSave">حفظ</button><button class="btn ghost" id="editCancel">إلغاء</button></div></div></div>
<div class="name-modal" id="nameModal"><div class="name-modal-box"><h3>تغيير الاسم</h3><div class="name-hint" id="nameHint"></div><input type="text" id="newNameInput" placeholder="الاسم الجديد"><div class="edit-actions"><button class="btn" id="nameSave">حفظ</button><button class="btn ghost" id="nameCancel">إلغاء</button></div></div></div>
<div class="user-modal" id="userModal"><div class="user-modal-box"><button class="user-modal-close" id="userModalClose">✕</button><img class="user-modal-avatar" id="umAvatar" alt=""><h3 class="user-modal-name" id="umName"></h3><div class="user-modal-stats"><div class="stat"><span class="stat-val" id="umPosts">0</span><span class="stat-label">منشور</span></div><div class="stat"><span class="stat-val" id="umReactions">0</span><span class="stat-label">🔥</span></div><div class="stat"><span class="stat-val" id="umReplies">0</span><span class="stat-label">رد</span></div></div></div></div>
<div class="toast" id="toast"></div>
<script>
(()=>{
const ICONS={heart:'<svg viewBox="0 0 24 24"><path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"/></svg>',repeat:'<svg viewBox="0 0 24 24"><path d="M7 7h10v3l4-4-4-4v3H5v6h2V7zm10 10H7v-3l-4 4 4 4v-3h12v-6h-2v4z"/></svg>',quote:'<svg viewBox="0 0 24 24"><path d="M6 17h3l2-4V7H5v6h3zm8 0h3l2-4V7h-6v6h3z"/></svg>',trash:'<svg viewBox="0 0 24 24"><path d="M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z"/></svg>',more:'<svg viewBox="0 0 24 24"><circle cx="5" cy="12" r="2"/><circle cx="12" cy="12" r="2"/><circle cx="19" cy="12" r="2"/></svg>',play:'<svg class="play-icon" viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>',pause:'<svg class="pause-icon" viewBox="0 0 24 24" style="display:none"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>',settings:'<svg viewBox="0 0 24 24"><path d="M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10zm-6-4h2V7h4V5h-4V3h-2v6z"/></svg>'};
const DEFAULT_AVATAR='data:image/svg+xml;utf8,'+encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><rect fill="#222" width="40" height="40"/><circle cx="20" cy="15" r="7" fill="#555"/><path d="M6 40c0-8 6-13 14-13s14 5 14 13z" fill="#555"/></svg>');
const PAGE_SIZE=20;
const $=id=>document.getElementById(id);
const postsContainer=$('postsContainer'),toastEl=$('toast'),nameInput=$('nameInput'),subjectInput=$('subjectInput'),contentInput=$('contentInput'),fileInput=$('fileInput'),postBtn=$('postBtn'),mainPreview=$('mainMediaPreview'),loadMoreWrap=$('loadMoreWrap'),loadMoreBtn=$('loadMoreBtn'),avatarBtn=$('avatarBtn'),avatarInput=$('avatarInput'),avatarImg=$('avatarImg'),avatarPlaceholder=$('avatarPlaceholder'),avatarLoading=$('avatarLoading'),linkButtons=$('linkButtons'),quotePreview=$('quotePreview'),quoteHeader=$('quoteHeader'),quoteContent=$('quoteContent'),quoteThumbs=$('quoteThumbs'),quoteClose=$('quoteClose'),recordBtn=$('recordBtn'),recIndicator=$('recIndicator'),recTimer=$('recTimer'),formProcessing=$('formProcessing'),formProcessingText=$('formProcessingText'),uploadProgress=$('uploadProgress'),uploadProgressFill=$('uploadProgressFill'),scrollTopBtn=$('scrollTop'),notifBtn=$('notifBtn'),notifBadge=$('notifBadge'),searchToggle=$('searchToggle'),searchPanel=$('searchPanel'),zoomBar=$('zoomBar'),nameModal=$('nameModal'),nameHint=$('nameHint'),newNameInput=$('newNameInput');
let posts=[],page=0,hasMore=true,loading=false,pendingMedia=[],currentQuote=null,editingPostId=null;
const replyMedia=new Map();
let currentAvatar=localStorage.getItem('arq_avatar')||'';
let myCountry=localStorage.getItem('arq_country')||null;
let subscribedUsers=new Set(JSON.parse(localStorage.getItem('arq_subs')||'[]'));
let topUsers=new Set();
let zoom=parseFloat(localStorage.getItem('arq_zoom')||'1');
let searchMode=false,searchParams={};
let mediaRecorder=null,audioChunks=[],recStart=0,recTimerId=null;
let lastNotifCheck=parseInt(localStorage.getItem('arq_lastcheck')||'0');
let deviceId=localStorage.getItem('arq_device');
if(!deviceId){ deviceId=crypto.randomUUID?crypto.randomUUID():'dev-'+Date.now()+'-'+Math.random().toString(36).slice(2); localStorage.setItem('arq_device',deviceId); }
const esc=s=>String(s||'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const timeAgo=ts=>{const d=Math.floor((Date.now()-ts)/1000);if(d<60)return 'الآن';if(d<3600)return Math.floor(d/60)+' د';if(d<86400)return Math.floor(d/3600)+' س';if(d<604800)return Math.floor(d/86400)+' ي';return new Date(ts).toLocaleDateString('ar-EG',{year:'numeric',month:'short',day:'numeric'})};
const fullDate=ts=>{const d=new Date(ts);const days=['الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس','الجمعة','السبت'];return `${String(d.getDate()).padStart(2,'0')}/${String(d.getMonth()+1).padStart(2,'0')}/${String(d.getFullYear()).slice(-2)}(${days[d.getDay()]})${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}:${String(d.getSeconds()).padStart(2,'0')}`};
const fmtDur=s=>{s=Math.max(0,Math.floor(s||0));return Math.floor(s/60)+':'+String(s%60).padStart(2,'0')};
const showToast=(msg,color)=>{toastEl.textContent=msg;toastEl.style.background=color||'#ff9800';toastEl.style.color=color?'#fff':'#000';toastEl.classList.add('show');clearTimeout(toastEl._t);toastEl._t=setTimeout(()=>toastEl.classList.remove('show'),2400)};
const api=async(url,opts)=>{const r=await fetch(url,{cache:'no-store',...opts});return r.json()};
function uploadXHR(files,onProgress){
 return new Promise((resolve,reject)=>{
  const fd=new FormData();files.forEach(f=>fd.append('files[]',f));
  const xhr=new XMLHttpRequest();
  xhr.open('POST','?action=upload');
  xhr.upload.onprogress=e=>{ if(e.lengthComputable) onProgress(Math.round(e.loaded/e.total*100)); };
  xhr.onload=()=>{ try{ resolve(JSON.parse(xhr.responseText)); }catch{ reject(new Error('Parse')); } };
  xhr.onerror=()=>reject(new Error('Network'));
  xhr.send(fd);
 });
}
async function loadTopUsers(){
 try{const res=await api('?action=top_users');if(res.ok&&res.users){topUsers=new Set(res.users.map(u=>u.name));}
 document.querySelectorAll('.post-name, .reply-name, .user-modal-name').forEach(parent=>{
  const nameEl=parent.matches('[data-user]')?parent:parent.querySelector('[data-user]');
  if(!nameEl)return;
  const name=nameEl.dataset.user;
  const fire=parent.querySelector('.fire-badge');
  if(topUsers.has(name)&&!fire){nameEl.insertAdjacentHTML('beforeend','<span class="fire-badge">🔥</span>');}
  else if(!topUsers.has(name)&&fire){fire.remove();}
 });
 }catch{}
}
async function detectCountry(){ if(myCountry)return; try{const r=await fetch('https://ipapi.co/country/');const code=(await r.text()).trim().toUpperCase();if(code.length===2){myCountry=code;localStorage.setItem('arq_country',code)}}catch{} }
async function setupNotif(){ if(!('Notification' in window))return; if(Notification.permission==='default'){notifBtn.style.display='inline-block';notifBtn.onclick=async()=>{const p=await Notification.requestPermission();if(p==='granted'){notifBtn.style.display='none';showToast('✅ إشعارات مفعلة','#2e7d32');checkNotifs(true)}else showToast('⚠️ رفض','#c62828')}} else if(Notification.permission==='granted') notifBtn.style.display='none'; }
async function checkNotifs(manual){
 const myName=localStorage.getItem('arq_name');
 if(!myName)return;
 try{const res=await api(`?action=notifications&name=${encodeURIComponent(myName)}&since=${lastNotifCheck}`);
  if(res.ok&&res.notifications&&res.notifications.length>0){
   const newOnes=res.notifications.filter(n=>parseInt(n.created_at)>lastNotifCheck);
   if(newOnes.length===0)return;
   const latest=newOnes[0];
   notifBadge.textContent=`🔔 ${latest.from_name} رد عليك`;
   notifBadge.classList.add('show');
   notifBadge.onclick=()=>{gotoNotification(latest);notifBadge.classList.remove('show');};
   if(Notification.permission==='granted'){try{
    const n=new Notification('ARQOVEN',{body:`${latest.from_name} رد عليك: ${latest.content||''}`,tag:'arq'});
    n.onclick=()=>{window.focus();gotoNotification(latest);n.close()};
    setTimeout(()=>n.close(),8000);
   }catch{}}
   setTimeout(()=>notifBadge.classList.remove('show'),10000);
   lastNotifCheck=Math.max(...newOnes.map(n=>parseInt(n.created_at)));
   localStorage.setItem('arq_lastcheck',lastNotifCheck);
  }
 }catch{}
}
function gotoNotification(n){
 location.hash='#post-'+n.post_id;
 setTimeout(()=>{
  const el=document.getElementById('reply-'+n.reply_id);
  if(el){el.scrollIntoView({behavior:'smooth',block:'center'});el.classList.add('reply-flash');setTimeout(()=>el.classList.remove('reply-flash'),2000);}
 },500);
}
async function openNameChange(){
 nameModal.classList.add('show');
 newNameInput.value=localStorage.getItem('arq_name')||'';
 try{const res=await api(`?action=name_status&device_id=${encodeURIComponent(deviceId)}`);
  if(res.ok){
   if(res.can_change){ 
    nameHint.innerHTML='يمكنك تغيير اسمك الآن. بعد التغيير لن تتمكن من التغيير مجدداً قبل <strong>30 يوماً</strong>.';
    $('nameSave').disabled=false; 
   } else { 
    nameHint.innerHTML=`لا يمكنك التغيير الآن. المتبقي: <strong>${res.days_left} يوم</strong>.`;
    $('nameSave').disabled=true; 
   }
  }
 }catch{ nameHint.textContent='تعذر التحقق.'; $('nameSave').disabled=true; }
}
$('nameCancel').onclick=()=>nameModal.classList.remove('show');
nameModal.addEventListener('click',e=>{if(e.target===nameModal)nameModal.classList.remove('show')});
$('nameSave').onclick=async()=>{
 const nn=newNameInput.value.trim();
 if(!nn||nn.length<2){showToast('❌ اسم قصير','#c62828');return}
 try{const res=await api('?action=change_name',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({device_id:deviceId,new_name:nn})});
  if(res.ok){
   localStorage.setItem('arq_name',nn); nameInput.value=nn; nameModal.classList.remove('show');
   showToast('✅ تم تغيير الاسم','#2e7d32');
   await loadPosts(true);
  }
  else showToast('⚠️ '+(res.error||'خطأ'),'#c62828');
 }catch{showToast('❌ فشل','#c62828')}
};
nameInput.addEventListener('click',openNameChange);
nameInput.addEventListener('focus',e=>{e.target.blur();openNameChange();});
fileInput.addEventListener('change',async e=>{
 const files=[...e.target.files]; e.target.value='';
 if(!files.length)return;
 formProcessing.classList.add('show'); uploadProgress.classList.add('show');
 formProcessingText.textContent='جارٍ الرفع 0%'; uploadProgressFill.style.width='0%';
 try{
  const res=await uploadXHR(files,pct=>{formProcessingText.textContent=`جارٍ الرفع ${pct}%`;uploadProgressFill.style.width=pct+'%';});
  if(res.ok&&res.files){res.files.forEach(f=>{if(f.error)showToast('⚠️ '+f.error,'#c62828');else pendingMedia.push(f)});renderMainPreview()}
 }catch{showToast('❌ فشل','#c62828')}
 formProcessing.classList.remove('show'); uploadProgress.classList.remove('show');
 e.target.value='';
});
function renderMainPreview(){
 mainPreview.innerHTML='';
 pendingMedia.forEach((m,i)=>{const w=document.createElement('div');w.className='media-thumb-wrap';
  if(m.type==='video')w.innerHTML='<div class="vid-icon">▶</div>';else if(m.type==='audio')w.innerHTML='<div class="aud-icon">🎵</div>';else w.innerHTML=`<img src="${m.src}">`;
  const rm=document.createElement('button');rm.className='media-remove';rm.textContent='✕';rm.type='button';
  rm.onclick=ev=>{ev.stopPropagation();pendingMedia.splice(i,1);renderMainPreview()};w.appendChild(rm);mainPreview.appendChild(w)
 })
}
async function uploadReplyMedia(pid,files){
 const upBar=document.querySelector(`[data-reply-upload="${pid}"]`);
 if(upBar){upBar.style.display='block';upBar.querySelector('.upload-progress-fill').style.width='0%'}
 try{
  const res=await uploadXHR([...files],pct=>{if(upBar)upBar.querySelector('.upload-progress-fill').style.width=pct+'%';});
  if(res.ok&&res.files){const arr=replyMedia.get(pid)||[];res.files.forEach(f=>{if(!f.error)arr.push(f);else showToast('⚠️ '+f.error,'#c62828')});replyMedia.set(pid,arr);refreshReplyPreview(pid)}
 }catch{showToast('❌ فشل','#c62828')}
 if(upBar){upBar.style.display='none'}
}
function refreshReplyPreview(pid){
 const el=document.querySelector(`[data-reply-preview="${pid}"]`);if(!el)return;
 const arr=replyMedia.get(pid)||[];el.innerHTML='';
 arr.forEach((m,i)=>{const w=document.createElement('div');w.className='media-thumb-wrap';
  if(m.type==='video')w.innerHTML='<div class="vid-icon">▶</div>';else if(m.type==='audio')w.innerHTML='<div class="aud-icon">🎵</div>';else w.innerHTML=`<img src="${m.src}">`;
  const rm=document.createElement('button');rm.className='media-remove';rm.textContent='✕';rm.type='button';
  rm.onclick=ev=>{ev.stopPropagation();arr.splice(i,1);refreshReplyPreview(pid)};w.appendChild(rm);el.appendChild(w)
 })
}
function audioPlayerHTML(m){
 return `<div class="custom-audio" data-audio-id="${m.id}"><button class="audio-play-btn" data-audio-play="${m.id}" type="button">${ICONS.play}${ICONS.pause}</button><div class="audio-body"><div class="audio-progress-bar" data-audio-progress="${m.id}"><div class="audio-progress-fill" data-audio-fill="${m.id}"></div></div><div class="audio-info"><span data-audio-current="${m.id}">0:00</span><span data-audio-duration="${m.id}">—</span></div></div><button class="audio-settings-btn" data-audio-settings="${m.id}">${ICONS.settings}</button><div class="audio-settings-panel" data-audio-panel="${m.id}"><div class="audio-setting-row"><span>السرعة</span><select data-audio-speed="${m.id}"><option value="0.5">0.5x</option><option value="0.75">0.75x</option><option value="1" selected>1x</option><option value="1.25">1.25x</option><option value="1.5">1.5x</option><option value="2">2x</option></select></div><div class="audio-setting-row"><span>الصوت</span><input type="range" min="0" max="1" step="0.05" value="1" data-audio-vol="${m.id}"></div></div><audio src="${m.src}" preload="metadata" data-audio-el="${m.id}" crossorigin="anonymous"></audio></div>`
}
function setupAudio(){
 document.querySelectorAll('[data-audio-el]').forEach(a=>{if(a.dataset.setup)return;a.dataset.setup='1';const id=a.dataset.audioEl;
  a.addEventListener('timeupdate',()=>updAudioUI(id));a.addEventListener('loadedmetadata',()=>updAudioUI(id));
  a.addEventListener('play',()=>{pauseAllAudio(a);updAudioBtn(id,true)});a.addEventListener('pause',()=>updAudioBtn(id,false));a.addEventListener('ended',()=>updAudioBtn(id,false));
 })
}
function updAudioUI(id){const a=document.querySelector(`[data-audio-el="${id}"]`);if(!a)return;const f=document.querySelector(`[data-audio-fill="${id}"]`),c=document.querySelector(`[data-audio-current="${id}"]`),d=document.querySelector(`[data-audio-duration="${id}"]`);if(!f)return;f.style.width=a.duration?(a.currentTime/a.duration*100)+'%':'0%';if(c)c.textContent=fmtDur(a.currentTime);if(d)d.textContent=fmtDur(a.duration||0)}
function updAudioBtn(id,playing){const btn=document.querySelector(`[data-audio-play="${id}"]`);if(!btn)return;const p=btn.querySelector('.play-icon'),q=btn.querySelector('.pause-icon');if(p)p.style.display=playing?'none':'block';if(q)q.style.display=playing?'block':'none'}
function pauseAllAudio(ex){document.querySelectorAll('audio').forEach(a=>{if(a!==ex&&!a.paused)try{a.pause()}catch{}})}
function pauseAllVideos(ex){document.querySelectorAll('video').forEach(v=>{if(v!==ex&&!v.paused)try{v.pause()}catch{}});document.querySelectorAll('.media-item.playing').forEach(el=>{if(ex&&el.querySelector('video')===ex)return;el.classList.remove('playing')})}
document.addEventListener('play',e=>{if(e.target.tagName!=='VIDEO')return;pauseAllVideos(e.target);pauseAllAudio();const it=e.target.closest('.media-item');if(it)it.classList.add('playing')},true);
const mediaObs=new IntersectionObserver(en=>{en.forEach(x=>{if(!x.isIntersecting){const el=x.target;if(el.tagName==='AUDIO'){if(!el.paused)try{el.pause()}catch{}}else if(el.tagName==='VIDEO'){if(!el.paused)try{el.pause()}catch{};const it=el.closest('.media-item');if(it)it.classList.remove('playing')}}})},{threshold:0.25});
function observeMedia(){document.querySelectorAll('video,audio').forEach(m=>{mediaObs.unobserve(m);mediaObs.observe(m)})}
function cleanupMediaLoading(container){
 container.querySelectorAll('img').forEach(img=>{
  if(img.complete&&img.naturalHeight>0) img.closest('.media-item')?.classList.remove('loading');
  else{img.onload=img.onerror=()=>img.closest('.media-item')?.classList.remove('loading');setTimeout(()=>img.closest('.media-item')?.classList.remove('loading'),4000);}
 });
 container.querySelectorAll('video').forEach(v=>{
  if(v.readyState>=1) v.closest('.media-item')?.classList.remove('loading');
  else{
   v.addEventListener('loadedmetadata',()=>v.closest('.media-item')?.classList.remove('loading'));
   v.addEventListener('canplay',()=>v.closest('.media-item')?.classList.remove('loading'));
   v.addEventListener('error',()=>v.closest('.media-item')?.classList.remove('loading'));
   setTimeout(()=>v.closest('.media-item')?.classList.remove('loading'),4000);
  }
 });
}
function extractUrls(t){const m=String(t||'').match(/https?:\/\/[^\s<>"']+/g);return m?[...new Set(m)]:[]}
function extractIframe(t){const out=[];const re=/<iframe[\s\S]*?<\/iframe>/gi;let m;while((m=re.exec(t||'')))out.push(m[0]);return out}
function getEmbed(url){
 if(!url)return null;let m;
 m=url.match(/(?:youtube\.com\/(?:watch\?(?:.*&)?v=|embed\/|live\/|shorts\/)|youtu\.be\/)([a-zA-Z0-9_-]{6,})/);
 if(m)return `<div class="embed-wrap"><iframe src="https://www.youtube.com/embed/${m[1]}" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" allowfullscreen></iframe></div>`;
 m=url.match(/vimeo\.com\/(\d+)/);if(m)return `<div class="embed-wrap"><iframe src="https://player.vimeo.com/video/${m[1]}" allow="autoplay; fullscreen" allowfullscreen></iframe></div>`;
 if(/twitch\.tv\/[a-zA-Z0-9_]+\/?$/.test(url)){m=url.match(/twitch\.tv\/([a-zA-Z0-9_]+)/);if(m){const p=location.hostname;return `<div class="embed-wrap"><iframe src="https://player.twitch.tv/?channel=${m[1]}&parent=${p}&parent=localhost&muted=true" allowfullscreen></iframe></div>`}}
 if(/facebook\.com\/.+\/videos?\//.test(url)||/fb\.watch\//.test(url))return `<div class="embed-wrap"><iframe src="https://www.facebook.com/plugins/video.php?href=${encodeURIComponent(url)}&show_text=false" allowfullscreen></iframe></div>`;
 if(/soundcloud\.com\/[^\/]+\/[^\/]+/.test(url))return `<div class="embed-wrap"><iframe src="https://w.soundcloud.com/player/?url=${encodeURIComponent(url)}&color=%23ff9800&auto_play=false" allow="autoplay"></iframe></div>`;
 m=url.match(/(?:twitter\.com|x\.com)\/\w+\/status\/(\d+)/);if(m)return `<div class="embed-wrap"><iframe src="https://platform.twitter.com/embed/Tweet.html?id=${m[1]}" allowfullscreen></iframe></div>`;
 m=url.match(/streamable\.com\/([a-zA-Z0-9]+)/);if(m)return `<div class="embed-wrap"><iframe src="https://streamable.com/e/${m[1]}" allowfullscreen></iframe></div>`;
 m=url.match(/kick\.com\/([a-zA-Z0-9_]+)/);if(m&&!/kick\.com\/video\//.test(url))return `<div class="embed-wrap"><iframe src="https://player.kick.com/${m[1]}" allowfullscreen></iframe></div>`;
 return null
}
function getPlatform(url){
 if(/youtu\.?be|youtube/i.test(url))return {n:'YouTube',i:'▶',c:'#FF0000'};
 if(/(^|\/\/)(www\.)?(x\.com|twitter\.com)/i.test(url))return {n:'X',i:'𝕏',c:'#000'};
 if(/facebook|fb\.com/i.test(url))return {n:'Facebook',i:'f',c:'#1877F2'};
 if(/instagram/i.test(url))return {n:'Instagram',i:'📷',c:'#E1306C'};
 if(/tiktok/i.test(url))return {n:'TikTok',i:'♪',c:'#000'};
 if(/telegram|t\.me/i.test(url))return {n:'Telegram',i:'✈',c:'#0088cc'};
 return {n:'Link',i:'🔗',c:'#555'}
}
function platformBtns(urls){
 if(!urls.length)return '';
 const hasMore=urls.length>3;
 let html=urls.map((u,i)=>{const p=getPlatform(u);const extra=(hasMore&&i>=3)?' extra':'';return `<a class="platform-btn${extra}" href="${esc(u)}" target="_blank" rel="noopener" style="background:${p.c}"><span class="platform-icon">${p.i}</span><span>${p.n}</span></a>`}).join('');
 if(hasMore)html+=`<button class="platform-more-btn" type="button" data-links-more>⋯</button>`;
 return `<div class="platform-btns">${html}</div>`
}
function buildMediaGrid(media,pid,rid){
 if(!media?.length)return '';
 const visual=media.filter(m=>m.type!=='audio'),audio=media.filter(m=>m.type==='audio');
 let html='';
 if(visual.length){
  const c=visual.length,cls=c===1?'count-1':c===2?'count-2':c===3?'count-3':c===4?'count-4':'count-many';
  html+=`<div class="media-grid ${cls}">${visual.map(m=>`
   <div class="media-item ${m.type==='video'?'video-item':''} loading" data-idx="${media.indexOf(m)}" data-type="${m.type}" data-pid="${pid}" data-rid="${rid||''}">
    <div class="loading-circle"></div>
    ${m.type==='video'?`<video src="${m.src}" preload="metadata" playsinline></video><div class="video-play-overlay">▶</div><button class="video-close" type="button">✕</button>`:`<img src="${m.src}" alt="" loading="lazy">`}
   </div>`).join('')}</div>`
 }
 if(audio.length)html+=`<div class="audio-list">${audio.map(audioPlayerHTML).join('')}</div>`;
 return html
}
function buildReply(r,pid){
 const urls=extractUrls(r.content),ifs=extractIframe(r.content);
 const embeds=[...ifs.map(c=>`<div class="embed-wrap">${c}</div>`),...urls.map(getEmbed).filter(Boolean)];
 const txt=String(r.content||'').replace(/<iframe[\s\S]*?<\/iframe>/gi,'').trim();
 const hasVisual=r.media&&r.media.some(m=>m.type==='image'||m.type==='video');
 const fire=topUsers.has(r.name)?'<span class="fire-badge">🔥</span>':'';
 const renamed=r.renamed_from?` <span class="renamed-hint">(كان: ${esc(r.renamed_from)})</span>`:'';
 const replyToRef=r.reply_to_id?`<a class="reply-quote-ref" href="#reply-${esc(r.reply_to_id)}" data-goto-reply="${esc(r.reply_to_id)}">&gt;&gt;${esc(r.reply_to_id.slice(0,6))}</a>`:'';
 const shortId=r.id.slice(0,6);
 return `<div class="reply ${hasVisual?'':'no-media'}" data-rid="${r.id}" id="reply-${r.id}">
  <div class="reply-header">
   <img class="reply-avatar" src="${r.avatar||DEFAULT_AVATAR}" data-user="${esc(r.name)}">
   <span class="reply-name" data-user="${esc(r.name)}">${esc(r.name)}${fire}${renamed}</span>
   <span class="reply-time" title="${esc(fullDate(r.time))}">${esc(fullDate(r.time))}</span>
   <span class="reply-num">No.${shortId}</span>
  </div>
  <div class="reply-content-wrap">
   ${replyToRef}
   ${txt?`<div class="reply-content collapsed" data-text>${esc(txt)}</div><button class="show-more-btn" type="button" style="display:none">عرض المزيد</button>`:''}
   ${platformBtns(urls)}
   ${embeds.length?`<div class="embed-container">${embeds.join('')}</div>`:''}
  </div>
  ${buildMediaGrid(r.media,pid,r.id)}
  <div class="reply-actions">
   <button class="reply-action-btn" data-reply-to="${r.id}" data-reply-to-name="${esc(r.name)}" data-post-id="${pid}">رد</button>
   ${r.media&&r.media.length?`<span style="color:#444;">📎 ${r.media.length}</span>`:''}
  </div>
 </div>`
}
function buildPost(p){
 const el=document.createElement('div');el.className='post';el.dataset.id=p.id;el.dataset.layout=p.layout||'stack';el.dataset.size=p.size||'m';
 const repliesHtml=(p.replies_preview||[]).length?p.replies_preview.map(r=>buildReply(r,p.id)).join(''):`<div style="color:#3a3a3a;font-size:12px;padding:6px">لا توجد ردود بعد.</div>`;
 const urls=extractUrls(p.content),ifs=extractIframe(p.content);
 const embeds=[...ifs.map(c=>`<div class="embed-wrap">${c}</div>`),...urls.map(getEmbed).filter(Boolean)];
 const txt=String(p.content||'').replace(/<iframe[\s\S]*?<\/iframe>/gi,'').trim();
 const quotedHtml=p.quoted?`<div class="quoted-post" data-post-ref="${esc(p.quoted.id)}" title="اذهب للمنشور الأصلي"><div class="qp-header"><img src="${p.quoted.avatar||DEFAULT_AVATAR}"><span>${esc(p.quoted.name)}</span><span class="qp-time">${timeAgo(p.quoted.time)}</span></div><div class="qp-content">${esc(p.quoted.content||'')}</div>${p.quoted.media?.length?`<div class="q-thumbs">${p.quoted.media.filter(m=>m.type==='image'||m.type==='video').slice(0,6).map(m=>`<div class="q-thumb ${m.type==='video'?'video':''}"><img src="${m.type==='video'?m.thumb||'':m.src}"></div>`).join('')}</div>`:''}</div>`:'';
 const reactions=p.reactions||0,isSub=subscribedUsers.has(p.name),isOwn=p.name===(localStorage.getItem('arq_name')||'');
 const countryHtml=p.country?`<div class="more-menu-item country-item">${esc(p.country)}</div>`:'';
 const fire=topUsers.has(p.name)?'<span class="fire-badge">🔥</span>':'';
 const renamed=p.renamed_from?` <span class="renamed-hint">(كان: ${esc(p.renamed_from)})</span>`:'';
 const previewCount=(p.replies_preview||[]).length;
 el.innerHTML=`
 <div class="post-main">
  <div class="post-header"><img class="post-avatar" src="${p.avatar||DEFAULT_AVATAR}" data-user="${esc(p.name)}"><div class="post-meta"><span class="post-name" data-user="${esc(p.name)}">${esc(p.name)}${fire}${renamed}</span><span class="post-time-inline" title="${esc(fullDate(p.time))}">${timeAgo(p.time)}</span>${!isOwn?`<button class="subscribe-btn ${isSub?'subscribed':''}" data-subscribe="${esc(p.name)}" type="button">${isSub?'مُتواصَل':'تواصل'}</button>`:''}</div></div>
  ${p.subject?`<div class="post-subject">${esc(p.subject)}</div>`:''}
  ${quotedHtml}
  ${txt?`<div class="text-content collapsed" data-text>${esc(txt)}</div><button class="show-more-btn" type="button" style="display:none">عرض المزيد</button>`:''}
  ${platformBtns(urls)}
  ${buildMediaGrid(p.media,p.id,'')}
  ${embeds.length?`<div class="embed-container">${embeds.join('')}</div>`:''}
  <div class="post-actions">
   <button class="action-text-btn" data-toggle-form="${p.id}" type="button">رد</button>
   <button class="action-text-btn" data-edit="${p.id}" type="button">تعديل</button>
   <button class="action-text-btn" data-share="${p.id}" type="button">مشاركة</button>
   <div class="more-menu-wrap"><button class="more-menu-btn" data-more-menu="${p.id}" type="button">${ICONS.more}</button>
    <div class="more-menu" data-more-panel="${p.id}">
     ${countryHtml}
     <button class="more-menu-item ${p.reacted_me?'liked':''}" data-react="${p.id}" type="button">${ICONS.heart}<span>أعجبني</span><span class="mm-count">${reactions}</span></button>
     <button class="more-menu-item" data-repost="${p.id}" type="button">${ICONS.repeat}<span>إعادة نشر</span></button>
     <button class="more-menu-item" data-quote="${p.id}" type="button">${ICONS.quote}<span>اقتباس</span></button>
     <button class="more-menu-item danger" data-delete="${p.id}" type="button">${ICONS.trash}<span>حذف</span></button>
    </div>
   </div>
  </div>
 </div>
 <div class="post-replies">
  <div class="reply-form" data-pid="${p.id}">
   <div class="reply-to-indicator" data-reply-to-indicator="${p.id}">
    <span>رد على: <strong data-reply-to-name="${p.id}"></strong></span>
    <button class="close-to" data-cancel-reply-to="${p.id}" type="button">✕</button>
   </div>
   <textarea data-reply-input="${p.id}" placeholder="اكتب ردك..."></textarea>
   <div class="media-preview" data-reply-preview="${p.id}"></div>
   <div class="upload-progress" data-reply-upload="${p.id}" style="display:none"><div class="upload-progress-fill"></div></div>
   <div class="form-actions"><label class="btn ghost" for="replyFile-${p.id}">📎</label><input type="file" id="replyFile-${p.id}" data-reply-file="${p.id}" accept="image/*,video/*,audio/*" multiple style="display:none"><button class="btn" type="button" data-send-reply="${p.id}" style="margin-right:auto">إرسال</button></div>
  </div>
  <div class="replies-header">💬 الردود (${p.replies_count})</div>
  <div class="replies-list" data-pid="${p.id}">${repliesHtml}</div>
  ${p.replies_has_more?`<button class="more-replies-btn" type="button" data-more-replies="${p.id}" data-offset="${previewCount}">عرض المزيد من الردود</button>`:''}
 </div>`;
 cleanupMediaLoading(el);
 return el
}
async function loadPosts(reset){
 if(loading)return;loading=true;
 if(reset){page=0;hasMore=true;posts=[];postsContainer.innerHTML=''}
 const subs=encodeURIComponent([...subscribedUsers].join(','));
 const country=encodeURIComponent(myCountry||'');
 const url=searchMode?`?action=search&page=${page}&q=${encodeURIComponent(searchParams.q||'')}&type=${searchParams.type}&field=${searchParams.field}&order=${searchParams.order}&has_media=${searchParams.hasMedia?1:0}&min_reactions=${searchParams.minReactions||0}&from=${searchParams.from||0}&to=${searchParams.to||0}&country=${encodeURIComponent(searchParams.country||'')}`:`?action=posts&page=${page}&subs=${subs}&country=${country}`;
 try{
  const res=await api(url);
  if(res.ok&&res.posts){
   res.posts.forEach(p=>{posts.push(p);postsContainer.appendChild(buildPost(p))});
   hasMore=res.has_more;page++;
   loadMoreWrap.style.display=hasMore?'block':'none';
   if(posts.length===0)postsContainer.innerHTML='<div class="empty">لا توجد منشورات</div>';
   observeMedia();setupAudio();setupShowMore();
   if(reset)scrollToHash();
  }
 }catch{}
 loading=false
}
async function loadRepliesOffset(pid,offset){
 try{
  const res=await api(`?action=replies&post_id=${pid}&offset=${offset}`);
  return res.ok?res:null;
 }catch{return null}
}
async function refreshNewPosts(){
 if(loading||searchMode)return;
 const subs=encodeURIComponent([...subscribedUsers].join(','));
 const country=encodeURIComponent(myCountry||'');
 try{
  const res=await api(`?action=posts&page=0&subs=${subs}&country=${country}`);
  if(!res.ok||!res.posts?.length)return;
  const existingIds=new Set(posts.map(p=>p.id));
  const newPosts=res.posts.filter(p=>!existingIds.has(p.id));
  if(newPosts.length){
   const first=postsContainer.firstChild;
   newPosts.slice().reverse().forEach(p=>{posts.unshift(p);postsContainer.insertBefore(buildPost(p),first);});
   observeMedia();setupAudio();setupShowMore();
  }
 }catch{}
}
function setupShowMore(){
 document.querySelectorAll('[data-text]').forEach(el=>{
  el.classList.add('collapsed');const btn=el.nextElementSibling;if(!btn||!btn.classList.contains('show-more-btn'))return;
  requestAnimationFrame(()=>{if(el.scrollHeight>el.clientHeight+2){btn.style.display='inline';btn.onclick=()=>{el.classList.remove('collapsed');btn.style.display='none'}}else{el.classList.remove('collapsed');btn.style.display='none'}})
 })
}
postsContainer.addEventListener('click',async e=>{
 if(e.target.classList.contains('video-close')){e.stopPropagation();const it=e.target.closest('.media-item'),v=it.querySelector('video');if(v)v.pause();it.classList.remove('playing');return}
 if(e.target.classList.contains('show-more-btn')){const t=e.target.previousElementSibling;if(t){t.classList.remove('collapsed');e.target.style.display='none'}return}
 const lm=e.target.closest('[data-links-more]');if(lm){lm.closest('.platform-btns').classList.add('expanded');return}
 const qp=e.target.closest('.quoted-post[data-post-ref]');
 if(qp){
  const refId=qp.dataset.postRef;
  const target=document.querySelector(`.post[data-id="${refId}"]`);
  if(target){target.scrollIntoView({behavior:'smooth',block:'center'});target.classList.add('highlighted');setTimeout(()=>target.classList.remove('highlighted'),2000);}
  else{location.hash='#post-'+refId;}
  return;
 }
 const gotoRef=e.target.closest('[data-goto-reply]');
 if(gotoRef){e.preventDefault();const rid=gotoRef.dataset.gotoReply;const el=document.getElementById('reply-'+rid);if(el){el.scrollIntoView({behavior:'smooth',block:'center'});el.classList.add('reply-flash');setTimeout(()=>el.classList.remove('reply-flash'),1500)}return}
 const replyToBtn=e.target.closest('[data-reply-to]');
 if(replyToBtn){
  const pid=replyToBtn.dataset.postId,rid=replyToBtn.dataset.replyTo,name=replyToBtn.dataset.replyToName;
  const form=document.querySelector(`.reply-form[data-pid="${pid}"]`);
  if(form){
   form.classList.add('open');
   const ind=form.querySelector(`[data-reply-to-indicator="${pid}"]`);
   ind.classList.add('show');
   ind.querySelector(`[data-reply-to-name="${pid}"]`).textContent=name;
   form.dataset.replyToId=rid;
   form.scrollIntoView({behavior:'smooth',block:'center'});
   form.querySelector('textarea').focus();
  }
  return;
 }
 const cancelReplyTo=e.target.closest('[data-cancel-reply-to]');
 if(cancelReplyTo){
  const pid=cancelReplyTo.dataset.cancelReplyTo;
  const form=document.querySelector(`.reply-form[data-pid="${pid}"]`);
  form.querySelector(`[data-reply-to-indicator="${pid}"]`).classList.remove('show');
  form.dataset.replyToId='';
  return;
 }
 const moreBtn=e.target.closest('[data-more-menu]');
 if(moreBtn){e.stopPropagation();const panel=document.querySelector(`[data-more-panel="${moreBtn.dataset.moreMenu}"]`);const wasOpen=panel.classList.contains('show');document.querySelectorAll('.more-menu.show').forEach(m=>m.classList.remove('show'));if(!wasOpen)panel.classList.add('show');return}
 const subBtn=e.target.closest('[data-subscribe]');if(subBtn){await toggleSub(subBtn.dataset.subscribe,subBtn);return}
 const userEl=e.target.closest('[data-user]');if(userEl){await showUser(userEl.dataset.user);return}
 const reactBtn=e.target.closest('[data-react]');if(reactBtn){await doReact(reactBtn.dataset.react,reactBtn);return}
 const toggleForm=e.target.closest('[data-toggle-form]');
 if(toggleForm){
  const pid=toggleForm.dataset.toggleForm;
  const form=document.querySelector(`.reply-form[data-pid="${pid}"]`);
  if(form){
   form.classList.toggle('open');
   if(form.classList.contains('open')){
    form.querySelector('textarea').focus();
    const list=document.querySelector(`.replies-list[data-pid="${pid}"]`);
    const loaded=list.querySelectorAll('.reply').length;
    const hasMoreBtn=document.querySelector(`[data-more-replies="${pid}"]`);
    if(loaded<=2 && hasMoreBtn){
     const res=await loadRepliesOffset(pid,0);
     if(res&&res.replies){
      list.innerHTML=res.replies.map(r=>buildReply(r,pid)).join('');
      hasMoreBtn.dataset.offset=String(res.replies.length);
      if(res.has_more){hasMoreBtn.style.display='block';hasMoreBtn.textContent='عرض المزيد من الردود';}
      else hasMoreBtn.style.display='none';
      cleanupMediaLoading(list);observeMedia();setupAudio();setupShowMore();
     }
    }
   }
  }
  return;
 }
 const moreReplies=e.target.closest('[data-more-replies]');
 if(moreReplies){
  const pid=moreReplies.dataset.moreReplies;
  const off=parseInt(moreReplies.dataset.offset||'0',10);
  moreReplies.disabled=true; moreReplies.textContent='جارٍ التحميل...';
  const res=await loadRepliesOffset(pid,off);
  if(res&&res.replies){
   const list=document.querySelector(`.replies-list[data-pid="${pid}"]`);
   res.replies.forEach(r=>list.insertAdjacentHTML('beforeend',buildReply(r,pid)));
   moreReplies.dataset.offset=String(off+res.replies.length);
   if(res.has_more){moreReplies.disabled=false;moreReplies.textContent='عرض المزيد من الردود';}
   else moreReplies.style.display='none';
   cleanupMediaLoading(list);observeMedia();setupAudio();setupShowMore();
  }
  return;
 }
 const repostBtn=e.target.closest('[data-repost]');if(repostBtn){await doRepost(repostBtn.dataset.repost);return}
 const quoteBtn=e.target.closest('[data-quote]');if(quoteBtn){doQuote(quoteBtn.dataset.quote);return}
 const shareBtn=e.target.closest('[data-share]');if(shareBtn){doShare(shareBtn.dataset.share);return}
 const editBtn=e.target.closest('[data-edit]');if(editBtn){openEdit(editBtn.dataset.edit);return}
 const delBtn=e.target.closest('[data-delete]');if(delBtn){await doDelete(delBtn.dataset.delete);return}
 const sendReply=e.target.closest('[data-send-reply]');if(sendReply){await sendReplyHandler(sendReply.dataset.sendReply,sendReply);return}
 const playBtn=e.target.closest('[data-audio-play]');if(playBtn){const a=document.querySelector(`[data-audio-el="${playBtn.dataset.audioPlay}"]`);if(a){if(a.paused)a.play().catch(()=>{});else a.pause()}return}
 const prog=e.target.closest('[data-audio-progress]');if(prog){const a=document.querySelector(`[data-audio-el="${prog.dataset.audioProgress}"]`);if(a&&a.duration){const r=prog.getBoundingClientRect();const pct=Math.max(0,Math.min(1,(e.clientX-r.left)/r.width));a.currentTime=pct*a.duration}return}
 const setBtn=e.target.closest('[data-audio-settings]');if(setBtn){const p=document.querySelector(`[data-audio-panel="${setBtn.dataset.audioSettings}"]`);if(p){document.querySelectorAll('.audio-settings-panel.show').forEach(x=>{if(x!==p)x.classList.remove('show')});p.classList.toggle('show')}return}
 const mi=e.target.closest('.media-item');
 if(mi){
  const pid=mi.dataset.pid,rid=mi.dataset.rid,idx=parseInt(mi.dataset.idx,10),type=mi.dataset.type;
  const post=posts.find(p=>p.id===pid);let media;
  if(post){if(rid){const r=post.replies_preview?.find(x=>x.id===rid);media=r?.media}else media=post.media}
  if(!media)return;
  if(type==='video'){const v=mi.querySelector('video');if(v.paused){pauseAllVideos(v);pauseAllAudio();v.play().catch(()=>{});mi.classList.add('playing')}else v.pause()}
  else openGallery(media,idx)
 }
});
postsContainer.addEventListener('change',async e=>{
 const sp=e.target.closest('[data-audio-speed]');if(sp){const a=document.querySelector(`[data-audio-el="${sp.dataset.audioSpeed}"]`);if(a)a.playbackRate=parseFloat(sp.value);return}
 const rf=e.target.closest('[data-reply-file]');if(rf){await uploadReplyMedia(rf.dataset.replyFile,rf.files);rf.value='';return}
});
postsContainer.addEventListener('input',e=>{const v=e.target.closest('[data-audio-vol]');if(v){const a=document.querySelector(`[data-audio-el="${v.dataset.audioVol}"]`);if(a)a.volume=parseFloat(v.value)}});
document.addEventListener('click',e=>{
 if(!e.target.closest('.more-menu-wrap'))document.querySelectorAll('.more-menu.show').forEach(m=>m.classList.remove('show'));
 if(!e.target.closest('.custom-audio'))document.querySelectorAll('.audio-settings-panel.show').forEach(p=>p.classList.remove('show'))
});
async function sendReplyHandler(pid,btn){
 const form=document.querySelector(`.reply-form[data-pid="${pid}"]`);if(!form)return;
 const input=form.querySelector(`[data-reply-input="${pid}"]`);const content=input.value.trim();const media=(replyMedia.get(pid)||[]).slice();
 const replyTo=form.dataset.replyToId||null;
 if(!content&&!media.length){showToast('❌ فارغ','#c62828');return}
 btn.disabled=true;
 try{const res=await api('?action=create',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({parent_id:pid,reply_to_id:replyTo,name:localStorage.getItem('arq_name')||'مجهول',avatar:currentAvatar,country:myCountry,content,media,layout:'stack',size:'s',device_id:deviceId})});
  if(res.ok){
   input.value='';replyMedia.delete(pid);
   const list=document.querySelector(`.replies-list[data-pid="${pid}"]`);
   if(list)list.insertAdjacentHTML('afterbegin',buildReply(res.post,pid));
   const ind=form.querySelector(`[data-reply-to-indicator="${pid}"]`);
   ind.classList.remove('show'); form.dataset.replyToId='';
   cleanupMediaLoading(list);observeMedia();setupAudio();setupShowMore();
   showToast('✅ تم الإرسال','#2e7d32');
  }
  else showToast('⚠️ '+(res.error||'خطأ'),'#c62828')
 }catch{}
 btn.disabled=false
}
async function doReact(pid,btn){
 const fd=new FormData();fd.append('id',pid);
 try{const res=await api('?action=react',{method:'POST',body:fd});
  if(res.ok){btn.classList.toggle('liked',res.liked);btn.querySelector('.mm-count').textContent=res.reactions;const p=posts.find(x=>x.id===pid);if(p){p.reactions=res.reactions;p.reacted_me=res.liked}}
 }catch{}
}
async function doDelete(pid){
 if(!confirm('حذف نهائياً؟'))return;
 const fd=new FormData();fd.append('id',pid);
 try{const res=await api('?action=delete',{method:'POST',body:fd});if(res.ok){document.querySelector(`.post[data-id="${pid}"]`)?.remove();posts=posts.filter(p=>p.id!==pid);showToast('🗑️','#c62828')}}catch{}
}
async function doRepost(pid){
 const orig=posts.find(p=>p.id===pid);if(!orig)return;
 const res=await api('?action=create',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({name:localStorage.getItem('arq_name')||'مجهول',avatar:currentAvatar,country:myCountry,quoted:{id:orig.id,name:orig.name,avatar:orig.avatar,content:orig.content,media:orig.media,time:orig.time},layout:'stack',size:'m',device_id:deviceId})});
 if(res.ok){posts.unshift(res.post);const el=buildPost(res.post);postsContainer.insertBefore(el,postsContainer.firstChild);cleanupMediaLoading(el);observeMedia();setupAudio();setupShowMore();showToast('🔁','#2e7d32')}
 else showToast('⚠️ '+(res.error||'خطأ'),'#c62828')
}
function doQuote(pid){
 const orig=posts.find(p=>p.id===pid);if(!orig)return;
 currentQuote={id:orig.id,name:orig.name,avatar:orig.avatar,content:orig.content,media:orig.media,time:orig.time};
 quoteHeader.innerHTML=`<img src="${orig.avatar||DEFAULT_AVATAR}"><span>${esc(orig.name)}</span><span style="color:#555">${timeAgo(orig.time)}</span>`;
 quoteContent.textContent=orig.content||'';quoteThumbs.innerHTML='';quotePreview.classList.add('show');
 contentInput.focus();window.scrollTo({top:0,behavior:'smooth'})
}
quoteClose.onclick=()=>{currentQuote=null;quotePreview.classList.remove('show')};
function doShare(pid){const url=location.href.split('#')[0]+'#post-'+pid;if(navigator.clipboard)navigator.clipboard.writeText(url).then(()=>showToast('✅ نُسخ','#2e7d32')).catch(()=>showToast('⚠️','#c62828'))}
async function toggleSub(name,btn){
 const fd=new FormData();fd.append('name',name);
 try{const res=await api('?action=subscribe',{method:'POST',body:fd});
  if(res.ok){if(res.subscribed)subscribedUsers.add(name);else subscribedUsers.delete(name);localStorage.setItem('arq_subs',JSON.stringify([...subscribedUsers]));document.querySelectorAll(`[data-subscribe="${name}"]`).forEach(b=>{b.classList.toggle('subscribed',res.subscribed);b.textContent=res.subscribed?'مُتواصَل':'تواصل'});showToast(res.subscribed?'✅ أصبحت صحبة':'تم الإلغاء',res.subscribed?'#2e7d32':'#555')}
 }catch{}
}
async function showUser(name){
 if(!name)return;
 try{const res=await api(`?action=user_stats&name=${encodeURIComponent(name)}`);
  if(res.ok){
   $('umAvatar').src=res.stats.avatar||DEFAULT_AVATAR;
   const fire=topUsers.has(name)?'<span class="fire-badge">🔥</span>':'';
   $('umName').innerHTML=esc(name)+fire;
   $('umPosts').textContent=res.stats.p;$('umReactions').textContent=res.stats.r;$('umReplies').textContent=res.stats.replies;
   $('userModal').classList.add('show');
  }
 }catch{}
}
$('userModalClose').onclick=()=>$('userModal').classList.remove('show');
$('userModal').addEventListener('click',e=>{if(e.target===$('userModal'))$('userModal').classList.remove('show')});
function openEdit(pid){const p=posts.find(x=>x.id===pid);if(!p)return;editingPostId=pid;$('editSubject').value=p.subject||'';$('editContent').value=p.content||'';$('editModal').classList.add('show')}
$('editCancel').onclick=()=>{$('editModal').classList.remove('show');editingPostId=null};
$('editModal').addEventListener('click',e=>{if(e.target===$('editModal')){$('editModal').classList.remove('show');editingPostId=null}});
$('editSave').onclick=async()=>{
 if(!editingPostId)return;
 const fd=new FormData();fd.append('id',editingPostId);fd.append('subject',$('editSubject').value);fd.append('content',$('editContent').value);
 try{const res=await api('?action=edit',{method:'POST',body:fd});
  if(res.ok){const p=posts.find(x=>x.id===editingPostId);if(p){p.subject=$('editSubject').value;p.content=$('editContent').value}const el=document.querySelector(`.post[data-id="${editingPostId}"]`);if(el){const newEl=buildPost(p);el.replaceWith(newEl);cleanupMediaLoading(newEl)}observeMedia();setupAudio();setupShowMore();showToast('✅','#2e7d32')}
 }catch{}
 $('editModal').classList.remove('show');editingPostId=null
};
let galleryList=[],galleryIdx=0;
function openGallery(media,idx){if(!media?.length)return;galleryList=media.filter(m=>m.type!=='audio');galleryIdx=Math.max(0,Math.min(idx,galleryList.length-1));$('mediaModal').classList.add('show');showModalMedia(galleryIdx)}
function showModalMedia(i){pauseAllVideos();pauseAllAudio();const m=galleryList[i];if(!m)return;const box=$('modalMedia');box.innerHTML='';if(m.type==='image'){const img=document.createElement('img');img.src=m.src;box.appendChild(img)}else if(m.type==='video'){const v=document.createElement('video');v.src=m.src;v.controls=true;v.autoplay=true;v.playsInline=true;box.appendChild(v)}$('modalCounter').textContent=`${i+1} / ${galleryList.length}`;$('modalPrev').style.display=galleryList.length>1?'flex':'none';$('modalNext').style.display=galleryList.length>1?'flex':'none'}
function closeGallery(){const v=$('modalMedia').querySelector('video');if(v)v.pause();$('modalMedia').innerHTML='';$('mediaModal').classList.remove('show')}
$('modalClose').onclick=closeGallery;
$('modalPrev').onclick=()=>{if(galleryList.length<2)return;galleryIdx=(galleryIdx-1+galleryList.length)%galleryList.length;showModalMedia(galleryIdx)};
$('modalNext').onclick=()=>{if(galleryList.length<2)return;galleryIdx=(galleryIdx+1)%galleryList.length;showModalMedia(galleryIdx)};
$('mediaModal').addEventListener('click',e=>{if(e.target===$('mediaModal'))closeGallery()});
postBtn.addEventListener('click',async()=>{
 const name=nameInput.value.trim();
 if(!name){showToast('❌ الاسم إجباري','#c62828');nameInput.focus();return}
 const content=contentInput.value.trim();
 if(!content&&!pendingMedia.length&&!currentQuote){showToast('❌ أضف شيئاً','#c62828');return}
 localStorage.setItem('arq_name',name);postBtn.disabled=true;
 const visual=pendingMedia.filter(m=>m.type==='image'||m.type==='video');
 const textLen=content.length+(currentQuote?.content?.length||0);
 let size='m',layout='stack';
 if(textLen>900||visual.length>=4)size='l';
 else if(visual.length>=2)size='m';
 else if(visual.length===1&&visual[0].type==='video')size='l';
 else if(textLen<80&&!visual.length)size=Math.random()<0.6?'xs':'s';
 else if(visual.length===1&&visual[0].width&&visual[0].height){const r=visual[0].width/visual[0].height;if(r>1.5){size='l';layout='side'}else if(r<0.75)size='s'}
 if(visual.length===1&&textLen<350)layout=Math.random()<0.6?'side':'stack';
 try{const res=await api('?action=create',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({name,avatar:currentAvatar,country:myCountry,subject:subjectInput.value.trim(),content,media:pendingMedia,quoted:currentQuote,layout,size,device_id:deviceId})});
  if(res.ok){posts.unshift(res.post);const el=buildPost(res.post);postsContainer.insertBefore(el,postsContainer.firstChild);cleanupMediaLoading(el);contentInput.value='';subjectInput.value='';fileInput.value='';pendingMedia=[];renderMainPreview();currentQuote=null;quotePreview.classList.remove('show');linkButtons.innerHTML='';observeMedia();setupAudio();setupShowMore();showToast('✅','#2e7d32');loadTopUsers();}
  else showToast('⚠️ '+(res.error||'خطأ'),'#c62828')
 }catch{showToast('❌ فشل','#c62828')}
 postBtn.disabled=false
});
avatarBtn.addEventListener('click',()=>{if(avatarLoading.style.display!=='flex')avatarInput.click()});
avatarInput.addEventListener('change',async e=>{
 const f=e.target.files[0];e.target.value='';if(!f)return;
 avatarLoading.style.display='flex'; avatarLoading.textContent='0%';
 try{const res=await uploadXHR([f],pct=>{avatarLoading.textContent=pct+'%';});
  if(res.ok&&res.files[0]&&res.files[0].src){currentAvatar=res.files[0].src;localStorage.setItem('arq_avatar',currentAvatar);updateAvatar();showToast('✅','#2e7d32')}
 }catch{showToast('❌','#c62828')}
 avatarLoading.style.display='none'; e.target.value='';
});
function updateAvatar(){if(currentAvatar){avatarImg.src=currentAvatar;avatarImg.style.display='block';avatarPlaceholder.style.display='none'}else{avatarImg.style.display='none';avatarPlaceholder.style.display='block'}}
recordBtn.addEventListener('click',async()=>{
 if(mediaRecorder&&mediaRecorder.state==='recording'){mediaRecorder.stop();return}
 try{
  const stream=await navigator.mediaDevices.getUserMedia({audio:true});
  mediaRecorder=new MediaRecorder(stream);audioChunks=[];
  mediaRecorder.ondataavailable=e=>audioChunks.push(e.data);
  mediaRecorder.onstop=async()=>{
   clearInterval(recTimerId);recIndicator.classList.remove('show');recordBtn.textContent='🎤 تسجيل';recordBtn.classList.remove('recording');stream.getTracks().forEach(t=>t.stop());
   const blob=new Blob(audioChunks,{type:'audio/webm'});
   const f=new File([blob],'voice_'+Date.now()+'.webm',{type:'audio/webm'});
   try{const res=await uploadXHR([f],()=>{});if(res.ok&&res.files[0]&&res.files[0].src){res.files[0].type='audio';pendingMedia.push(res.files[0]);renderMainPreview();showToast('✅','#2e7d32')}}catch{showToast('❌','#c62828')}
  };
  mediaRecorder.start();recStart=Date.now();recordBtn.textContent='⏹ إيقاف';recordBtn.classList.add('recording');recIndicator.classList.add('show');
  recTimerId=setInterval(()=>{recTimer.textContent=fmtDur((Date.now()-recStart)/1000)},250)
 }catch{showToast('❌ ميكروفون','#c62828')}
});
contentInput.addEventListener('input',()=>{linkButtons.innerHTML=platformBtns(extractUrls(contentInput.value))});
loadMoreBtn.addEventListener('click',()=>loadPosts(false));
const zoomVal=$('zoomVal');
function applyZoom(){postsContainer.style.zoom=zoom;zoomVal.textContent=Math.round(zoom*100)+'%';localStorage.setItem('arq_zoom',zoom);setupShowMore()}
$('zoomIn').onclick=()=>{zoom=Math.min(1.8,zoom+0.1);applyZoom()};
$('zoomOut').onclick=()=>{zoom=Math.max(0.6,zoom-0.1);applyZoom()};
let lastScrollY=window.scrollY,scrollTicking=false;
window.addEventListener('scroll',()=>{
 if(!scrollTicking){
  requestAnimationFrame(()=>{
   const dy=window.scrollY-lastScrollY;
   if(dy<-5)zoomBar.classList.add('hide');else if(dy>5)zoomBar.classList.remove('hide');
   if(renderedCount()<15)scrollTopBtn.classList.remove('show');else if(window.scrollY>800)scrollTopBtn.classList.add('show');else scrollTopBtn.classList.remove('show');
   lastScrollY=window.scrollY;scrollTicking=false;
  });
  scrollTicking=true;
 }
},{passive:true});
function renderedCount(){return postsContainer.querySelectorAll('.post').length}
scrollTopBtn.onclick=()=>window.scrollTo({top:0,behavior:'smooth'});
searchToggle.onclick=()=>searchPanel.classList.toggle('show');
$('srchGo').onclick=()=>{searchMode=true;searchParams={q:$('srchQ').value.trim(),type:$('srchType').value,field:$('srchField').value,order:$('srchOrder').value,hasMedia:$('srchMedia').checked,minReactions:parseInt($('srchMin').value||'0'),from:$('srchFrom').value?new Date($('srchFrom').value).getTime():0,to:$('srchTo').value?new Date($('srchTo').value).getTime():0,country:$('srchCountry').value.trim()};loadPosts(true)};
$('srchClear').onclick=()=>{searchMode=false;searchParams={};$('srchQ').value='';$('srchMedia').checked=false;$('srchMin').value='0';$('srchFrom').value='';$('srchTo').value='';$('srchCountry').value='';loadPosts(true)};
window.addEventListener('storage',e=>{if(e.key==='arq_subs'){subscribedUsers=new Set(JSON.parse(e.newValue||'[]'));loadPosts(true)}});
window.addEventListener('hashchange',scrollToHash);
function scrollToHash(){
 const m1=location.hash.match(/^#post-(.+)$/);
 if(m1){const id=m1[1];const idx=posts.findIndex(p=>p.id===id);if(idx<0)return;setTimeout(()=>{const el=document.querySelector(`.post[data-id="${id}"]`);if(el){el.scrollIntoView({behavior:'smooth',block:'center'});el.classList.add('highlighted');setTimeout(()=>el.classList.remove('highlighted'),3500)}},150);return}
 const m2=location.hash.match(/^#reply-(.+)$/);
 if(m2){const rid=m2[1];const el=document.getElementById('reply-'+rid);if(el){el.scrollIntoView({behavior:'smooth',block:'center'});el.classList.add('reply-flash');setTimeout(()=>el.classList.remove('reply-flash'),2000)}}
}
async function init(){
 currentAvatar=localStorage.getItem('arq_avatar')||'';
 nameInput.value=localStorage.getItem('arq_name')||'';
 updateAvatar();applyZoom();
 await detectCountry();
 await setupNotif();
 await loadTopUsers();
 await loadPosts(true);
 await checkNotifs(false);
 setInterval(()=>{refreshNewPosts();checkNotifs(false);loadTopUsers()},60000);
}
init()
})();
</script>
</body>
</html>