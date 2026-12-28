// Executed against extracted production methods and the actual Apple callback.
static void heldPcmParity(void) {
 for(int wave=0;wave<6;wave++)for(int spatial=0;spatial<2;spatial++) {
  RenderRig *old=rig(44100),*modern=rig(44100);
  NSMutableDictionary *legacy=[@{@"voiceId":@17,@"frequency":@440,@"volume":@.04,@"waveType":@(wave),@"attack":@8,@"release":@45,
      @"variation":@{@"seed":@123,@"ranges":@{@"volume":@[@.03,@.05],@"pitchCents":@[@(-8),@8]}}} mutableCopy];
  if(wave==5)legacy[@"waveTable"]=@[@(-1),@(-.2),@.7,@1];
  if(wave==0){legacy[@"fmRatio"]=@2;legacy[@"fmDepth"]=@1;}
  if(spatial){legacy[@"spatialX"]=@.4;legacy[@"spatialY"]=@(-.2);}
  NSMutableDictionary *current=[legacy mutableCopy];current[@"voiceId"]=[modern _allocateSoundNote:nil];
  assert([[old noteOn:legacy] boolValue]);assert(([[modern _soundHeld:@{@"operation":@"on",@"options":current}] boolValue]));
  float a[1024],b[1024];
  for(int block=0;block<32;block++) {
   if(block==4) {
    NSMutableDictionary *before=[@{@"voiceId":@17,@"volume":@.02,@"frequency":@660} mutableCopy];
    if(wave==0){before[@"fmDepth"]=@0;before[@"fmRatio"]=@1;}
    NSMutableDictionary *after=[before mutableCopy];after[@"voiceId"]=current[@"voiceId"];
    assert([[old updateNote:before] boolValue]);assert(([[modern _soundHeld:@{@"operation":@"update",@"options":after}] boolValue]));
   }
   if(block==8) {
    assert([[old noteOff:@{@"voiceId":@17}] boolValue]);
    assert(([[modern _soundHeld:@{@"operation":@"off",@"options":@{@"voiceId":current[@"voiceId"]}}] boolValue]));
   }
   int frames=block%2?257:113;render(old,frames,a,1);render(modern,frames,b,1);assert(!memcmp(a,b,(size_t)frames*2*sizeof(float)));
  }
  destroyRig(old);destroyRig(modern);
 }
}
@interface MovingSource : NSObject
@property (nonatomic, strong) NSNumber *x;
@property (nonatomic, strong) NSNumber *y;
@property (nonatomic, strong) NSNumber *rotation;
@end
@implementation MovingSource
@end

static void spatialTrackingRegression(void) {
 RenderRig *r=rig(48000);
 NSNumber *a=[r _allocateSoundNote:nil],*b=[r _allocateSoundNote:nil];
 for(NSNumber *key in @[a,b]) {
   NSMutableDictionary *options=[@{@"voiceId":key,@"frequency":@440,@"volume":@.2} mutableCopy];
   if(key==b)options[@"spatialX"]=@0;
   assert(([[r _soundHeld:@{@"operation":@"on",@"options":options}] boolValue]));
 }
 MovingSource *listener=[MovingSource new];listener.x=@0;listener.y=@0;listener.rotation=@0;
 NSNumber *generation=[r _soundRuntime:nil][@"generation"];
 NSDictionary *request=@{@"generation":generation,@"ids":@[a,b],@"source":@{@"x":@5,@"y":@0},
    @"listener":listener,@"minDistance":@0,@"maxDistance":@10,@"curve":@"quadratic",
    @"spatial":@YES,@"headingOffset":@0};
 assert([[r _soundDistance:request] boolValue]);
 float output[2048];
 for(NSNumber *angle in @[@0,@90,@180,@(NAN),@0]) {
   listener.rotation=angle;
   for(int i=0;i<3;i++)[r drainSequenceEvents];
   render(r,512,output,1);
   for(int i=0;i<2;i++) {
     SynthVoice *v=&r->voices[i];
     if(isnan(angle.doubleValue)){assert(v->live.distanceGain==0);continue;}
     assert(v->live.distanceGain==.25);
     double radians=angle.doubleValue*M_PI/180;
     if(v->held.voiceId==a.intValue)assert(fabs(v->pan-cos(radians))<1e-9);
     else {
       assert(v->spatial);
       assert(fabs([r->voicePositions[b][0] doubleValue]-cos(radians))<1e-9);
       assert(fabs([r->voicePositions[b][1] doubleValue]-sin(radians))<1e-9);
     }
   }
 }
 listener.x=@5;
 for(int i=0;i<3;i++)[r drainSequenceEvents];
 render(r,512,output,1);
 assert([r->voicePositions[b][0] doubleValue]==0 && [r->voicePositions[b][1] doubleValue]==0);
 assert(([[r _soundDistance:@{@"generation":generation,@"ids":@[a,b],@"remove":@YES}] boolValue]));
 assert(!r->distanceBindings.count);
 destroyRig(r);
}

static void distanceRegression(void) {
 RenderRig *r=rig(48000);
 NSNumber *a=[r _allocateSoundNote:nil],*b=[r _allocateSoundNote:nil];
 for(NSNumber *key in @[a,b]) {
   assert(([[r _soundHeld:@{@"operation":@"on",@"options":@{@"voiceId":key,@"frequency":@440,@"volume":@.2}}] boolValue]));
 }
 MovingSource *source=[MovingSource new];source.x=@3;source.y=@4;
 NSNumber *generation=[r _soundRuntime:nil][@"generation"];
 NSMutableDictionary *request=[@{@"generation":generation,@"ids":@[a,b],@"source":source,
    @"listener":@{@"x":@0,@"y":@0},@"minDistance":@0,@"maxDistance":@10,@"curve":@"quadratic"} mutableCopy];
 assert([[r _soundDistance:request] boolValue]);
 float output[2048];
 render(r,512,output,1);
 for(int i=0;i<2;i++)assert(r->voices[i].live.distanceGain==.25);
 request[@"ids"]=@[a,a];assert(![[r _soundDistance:request] boolValue]);
 request[@"ids"]=@[a];request[@"maxDistance"]=@0;assert(![[r _soundDistance:request] boolValue]);
 assert(r->distanceBindings.count==1);
 source.x=@6;source.y=@8;
 for(int i=0;i<3;i++)[r drainSequenceEvents];
 render(r,512,output,1);
 for(int i=0;i<2;i++)assert(r->voices[i].volume==0);
 assert(([[r _soundHeld:@{@"operation":@"update",@"generation":generation,@"options":@{@"voiceId":a,@"volume":@.1}}] boolValue]));
 assert(([[r _soundDistance:@{@"generation":generation,@"ids":@[a],@"remove":@YES}] boolValue]));
 render(r,512,output,1);
 for(int i=0;i<2;i++) {
   SynthVoice *v=&r->voices[i];
   assert(v->live.value[LIVE_VOLUME]==(v->held.voiceId==a.intValue?.1:0));
 }
 assert(([[r _soundHeld:@{@"operation":@"off",@"options":@{@"voiceId":b}}] boolValue]));
 assert(!r->distanceBindings.count);
 request[@"maxDistance"]=@10;request[@"curve"]=@"linear";
 source.x=@0;source.y=@5;
 assert([[r _soundDistance:request] boolValue]);render(r,512,output,1);
 for(int i=0;i<2;i++)if(r->voices[i].held.voiceId==a.intValue)assert(r->voices[i].live.distanceGain==.5);
 [r stopAll:nil];assert(!r->distanceBindings.count);
 assert(![[r _soundDistance:request] boolValue]);
 destroyRig(r);
}

int main(void) { @autoreleasepool {
 spatialTrackingRegression();
 distanceRegression();
 RenderRig *cold=[RenderRig new];
 assert(([cold _validateSoundOptions:@{@"kind":@"processing",@"options":@{}}]==nil));
 heldPcmParity();
 RenderRig *r=rig(48000);
 assert(([r _validateSoundOptions:@{@"kind":@"tone",@"options":@{@"volume":@.2}}]==nil));
 assert(([r _validateSoundOptions:@{@"kind":@"tone",@"options":@{@"volume":@(-1)}}]!=nil));
 assert([r _soundNoteToMidi:@"C4"].intValue==60);
 int owned=[r _allocateSoundNote:nil].intValue;assert(owned>0);
 assert([r heldIdentifier:owned]!=owned);
 assert([r _allocateSoundNote:nil].intValue!=owned);
 NSUInteger claims=r->claimedHeldIds.count;for(int i=0;i<1000;i++)assert([r _allocateSoundNote:nil].intValue>0);
 assert(r->claimedHeldIds.count==claims);
 assert([[r setVolume:@.5] boolValue]);
 assert([[r setVolume:@{@"volume":@.5}] boolValue]);
 assert(([[r _soundHeld:@{@"operation":@"on",@"options":@{@"voiceId":@(owned),@"frequency":@440,@"volume":@.02}}] boolValue]));
 float out[512];render(r,128,out,1);
 assert(([[r _soundHeld:@{@"operation":@"off",@"options":@{@"voiceId":@(owned)}}] boolValue]));
 render(r,128,out,1);
 double generation=[[r _soundRuntime:nil][@"generation"] doubleValue];
 [r invalidateSoundControls];assert([[r _soundRuntime:nil][@"generation"] doubleValue]>generation);
 destroyRig(r);
 puts("Apple Sound boundary: pure validation, signatures, owned identities, held rendering and generation PASS");
 return 0;
}}
