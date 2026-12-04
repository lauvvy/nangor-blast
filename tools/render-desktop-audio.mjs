import { mkdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

// Original Nangor Blast score and synthesized effects. Run with Node.js.
const output = fileURLToPath(new URL('../src/gui/resources/audio/', import.meta.url));
const sampleRate = 32_000;
const tau = 2 * Math.PI;
const hz = (note) => 440 * 2 ** ((note - 69) / 12);
const db = (level) => 10 ** (level / 20);
const attack = (time, seconds) => Math.min(1, time / seconds);
const noteEnvelope = (time, length, onset, release) =>
    Math.max(0, Math.min(1, time / onset, (length - time) / release));

function noise(seed) {
    return () => {
        seed = (Math.imul(1664525, seed) + 1013904223) >>> 0;
        return 2 * seed / 2 ** 32 - 1;
    };
}

function filterWeight(cutoff) {
    return 1 - Math.exp(-tau * cutoff / sampleRate);
}

function bandNoise(seed, lowCutoff, highCutoff) {
    const next = noise(seed);
    const lowWeight = filterWeight(lowCutoff);
    const highWeight = filterWeight(highCutoff);
    let low = 0;
    let high = 0;
    return () => {
        high += (next() - high) * highWeight;
        low += (high - low) * lowWeight;
        return high - low;
    };
}

class Mix {
    constructor(duration, stereo = false) {
        this.frames = Math.round(duration * sampleRate);
        this.left = new Float32Array(this.frames);
        this.right = stereo ? new Float32Array(this.frames) : null;
    }

    add(start, length, level, pan, sample) {
        const offset = Math.round(start * sampleRate);
        const count = Math.round(length * sampleRate);
        const left = this.right ? level * Math.cos((pan + 1) * Math.PI / 4) : level;
        const right = level * Math.sin((pan + 1) * Math.PI / 4);
        for (let index = 0; index < count; index++) {
            // Tails wrap around bar one so the loops have continuous room tone.
            const frame = (offset + index) % this.frames;
            const value = sample(index / sampleRate);
            this.left[frame] += value * left;
            if (this.right) this.right[frame] += value * right;
        }
    }

    save(name, peakDb, rmsDb = 0) {
        const channels = this.right ? [this.left, this.right] : [this.left];
        let peak = 0;
        let squares = 0;
        for (const channel of channels) {
            for (const value of channel) {
                peak = Math.max(peak, Math.abs(value));
                squares += value * value;
            }
        }
        const rms = Math.sqrt(squares / (channels.length * this.frames));
        const level = Math.min(db(peakDb) / peak, db(rmsDb) / rms);
        const bytesPerFrame = channels.length * 2;
        const dataBytes = this.frames * bytesPerFrame;
        const wav = Buffer.alloc(44 + dataBytes);
        wav.write('RIFF', 0);
        wav.writeUInt32LE(36 + dataBytes, 4);
        wav.write('WAVEfmt ', 8);
        wav.writeUInt32LE(16, 16);
        wav.writeUInt16LE(1, 20); // PCM
        wav.writeUInt16LE(channels.length, 22);
        wav.writeUInt32LE(sampleRate, 24);
        wav.writeUInt32LE(sampleRate * bytesPerFrame, 28);
        wav.writeUInt16LE(bytesPerFrame, 32);
        wav.writeUInt16LE(16, 34);
        wav.write('data', 36);
        wav.writeUInt32LE(dataBytes, 40);
        for (let frame = 0; frame < this.frames; frame++) {
            for (let channel = 0; channel < channels.length; channel++) {
                wav.writeInt16LE(Math.round(channels[channel][frame] * level * 32767),
                    44 + (frame * channels.length + channel) * 2);
            }
        }
        writeFileSync(join(output, name + '.wav'), wav);
        console.log(name, (this.frames / sampleRate).toFixed(2) + 's',
            'peak', (20 * Math.log10(peak * level)).toFixed(1) + ' dBFS',
            'RMS', (20 * Math.log10(rms * level)).toFixed(1) + ' dBFS');
    }
}

function mallet(note, length, bright = false) {
    const angle = tau * hz(note);
    return (time) => {
        const phase = angle * time;
        const wood = .88 * Math.sin(phase) * Math.exp(-5.8 * time);
        const ring = .29 * Math.sin(2.006 * phase) * Math.exp(-12 * time);
        const tap = (bright ? .24 : .10) * Math.sin(3.97 * phase) * Math.exp(-26 * time);
        return noteEnvelope(time, length, .004, .08) * (wood + ring + tap);
    };
}

function pad(note, length) {
    const angle = tau * hz(note);
    return (time) => {
        const phase = angle * time;
        const swell = .70 + .30 * Math.sin(tau * .59 * time + note);
        return noteEnvelope(time, length, .24, .42) * swell
            * (.64 * Math.sin(phase) + .22 * Math.sin(1.003 * phase)
                + .16 * Math.sin(2 * phase + .27 * Math.sin(tau * .8 * time)));
    };
}

function bass(note, length, bright) {
    const angle = tau * hz(note);
    return (time) => {
        const phase = angle * time;
        const overtones = (bright ? .50 : .23) * Math.exp(-7.5 * time);
        return noteEnvelope(time, length, .011, .065)
            * (.86 * Math.sin(phase) + overtones * (.64 * Math.sin(2 * phase) + .32 * Math.sin(3 * phase)));
    };
}

function lead(note, length) {
    const angle = tau * hz(note);
    return (time) => {
        const phase = angle * time;
        const vibrato = .12 * attack(Math.max(0, time - .15), .13) * Math.sin(tau * 5.2 * time);
        return noteEnvelope(time, length, .012, .09) * Math.exp(-2.9 * time)
            * (.72 * Math.sin(phase + vibrato + .38 * Math.exp(-4.8 * time) * Math.sin(2 * phase))
                + .19 * Math.sin(1.004 * phase) + .06 * Math.sin(4 * phase));
    };
}

function drumSweep(time, high, low, speed) {
    return Math.sin(tau * (low * time + (high - low) * (1 - Math.exp(-speed * time)) / speed));
}

function kick(length, bright) {
    return (time) => noteEnvelope(time, length, .003, .06) * Math.exp(-(bright ? 13 : 17) * time)
        * (drumSweep(time, bright ? 142 : 99, 48, 44) + .11 * Math.sin(tau * 1390 * time) * Math.exp(-140 * time));
}

function brush(length, seed, snare = false) {
    const next = noise(seed);
    let low = 0;
    let high = 0;
    return (time) => {
        const white = next();
        low += (white - low) * (snare ? .12 : .27);
        high += (white - high) * (snare ? .49 : .75);
        const grain = 1.9 * (high - low);
        const body = snare ? .28 * Math.sin(tau * 178 * time) * Math.exp(-52 * time) : 0;
        return noteEnvelope(time, length, .0025, .04) * (grain + body)
            * Math.exp(-(snare ? 20 : 35) * time);
    };
}

// Bass root followed by voices for Dm9, Fadd9, Gm7, A7sus and their turnaround.
const chords = [
    [38, 53, 57, 60, 64],
    [41, 53, 57, 60, 67],
    [43, 55, 58, 62, 65],
    [45, 55, 57, 62, 64],
    [38, 53, 57, 60, 64],
    [46, 53, 57, 62, 65],
    [43, 55, 58, 62, 65],
    [45, 52, 55, 61, 64],
];

// Beats within a bar and MIDI pitches, in two eight-bar phrases.
const melody = [
    [[0, 74], [.75, 77], [1.5, 81], [2.75, 79], [3.5, 76]],
    [[.5, 72], [1.5, 76], [2.25, 79], [3.5, 81]],
    [[0, 74], [.75, 77], [1.5, 82], [2.75, 81], [3.5, 77]],
    [[.5, 76], [1.5, 74], [2.5, 69]],
    [[0, 74], [.75, 77], [1.5, 81], [2.5, 84], [3.25, 81]],
    [[.5, 77], [1.5, 74], [2.25, 77], [3.25, 79]],
    [[0, 82], [1, 81], [1.75, 77], [2.5, 74], [3.25, 77]],
    [[.5, 76], [1.25, 73], [2.75, 69], [3.5, 73]],
    [[0, 81], [.75, 77], [1.5, 74], [2.75, 76], [3.5, 77]],
    [[.5, 79], [1.5, 81], [2.5, 84], [3.3, 79]],
    [[0, 82], [.75, 79], [2, 77], [3, 74]],
    [[.5, 76], [1.5, 81], [2.5, 79], [3.5, 76]],
    [[0, 74], [.75, 77], [1.5, 81], [2.25, 84], [3.25, 86]],
    [[.5, 82], [1.5, 81], [2.25, 77], [3.5, 74]],
    [[0, 79], [.75, 82], [1.75, 81], [2.75, 77], [3.5, 74]],
    [[.5, 76], [1.25, 73], [2, 69], [3.25, 73]],
];

function soundtrack(name, bpm, arcade) {
    const beat = 60 / bpm;
    const mix = new Mix(4 * melody.length * beat, true);
    for (let bar = 0; bar < melody.length; bar++) {
        const start = 4 * bar * beat;
        const [root, ...voices] = chords[bar % chords.length];
        const chordLength = 4 * beat + .34;
        voices.forEach((note, index) => {
            mix.add(start + .07 * index, chordLength, arcade ? .044 : .065,
                -.66 + .44 * index, pad(note, chordLength));
        });
        const bassLine = arcade ? [[0, 0], [1.5, 12], [2, 0], [3.25, 7]]
            : [[0, 0], [1.75, 7], [2.5, 12]];
        for (const [when, offset] of bassLine) {
            const length = (when === 0 ? .83 : .54) * beat;
            mix.add(start + when * beat, length, arcade ? .32 : .23, 0, bass(root + offset, length, arcade));
        }
        melody[bar].forEach(([when, note], index) => {
            const length = (index === 0 ? 1.37 : .96) * beat;
            const time = start + when * beat;
            const pan = index % 2 === 0 ? -.22 : .16;
            mix.add(time, length, arcade ? .25 : .31, pan,
                arcade ? lead(note, length) : mallet(note, length));
            mix.add(time + .75 * beat, length, arcade ? .054 : .072, -.70 - pan,
                mallet(note, length, true));
            mix.add(time + 1.5 * beat, length, .030, .72 - pan, mallet(note, length));
        });
        const arpeggio = arcade ? [0.5, 1.0, 1.75, 2.5, 3.0, 3.75] : [1, 2.75];
        arpeggio.forEach((when, index) => {
            const note = voices[(index + bar) % voices.length] + (arcade ? 12 : 0);
            mix.add(start + when * beat, .38, arcade ? .11 : .090, index % 2 === 0 ? .42 : -.52,
                mallet(note, .38, arcade));
        });
        const kickBeats = arcade ? [0, .875, 2, 2.875] : [0, 2.5];
        for (const when of kickBeats) {
            mix.add(start + when * beat, .25, arcade ? .36 : .23, 0, kick(.25, arcade));
        }
        for (const when of [1, 3]) {
            mix.add(start + when * beat, .16, arcade ? .27 : .16, -.13, brush(.16, 109 * bar + when, true));
        }
        const hatBeats = arcade ? [.5, 1.5, 2.5, 3.5, 3.75] : [.5, 1.5, 2.5, 3.5];
        hatBeats.forEach((when, index) => {
            mix.add(start + when * beat, .08, (index % 2 === 0 ? .23 : .17) * (arcade ? 1.1 : .69),
                index % 2 === 0 ? .46 : -.47, brush(.08, 87 * bar + index + 43));
        });
    }
    mix.save(name, -6, -21);
}

function effect(name, duration, peak, score) {
    const mix = new Mix(duration);
    score(mix);
    mix.save(name, peak);
}

function chirp(high, low, speed, length) {
    return (time) => noteEnvelope(time, length, .004, .031) * Math.exp(-8.4 * time)
        * drumSweep(time, high, low, speed);
}

function accent(mix, start, note, level, duration) {
    mix.add(start, duration, level, 0, mallet(note, duration, true));
}

mkdirSync(output, { recursive: true });
soundtrack('quarry-lights', 108, false);
soundtrack('ember-run', 124, true);

effect('menu-tap', .14, -5, (mix) => {
    mix.add(0, .13, .66, 0, chirp(430, 740, 37, .13));
    accent(mix, .010, 83, .22, .085);
});
effect('arena-loading', 3.25, -6, (mix) => {
    const phrases = [[62, 65, 69, 74], [67, 70, 74, 72], [69, 65, 62, 74]];
    phrases.forEach((phrase, index) => {
        const start = .045 + index;
        phrase.forEach((note, beat) => {
            accent(mix, start + .25 * beat, note, beat === 0 ? .67 : .56, .39);
        });
        mix.add(start + .65, .54, .23, 0, pad(phrase[0] - 12, .54));
    });
});
effect('footstep', .12, -6, (mix) => {
    mix.add(0, .10, .60, 0, chirp(170, 69, 65, .10));
    mix.add(.005, .10, .57, 0, brush(.10, 183));
});
effect('bomb-place', .26, -4, (mix) => {
    mix.add(0, .21, .83, 0, chirp(339, 102, 44, .21));
    accent(mix, .034, 64, .34, .19);
    mix.add(.035, .16, .26, 0, brush(.16, 526, true));
});
effect('bomb-kick', .25, -4, (mix) => {
    mix.add(0, .19, .79, 0, chirp(219, 62, 31, .19));
    mix.add(.014, .20, .88, 0, brush(.20, 224));
    accent(mix, .047, 73, .23, .17);
});
effect('bomb-blast', .98, -3, (mix) => {
    const length = .70;
    const dry = new Float32Array(Math.round(length * sampleRate));
    const crack = bandNoise(386, 720, 7200);
    const blast = bandNoise(538, 70, 1860);
    const rumble = bandNoise(353, 44, 940);
    for (let index = 0; index < dry.length; index++) {
        const time = index / sampleRate;
        const snap = 1.16 * crack() * Math.exp(-90 * time);
        const rush = 2.63 * blast() * Math.exp(-10.5 * time);
        const thump = .79 * drumSweep(time, 104, 45, 37) * Math.exp(-16 * time);
        const tail = 2.50 * rumble() * attack(time, .075) * Math.exp(-4.7 * time);
        dry[index] = noteEnvelope(time, length, .0012, .11) * (snap + rush + thump + tail);
    }
    mix.left.set(dry);

    // The quarry walls return soft copies of the impact as the rumble fades.
    const reflections = [[.031, .34, 2300], [.073, .26, 1600], [.138, .17, 1050], [.236, .12, 700]];
    for (const [delay, level, cutoff] of reflections) {
        const weight = filterWeight(cutoff);
        let reflection = 0;
        mix.add(delay, length, level, 0, (time) => {
            reflection += (dry[Math.round(time * sampleRate)] - reflection) * weight;
            return reflection;
        });
    }
});
effect('power-up', .58, -4, (mix) => {
    [74, 77, 81, 86].forEach((note, index) => accent(mix, index * .066, note, .57, .34));
    accent(mix, .226, 81, .19, .32);
});
effect('player-hurt', .23, -4, (mix) => {
    mix.add(0, .20, .78, 0, chirp(512, 118, 21, .20));
    mix.add(.014, .16, .47, 0, chirp(212, 66, 28, .16));
    mix.add(0, .14, .25, 0, brush(.14, 238, true));
});
effect('player-down', .33, -5, (mix) => {
    mix.add(0, .25, .74, 0, chirp(845, 165, 17, .25));
    mix.add(.11, .20, .45, 0, chirp(290, 75, 24, .20));
    accent(mix, .14, 48, .23, .18);
});
effect('player-respawn', .60, -5, (mix) => {
    // The next snapshot already shows the respawn. Give the life-loss sound a short lead.
    accent(mix, .132, 74, .62, .27);
    accent(mix, .194, 81, .75, .34);
    accent(mix, .267, 86, .37, .30);
    mix.add(.145, .44, .21, 0, pad(62, .44));
});
effect('hades-warning', .34, -6, (mix) => {
    mix.add(0, .144, .65, 0, chirp(368, 523, 21, .144));
    mix.add(.157, .163, .67, 0, chirp(393, 599, 24, .163));
});
const lavaWarningLength = .92;
effect('lava-warning', lavaWarningLength, -5.5, (mix) => {
    const rumble = bandNoise(619, 48, 640);
    const steam = bandNoise(721, 470, 4600);
    mix.add(0, lavaWarningLength, 1, 0, (time) => {
        const progress = time / lavaWarningLength;
        const pressure = (1.1 + 1.7 * progress) * rumble();
        const hiss = (.15 + 1.5 * progress ** 2) * steam();
        return noteEnvelope(time, lavaWarningLength, .016, .055) * (pressure + hiss);
    });

    // Bubbles arrive closer together as the lava approaches the surface.
    const bubbles = [[.012, .19, 127], [.26, .17, 146], [.45, .15, 160],
        [.60, .14, 178], [.72, .12, 195], [.81, .10, 214]];
    bubbles.forEach(([start, length, pitch], index) => {
        const pop = bandNoise(902 + index, 170, 1850);
        mix.add(start, length, .60 + index * .055, 0, (time) => {
            const bubble = .72 * drumSweep(time, pitch, 58, 25) + 1.34 * pop();
            return noteEnvelope(time, length, .007, .044) * Math.exp(-18 * time) * bubble;
        });
    });
});
effect('lava-erupt', .62, -4, (mix) => {
    mix.add(0, .33, .78, 0, chirp(124, 46, 28, .33));
    mix.add(.024, .42, .72, 0, brush(.42, 127, true));
    mix.add(.083, .28, .35, 0, chirp(350, 180, 25, .28));
    mix.add(.185, .31, .31, 0, brush(.31, 836, true));
});
function resultHorn(note, length) {
    const frequency = hz(note);
    return (time) => {
        const phase = tau * (frequency * time);
        const pulse = phase + .075 * Math.sin(tau * 5.3 * time);
        const body = .78 * Math.sin(pulse) + .36 * Math.sin(2 * pulse - .4)
            + .24 * Math.sin(3 * pulse + .7) + .13 * Math.sin(4 * pulse) + .08 * Math.sin(5 * pulse);
        return noteEnvelope(time, length, .009, .095) * (.78 + .22 * Math.exp(-5 * time)) * body;
    };
}

function resultCue(name, duration, peak, score) {
    const mix = new Mix(duration);
    score(mix);
    // Round the summed brass and drum peaks before normalizing the cue.
    for (let index = 0; index < mix.frames; index++) {
        mix.left[index] = Math.tanh(1.18 * mix.left[index]);
    }
    mix.save(name, peak);
}

resultCue('win', 7.4, -3, (mix) => {
    const melody = [
        [.025, 67, .20], [.22, 71, .21], [.41, 74, .24], [.63, 79, .62],
        [1.28, 76, .31], [1.64, 79, .34], [2.04, 83, .55], [2.64, 81, .36],
        [3.04, 74, .25], [3.25, 78, .25], [3.47, 81, .34], [3.86, 86, .66],
        [4.56, 83, .45], [5.04, 81, .30], [5.37, 86, .34], [5.76, 91, 1.38],
    ];
    melody.forEach(([start, note, length]) => {
        mix.add(start, length, start < 1.25 ? .76 : .62, 0, resultHorn(note, length));
        accent(mix, start + .012, note + 12, .21, Math.min(length, .45));
    });
    // Punch in with a major chord and finish with the whole brass stack.
    for (const [start, length, notes] of [[.018, .19, [55, 59, 62]], [5.76, 1.45, [55, 62, 67, 71]]]) {
        notes.forEach(note => mix.add(start, length, .19, 0, resultHorn(note, length)));
        const crash = bandNoise(829 + Math.round(start * 100), 1300, 6900);
        mix.add(start, .65, .31, 0,
            time => noteEnvelope(time, .65, .004, .17) * Math.exp(-7 * time) * crash());
    }
    const chords = [[.03, 1.44, [55, 59, 62]], [1.48, 1.54, [48, 55, 64]],
        [3.04, 1.48, [50, 57, 66]], [4.54, 1.21, [55, 62, 71]], [5.76, 1.62, [55, 59, 67, 74]]];
    chords.forEach(([start, length, notes]) => {
        notes.forEach(note => mix.add(start, length, .14, 0, pad(note, length)));
        const bassLength = Math.min(length, 1.05);
        mix.add(start, bassLength, .38, 0, bass(notes[0] - 12, bassLength, true));
    });
    [.018, .41, .85, 1.48, 2.22, 3.04, 3.85, 4.54, 5.29, 5.76].forEach((start, index) => {
        mix.add(start, .22, .41, 0, kick(.22, true));
        mix.add(start + .10, .22, .30, 0, brush(.22, 321 + index, true));
    });
});
function arcadePulse(note, length) {
    const frequency = hz(note);
    return (time) => {
        const phase = tau * frequency * time;
        const pulse = .77 * Math.sin(phase) + .24 * Math.sin(3 * phase)
            + .13 * Math.sin(5 * phase) + .055 * Math.sin(7 * phase);
        return noteEnvelope(time, length, .006, .035) * (.72 + .28 * Math.exp(-12 * time)) * pulse;
    };
}

resultCue('lose', 5.8, -3.2, (mix) => {
    // Short paired bleeps, a bouncing reply, then one last power-down.
    const bleeps = [
        [.04, 69, .13], [.22, 64, .23], [.61, 69, .13], [.80, 64, .24],
        [1.22, 67, .11], [1.39, 62, .19], [1.78, 67, .11], [1.95, 62, .22],
        [2.39, 66, .11], [2.55, 62, .11], [2.71, 59, .23],
        [3.23, 69, .12], [3.41, 64, .22], [3.81, 67, .12], [3.99, 62, .20],
        [4.40, 66, .13], [4.57, 64, .12], [4.75, 61, .13], [4.93, 57, .21],
    ];
    bleeps.forEach(([start, note, duration]) => {
        mix.add(start, duration, .78, 0, arcadePulse(note, duration));
    });
    const beats = [[.038, 50], [.61, 57], [1.22, 55], [1.78, 50], [2.39, 54],
        [3.23, 50], [3.81, 55], [4.40, 57], [4.93, 50]];
    beats.forEach(([start, note], index) => {
        mix.add(start, .26, .30, 0, bass(note, .26, true));
        mix.add(start, .16, index === 0 ? .45 : .29, 0, kick(.16, true));
        mix.add(start + .019, .12, .21, 0, brush(.12, 462 + index, true));
    });
    mix.add(5.25, .43, .43, 0, chirp(406, 115, 13, .43));
    mix.add(5.26, .24, .23, 0, kick(.24, false));
});
