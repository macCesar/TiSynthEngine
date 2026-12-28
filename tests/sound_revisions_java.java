package ti.synthengine;
import org.appcelerator.kroll.KrollDict;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Map;
// Production module/contracts; only the JNI publication boundary is captured.
class SoundRevisionRegression {
 static final java.util.Set<Integer> alive=new java.util.HashSet<>();
 static final Map<Integer,Double> gains=new java.util.HashMap<>();
 static int commands, fullId;
 static double[] update;
 static int updateId, updateMask;
 static boolean capture(int type,int id,int mask,double[] values) {
  if(id==fullId)return true;
  if(type==6 && mask==4096){check(values.length==12);gains.put(id,values[1]);commands++;}
  else if(type==6){update=values.clone();updateId=id;updateMask=mask;}
  return false;
 }
 static void heldUpdates(TiSynthEngineModule m) {
  int id=m._allocateSoundNote();
  Object[] mods={d("target","fmDepth","depth",.4,"sync","quarter")};
  KrollDict options=d("voiceId",id,"frequency",440,"volume",.35,"spatialX",-.25,"spatialY",.5,
      "modulations",mods,"effectSend",.2);
  check(m._soundHeld(d("operation","update","options",options)));
  check(updateId==id && updateMask==3 && Arrays.equals(update,new double[]{
      440,.35,0,0,0,0,0,0,0,0,0,0, 1,0,2,1,.4,1,0,0,0,0,0,0, 3,-.25,.5,.2}));
  update=null;
  options.put("pan",.1);
  check(!m._soundHeld(d("operation","update","options",options)) && update==null);
  check(!m.updateNote(d("voiceId",1,"unknown",0)) && update==null);
  check(m.updateNote(d("voiceId",1,"pan",.75)));
  check(updateId==1 && updateMask==(1<<11) && Arrays.equals(update,new double[]{
      0,0,0,0,0,0,0,0,0,0,0,.75, 0,0,0,0,0,0,0,0,0,0,0,0, 0,Double.NaN,Double.NaN,Double.NaN}));
 }
 public static final class Position {
  public float x=3,y=4;
  int reads;
  public float getX(){reads++;return x;}
  public float getY(){return y;}
 }
 static void distance(TiSynthEngineModule m)throws Exception {
  int a=m._allocateSoundNote(),b=m._allocateSoundNote();
  alive.add(a);alive.add(b);
  Object generation=m._soundRuntime().get("generation");
  Position p=new Position();
  KrollDict request=d("generation",generation,"ids",new Object[]{a,b},"source",p,
      "listener",d("x",0,"y",0),"minDistance",0,"maxDistance",10,"curve","quadratic");
  Runnable poll=(Runnable)field("distancePoll").get(m);
  check(m._soundDistance(request));check(gains.get(a)==.25 && gains.get(b)==.25 && p.reads==1);
  poll.run();check(p.reads==2 && commands==2);
  request.put("ids",new Object[]{a,a});check(!m._soundDistance(request));
  request.put("ids",new Object[]{a,100});check(!m._soundDistance(request));
  request.put("ids",new Object[]{a,b});request.put("maxDistance",0);check(!m._soundDistance(request));
  request.put("maxDistance",10);
  fullId=b;p.x=6;p.y=8;poll.run();check(gains.get(a)==0 && gains.get(b)==.25);
  fullId=0;p.x=3;p.y=4;poll.run();check(gains.get(a)==.25 && gains.get(b)==.25);
  p.x=Float.NaN;poll.run();check(gains.get(a)==0 && gains.get(b)==0);
  p.x=0;p.y=0;poll.run();check(gains.get(a)==1 && gains.get(b)==1);
  request.put("curve","linear");request.put("minDistance",2);p.x=6;
  check(m._soundDistance(request));check(gains.get(a)==.5 && gains.get(b)==.5);
  check(m._soundDistance(d("generation",generation,"ids",new Object[]{a},"remove",true)));
  check(gains.get(a)==1 && gains.get(b)==.5);
  check(m._soundHeld(d("operation","off","options",d("voiceId",b))));
  check(!field("distanceScheduled").getBoolean(m));
  request.put("ids",new Object[]{a});check(m._soundDistance(request));
  alive.remove(a);poll.run();check(!field("distanceScheduled").getBoolean(m));
  request.put("ids",new Object[]{b});request.put("source",d("x",3,"y",4));
  check(m._soundDistance(request));check(!field("distanceScheduled").getBoolean(m));
  check(gains.get(b)==.625);
  request.put("generation",-1);check(!m._soundDistance(request));
  check(!m._soundHeld(d("generation",-1,"operation","update","options",d("voiceId",b,"volume",.3))));
 }
 static KrollDict d(Object... pairs){KrollDict result=new KrollDict();for(int i=0;i<pairs.length;i+=2)result.put((String)pairs[i],pairs[i+1]);return result;}
 static void check(boolean value){if(!value)throw new AssertionError();}
 static Field field(String name)throws Exception{Field f=TiSynthEngineModule.class.getDeclaredField(name);f.setAccessible(true);return f;}
 @SuppressWarnings("unchecked") public static void main(String[] args)throws Exception{
  TiSynthEngineModule m=new TiSynthEngineModule();Class<?> type=Class.forName("sun.misc.Unsafe");Field singleton=type.getDeclaredField("theUnsafe");singleton.setAccessible(true);
  SynthThread bridge=(SynthThread)type.getMethod("allocateInstance",Class.class).invoke(singleton.get(null),SynthThread.class);field("synthThread").set(m,bridge);
  Map<Integer,KrollDict> tones=(Map<Integer,KrollDict>)field("acceptedTones").get(m);
  int tone=m.repeatTone(d("frequency",440,"waveType",4,"noiseRate",1200,"lowPassHz",3000,"duration",100,"intervalMs",100));check(tone>0);
  check(m._updateSoundOptions(d("kind","repeat","options",d("toneId",tone,"frequency",660,"waveType",4,"duration",100,"intervalMs",200))));
  check(!tones.get(tone).containsKey("noiseRate")&&!tones.get(tone).containsKey("lowPassHz"));
  check(SynthThread.lastExtras[48]==tone&&SynthThread.lastExtras[49]==200&&SynthThread.lastExtras[50]==0);
  KrollDict beforeTone=tones.get(tone);double[] beforeExtras=SynthThread.lastExtras;
  check(!m._updateSoundOptions(d("kind","repeat","options",d("toneId",tone,"intervalMs",200,"volume",-1))));check(tones.get(tone)==beforeTone&&SynthThread.lastExtras==beforeExtras);
  check(m.updateTone(d("toneId",tone,"noiseRate",900)));check(m.updateTone(d("toneId",tone,"volume",.2)));check(tones.get(tone).get("noiseRate").equals(900));
  Object[] steps={d("notes",new Object[]{60}),d("notes",new Object[]{62})};
  int pattern=m.playSequence(d("timeUnit","ms","stepDuration",100,"loop",true,"voice",d("waveType",0,"fmRatio",2,"fmDepth",1,"filterType","lowpass","filterHz",1200,"modulations",new Object[]{d("wave","sine","target","filterHz","rate",1,"depth",.1)}),"steps",steps));check(pattern>0);
  KrollDict full=d("timeUnit","ms","stepDuration",100,"loop",true,"voice",d("waveType",0,"volume",.03),"steps",steps);
  KrollDict publication=d("sequenceId",pattern);publication.putAll(full);
  check(m._updateSoundOptions(d("kind","pattern","options",publication)));check(!SynthThread.lastRestart);
  check(Arrays.equals(SynthThread.lastSequence,SynthStudioContract.sequence(full,null,true,19845).packet));
  Map<Integer,SynthStudioContract.Sequence> sequences=(Map<Integer,SynthStudioContract.Sequence>)field("acceptedSequences").get(m);
  Map<String,Object> voice=(Map<String,Object>)sequences.get(pattern).options.get("voice");check(!voice.containsKey("fmRatio")&&!voice.containsKey("filterHz")&&!voice.containsKey("modulations"));
  SynthStudioContract.Sequence before=sequences.get(pattern);double[] packet=SynthThread.lastSequence;
  KrollDict wrong=new KrollDict(publication);wrong.remove("timeUnit");check(!m._updateSoundOptions(d("kind","pattern","options",wrong)));check(sequences.get(pattern)==before&&SynthThread.lastSequence==packet);
  wrong=new KrollDict(publication);wrong.put("steps",new Object[]{d("notes",new Object[]{0})});check(!m._updateSoundOptions(d("kind","pattern","options",wrong)));check(sequences.get(pattern)==before&&SynthThread.lastSequence==packet);
  check(m.updateSequence(d("sequenceId",pattern,"voice",d("filterType","lowpass","filterHz",1500))));check(m.updateSequence(d("sequenceId",pattern,"voice",d("volume",.04))));
  check(((Map<?,?>)sequences.get(pattern).options.get("voice")).get("filterHz").equals(1500));
  heldUpdates(m);
  distance(m);
  field("synthThread").set(m,null);
  System.out.println("Sound revisions Java: full packet omission, atomic invalid edits, fixed units, restartfalse, legacy merges PASS");
 }
}
