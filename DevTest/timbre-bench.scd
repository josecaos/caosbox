// Timbre bench: render CaosPercLib and CaosBox versions with the same
// instrument, then measure them offline. Audio and scores stay in
// timbre_test/ (ignored). This file only generates the NRT scores.
(
var scriptDir, root, outDir, scoreDir, cases, defs, makeDef, file;
var ampString, groupFor, noteFor;

scriptDir = PathName(thisProcess.nowExecutingPath).parentPath;
root = scriptDir +/+ "..";
outDir = root +/+ "timbre_test";
scoreDir = outDir +/+ "score";

File.mkdir(outDir);
File.mkdir(scoreDir);

defs = IdentityDictionary.new;

makeDef = {|id, func|
	var def = SynthDef(id.asSymbol, {|out = 0, gate = 1|
		RandSeed.ir(1, 2025);
		Out.ar(out, func.value(gate))
	});
	def.add;
	defs.put(id.asSymbol, def);
};

ampString = {|value|
	if(value.isNil, { "" }, { value.asString });
};

groupFor = {|family|
	if(["kick", "kick2", "snare", "snare2", "hihats", "hihats2"].any {|item| item == family }, {
		"drums"
	}, {
		if(["bass", "bass2"].any {|item| item == family }, {
			"bass"
		}, {
			if(["pad", "pad2"].any {|item| item == family }, {
				"pads"
			}, {
				"chords"
			})
		})
	})
};

noteFor = {|family|
	if(["kick", "kick2", "snare", "snare2", "hihats", "hihats2"].any {|item| item == family }, {
		""
	}, {
		48
	})
};

cases = [
	// --- percusion ---
	(id: "kick_cpl", family: "kick", layer: "CPL", klass: "CaosKick",
		amp1: 1, amp2: 0.33, duration: 2.6,
		build: {|gate| CaosKick.ar(gate: gate) }),
	(id: "kick_cb", family: "kick", layer: "CB", klass: "CaosKick",
		amp1: 1.114, amp2: 0.2228, duration: 2.6,
		build: {|gate| CaosKick.ar(
			att: 0.01, rel: 0.25, modFreq: 1, modbw: 0.25,
			freq1: 60, freq2: 64, lowcutfreq: 55, gate: gate,
			amp1: 1.114, amp2: 0.2228, pan: 0
		) }),

	(id: "kick2_cpl", family: "kick2", layer: "CPL", klass: "CaosKick2",
		amp1: 1, amp2: 0.75, duration: 2.6,
		build: {|gate| CaosKick2.ar(gate: gate) }),
	(id: "kick2_cb", family: "kick2", layer: "CB", klass: "CaosKick2",
		amp1: 0.119, amp2: 0.8925, duration: 2.6,
		build: {|gate| CaosKick2.ar(
			att: 0.01, rel: 0.7, modFreq: 2, modbw: 0.5,
			bw: 0.15, freq1: 60, freq2: 62, lowcutfreq: 45,
			gate: gate, amp: 0.119, amp2: 0.8925, pan: 0
		) }),

	(id: "snare_cpl", family: "snare", layer: "CPL", klass: "CaosSnare",
		amp1: 1, amp2: 0.875, duration: 2.6,
		build: {|gate| CaosSnare.ar(gate: gate) }),
	(id: "snare_cb", family: "snare", layer: "CB", klass: "CaosSnare",
		amp1: 0.761, amp2: 0.508, duration: 2.6,
		build: {|gate| CaosSnare.ar(
			att: 0.01, rel: 0.25, highcutfreq: 360, rq: 0.25,
			gate: gate, amp1: 0.761, amp2: 0.508, pan: 0
		) }),

	(id: "snare2_cpl", family: "snare2", layer: "CPL", klass: "CaosSnare2",
		amp1: 1, amp2: 0.65, duration: 2.6,
		build: {|gate| CaosSnare2.ar(gate: gate) }),
	(id: "snare2_cb", family: "snare2", layer: "CB", klass: "CaosSnare2",
		amp1: 1.798, amp2: 0.899, duration: 2.6,
		build: {|gate| CaosSnare2.ar(
			att: 0.01, rel: 0.16, iphase: 0.5, bw: 0.35,
			highcutfreq: 270, rq: 0.35, gate: gate,
			amp1: 1.798, amp2: 0.899, pan: 0
		) }),

	(id: "hihats_cpl", family: "hihats", layer: "CPL", klass: "CaosHats",
		amp1: 1, amp2: 0.95, duration: 2.6,
		build: {|gate| CaosHats.ar(gate: gate) }),
	(id: "hihats_cb", family: "hihats", layer: "CB", klass: "CaosHats",
		amp1: 0.05565, amp2: 0.00159, duration: 2.6,
		build: {|gate| CaosHats.ar(
			att: 0.01, rel: 0.5, highcutfreq: 8330, rq: 0.25,
			gate: gate, amp1: 0.05565, amp2: 0.00159, pan: 0
		) }),

	(id: "hihats2_cpl", family: "hihats2", layer: "CPL", klass: "CaosHats2",
		amp1: 1, amp2: 1, duration: 2.6,
		build: {|gate| CaosHats2.ar(gate: gate) }),
	(id: "hihats2_cb", family: "hihats2", layer: "CB", klass: "CaosHats2",
		amp1: 1.02, amp2: 0.612, duration: 2.6,
		build: {|gate| CaosHats2.ar(
			att: 0.025, rel: 0.25, highcutfreq: 6950, rq: 0.45,
			gate: gate, amp1: 1.02, amp2: 0.612, pan: 0
		) }),

	// --- bajos ---
	(id: "bass_cpl", family: "bass", layer: "CPL", klass: "CaosBass",
		amp1: 1, amp2: 1, duration: 3.0,
		build: {|gate| CaosBass.ar(note: 48, gate: gate) }),
	(id: "bass_cb", family: "bass", layer: "CB", klass: "CaosBass",
		amp1: 0.844, amp2: 0.844, duration: 3.0,
		build: {|gate| CaosBass.ar(
			att: 0.01, rel: 0.5, note: 48,
			filtminf: 45, filtmaxf: 12420, filtime: 0.125,
			rq: 0.25, iphase: 0.5, gate: gate,
			amp1: 0.844, amp2: 0.844, pan: 0
		) }),

	(id: "bass2_cpl", family: "bass2", layer: "CPL", klass: "CaosBass2",
		amp1: 1, amp2: 1, duration: 3.0,
		build: {|gate| CaosBass2.ar(note: 48, gate: gate) }),
	(id: "bass2_cb", family: "bass2", layer: "CB", klass: "CaosBass2",
		amp1: 5.105, amp2: 5.105, duration: 3.0,
		build: {|gate| CaosBass2.ar(
			att: 0.01, rel: 0.5, note: 48, trig: 4,
			filtminf: 45, filtmaxf: 12420, filtime: 0.25,
			rq: 0.5, bandw: 0.5, iphase: 0.5, gate: gate,
			amp1: 5.105, amp2: 5.105, pan: 0
		) }),

	// --- pads ---
	(id: "pad_sin_cpl", family: "pad", layer: "CPL", klass: "CaosPad",
		amp1: 1, duration: 8.0,
		build: {|gate| CaosPad.ar(waveform: \sin, note: 48, gate: gate) }),
	(id: "pad_sin_cb", family: "pad", layer: "CB", klass: "CaosPad",
		amp1: 1.01, duration: 8.0,
		build: {|gate| CaosPad.ar(
			waveform: \sin, att: 0.25, rel: 1, note: 48,
			semi: 0, phase: 0, cutf: 8920, rq: 0.85,
			gate: gate, amp: 1.01, pan: 0
		) }),

	(id: "pad_tri_cpl", family: "pad", layer: "CPL", klass: "CaosPad",
		amp1: 1, duration: 8.0,
		build: {|gate| CaosPad.ar(waveform: \tri, note: 48, gate: gate) }),
	(id: "pad_tri_cb", family: "pad", layer: "CB", klass: "CaosPad",
		amp1: 1.01, duration: 8.0,
		build: {|gate| CaosPad.ar(
			waveform: \tri, att: 0.25, rel: 1, note: 48,
			semi: 0, phase: 0, cutf: 8920, rq: 0.85,
			gate: gate, amp: 1.01, pan: 0
		) }),

	(id: "pad_pulse_cpl", family: "pad", layer: "CPL", klass: "CaosPad",
		amp1: 1, duration: 8.0,
		build: {|gate| CaosPad.ar(waveform: \pulse, note: 48, gate: gate) }),
	(id: "pad_pulse_cb", family: "pad", layer: "CB", klass: "CaosPad",
		amp1: 1.01, duration: 8.0,
		build: {|gate| CaosPad.ar(
			waveform: \pulse, att: 0.25, rel: 1, note: 48,
			semi: 0, phase: 0.25, cutf: 8920, rq: 0.85,
			gate: gate, amp: 1.01, pan: 0
		) }),

	(id: "pad2_cpl", family: "pad2", layer: "CPL", klass: "CaosPad2",
		amp1: 1, amp2: 1, duration: 4.0,
		build: {|gate| CaosPad2.ar(note: 48, gate: gate) }),
	(id: "pad2_cb", family: "pad2", layer: "CB", klass: "CaosPad2",
		amp1: 1.015, amp2: 1.015, duration: 4.0,
		build: {|gate| CaosPad2.ar(
			att: 0.25, rel: 1, note: 48, maxNote: 60,
			fm: 0.125, harm: 1, gate: gate,
			amp1: 1.015, amp2: 1.015, pan: 0
		) }),

	// --- chords ---
	(id: "chords_cpl", family: "chords", layer: "CPL", klass: "CaosChords",
		amp1: 1, duration: 3.0,
		build: {|gate| CaosChords.ar(
			chord: \Mmaj7, note: 48, gate: gate
		) }),
	(id: "chords_cb", family: "chords", layer: "CB", klass: "CaosChords",
		amp1: 1, duration: 3.0,
		build: {|gate| CaosChords.ar(
			chord: \Mmaj7, att: 0.05, rel: 1, note: 48,
			iphase: 0.025, width: 0.1, cutf: 1200, rq: 0.5,
			gate: gate, amp: 1, pan: 0
		) }),

	(id: "chords2_cpl", family: "chords2", layer: "CPL",
		klass: "CaosGuitChords", amp1: 1, duration: 3.0,
		build: {|gate| CaosGuitChords.ar(
			chord: \Mmaj7, note: 48, gate: gate
		) }),
	(id: "chords2_cb", family: "chords2", layer: "CB",
		klass: "CaosGuitChords", amp1: 1.272, duration: 3.0,
		build: {|gate| CaosGuitChords.ar(
			chord: \Mmaj7, att: 0.05, rel: 1, note: 48,
			cutf: 1200, rq: 0.5, gate: gate, amp: 1.272, pan: 0
		) })
];

cases.do {|case|
	var def;
	var score = Score.new;

	makeDef.value(case[\id], case[\build]);
	def = defs[case[\id].asSymbol];

	score.add([0.0, [\d_recv, def.asBytes]]);
	score.add([0.1, [
		\s_new, case[\id].asSymbol, 1000, 0, 0,
		\out, 0, \gate, 1
	]]);
	score.add([case[\duration], [\c_set, 0, 0]]);
	score.write(scoreDir +/+ (case[\id] ++ ".osc"));
};

file = File(outDir +/+ "cases.csv", "w");
file.write("case_id,family,group,layer,class,synthdef,note,amp1,amp2,amp_ratio,duration_s\n");
cases.do {|case|
	var ratio = if(case[\amp2].notNil and: { case[\amp2] != 0 }, {
		case[\amp1] / case[\amp2]
	}, {
		nil
	});

	file.write(
		[
			case[\id], case[\family], groupFor.value(case[\family]),
			case[\layer], case[\klass], case[\id],
			noteFor.value(case[\family]), ampString.value(case[\amp1]),
			ampString.value(case[\amp2]), ampString.value(ratio),
			case[\duration]
		].collect(_.asString).join($,) ++ "\n"
	);
};
file.close;

("Timbre bench: wrote " ++ cases.size ++ " cases to " ++ outDir).postln;

0.exit;
)
