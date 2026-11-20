# Building TiSynthEngine for Titanium apps and games

A pickup in a game might need a bright chirp that lasts a fraction of a second. A ship’s thruster has to keep sounding for as long as the player holds the control, then fade when they let go. Both are small pieces of audio, but they ask different things of an engine. One has a duration you know ahead of time. The other gets its duration from the player.

TiSynthEngine started as a native tone synthesizer for Titanium. The first version could generate tones, chords and timed patterns from JavaScript on Android and iOS. What made it worth developing further was the ability to change a sound as part of the app. A pickup could play at a different pitch each time the player advanced. A button cue could get shorter without going back to an audio editor and exporting another file. The app supplies the settings, and `ti.synthengine` generates the audio as it plays. [TiSynthEngine on GitHub](https://github.com/macCesar/TiSynthEngine)

## The first sound had to survive startup

On some Android devices, opening the audio stream while Titanium was still laying out the first window could make the first sound break up. Waiting for the screen to settle gave the app a better point to start audio. There was a harder detail underneath: during validation, an independent Oboe callback that wrote only silence could still reproduce a startup underrun. The counter was useful for investigating the stream, and a listening check was still needed to find out what a player would hear. [Troubleshooting](https://github.com/macCesar/TiSynthEngine/blob/main/documentation/troubleshooting.md) · [Audio pipeline validation](https://github.com/macCesar/TiSynthEngine/blob/main/documentation/audio-pipeline-validation.md)

Android uses Oboe and iOS uses AVAudioEngine. The two platforms share the code that shapes a sound’s envelope, filters and pitch sweeps, while each manages its own audio stream. Repetitions and patterns run on the native audio clock. JavaScript can start a repeating effect when a control is pressed and stop it when the player lets go, without scheduling every attack on a timer. [Audio engine](https://github.com/macCesar/TiSynthEngine/blob/main/documentation/audio-engine.md) · [Sound API](https://github.com/macCesar/TiSynthEngine/blob/main/documentation/sound-api.md)

## What a game asks of the engine

In Titanium Frontier, `ti.game` runs the scene and TiSynthEngine handles the sound. Frontier was also a practical test for the mix. A sound that sits at the right level in isolation can get buried when several others play at once. Gameplay tests on an Android phone and an iPad exercised those overlaps, including the part a single-note demo would miss: sounds can still be fading out when the next ones begin. [Titanium Frontier](https://apps.apple.com/us/app/titanium-frontier/id6823510800) · [Audio pipeline validation](https://github.com/macCesar/TiSynthEngine/blob/main/documentation/audio-pipeline-validation.md)

Generating the sound in the game gives it something to work with. A short effect can pan toward the side of the screen where it happened. Rapidly repeated effects can vary a little in pitch within a range you set. A sustained engine tone can change pitch as the ship accelerates, then fade when thrust ends. The game supplies the position or the current state, and the synth uses it to shape the sound. [Sound design guide](https://github.com/macCesar/TiSynthEngine/blob/main/documentation/sound-design.md) · [Native variation](https://github.com/macCesar/TiSynthEngine/blob/main/documentation/native-variation.md)

## Keeping the sound separate from the thing that plays it

As the module grew, the same sound settings could end up scattered across playback calls. In 2.0, `createSound()` gives those settings a home. An app can define a confirmation chime once and play it at a different pitch on one screen without changing how it sounds everywhere else. A game can reuse a thruster sound and keep a handle to the particular note it started, so releasing the control ends that note. That distinction matters when music, effects and interface cues are all sharing an engine. [Sound API](https://github.com/macCesar/TiSynthEngine/blob/main/documentation/sound-api.md) · [2.0 upgrade guide](https://github.com/macCesar/TiSynthEngine/blob/main/documentation/upgrade-2.0.0.md)

## Hearing what the settings do

Synth Studio is where you can slow down and listen to those choices. Pick a preset, play it on the keyboard and change the release to hear how long it takes to fade after you lift a finger. Then try the same sound as a short cue. It’s a quick way to hear why a release that feels right on a held note might be too long for a button you tap repeatedly. [Synth Studio on the App Store](https://apps.apple.com/us/app/synth-studio/id6829943444)

The module is open source. The example app is a starting point for adding a cue to an existing Titanium project, and the 2.0 packages are available for both platforms. [Example app](https://github.com/macCesar/TiSynthEngine/tree/main/example) · [Android release](https://github.com/macCesar/TiSynthEngine/releases/tag/android-2.0.0) · [iOS release](https://github.com/macCesar/TiSynthEngine/releases/tag/ios-2.0.0)
