// CaosBox v2.5.1 - Tests for class-level automation controls
//
// Headless: no server, no GUI. Se comprueba que el contrato de pausa alcance
// tambien las automatizaciones que no tienen boton en la GUI (filtros).

CaosTestGuiValue {
	var <value;
	var <enabled;
	var <string;

	value_ {|newValue|
		value = newValue;
		^this;
	}

	enabled_ {|newValue|
		enabled = newValue;
		^this;
	}

	string_ {|newString|
		string = newString;
		^this;
	}
}

CaosTestDelaySynth {
	var <params;
	var <calls;

	*new {
		^super.new.init;
	}

	init {
		calls = List.new;
	}

	set {|...args|
		params = args;
		calls.add(args);
		^this;
	}
}

TestCaosBox : UnitTest {

	var <automationNames;
	var <savedTracks;
	var <savedSeq;
	var <savedFxRoutes;

	setUp {

		savedTracks = ~cbox_tracks;
		savedSeq = ~cbox_seq;
		savedFxRoutes = CaosBox.fxRoutes.copy;
		CaosBox.fxRoutes.clear;
		automationNames = #[\autor, \autod, \autop, \autog, \autolpf, \autohpf, \autobpf];

		// Tdefs de prueba con los mismos nombres que usa CaosBox
		automationNames.do {|name|
			Tdef(name, { inf.do { 1.wait } }).play;
		};

	}

	tearDown {

		automationNames.do {|name| Tdef(name).stop };
		CaosMIDI.masterSyncs.clear;
		CaosTrack.clearSolos;
		CaosBox.prClearRandPatterns;
		CaosBox.fxRoutes.clear;
		savedFxRoutes.keysValuesDo {|fx, destination|
			CaosBox.fxRoutes.put(fx, destination);
		};
		~cbox_tracks = savedTracks;
		~cbox_seq = savedSeq;

	}

	test_muteAndSoloApi {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];

		this.assert(CaosBox.mute(\kick, true), "mute returns the new state");
		this.assert(track.muted, "mute reaches the track");
		this.assert(CaosBox.mute(\kick, false).not, "mute can be lifted");
		this.assert(track.muted.not, "the track follows the API");

		this.assert(CaosBox.solo(\kick, true), "solo returns the new state");
		this.assert(track.solo, "solo reaches the track");
		this.assert(CaosBox.solo(\kick, false).not, "solo can be lifted");
		this.assert(track.solo.not, "the track follows the solo API");

	}

	test_randPatternIsDestructiveAndOneShot {

		var track = CaosTrack.new(\kick, \snapshot, 8, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];

		this.assertEquals(CaosBox.randPattern(\kick, density: 1), track,
			"randPattern returns the track");
		this.assertEquals(track.indices, (0 .. 7),
			"density 1 fills every step");

		this.assertEquals(CaosBox.randPattern(\kick, density: 0), track,
			"the one-shot can run again");
		this.assert(track.isEmpty, "density 0 empties the track");

	}

	test_randPatternWorksOnMelodicGates {

		var track = CaosTrack.new(\bass, \live, 4);

		~cbox_tracks = Dictionary[\bass -> track];
		CaosBox.randPattern(\bass, density: 1);

		this.assertEquals(track.indices, (0 .. 3),
			"a melodic track receives random gates");
		this.assertEquals(track.at(0), true,
			"live steps store the gate, not an instrument");

	}

	test_randPatternClearsFlams {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.putStep(0, true);
		track.flam(0, 0.5, 1);

		CaosBox.randPattern(\kick, density: 0);

		this.assert(track.flamAt(0).isNil,
			"replacing the pattern also clears its flams");

	}

	test_randPatternValidatesItsArguments {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([0]);

		CaosBox.randPattern(\kick, density: 1.5);
		CaosBox.randPattern(\kick, density: 0.5, every: 0);
		CaosBox.randPattern(\kick, density: 0.5, every: 2.5);

		this.assertEquals(track.indices, [0],
			"invalid arguments leave the pattern untouched");

	}

	test_randPatternEveryRefreshesAtLoopBoundaries {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		CaosBox.randPattern(\kick, density: 1, every: 2);

		this.assertEquals(track.indices, (0 .. 3),
			"the first pattern is applied immediately");

		track.clear;
		CaosBox.prRandPatternLoop(nil);
		this.assert(track.isEmpty, "the first loop only counts");

		CaosBox.prRandPatternLoop(nil);
		this.assertEquals(track.indices, (0 .. 3),
			"the second loop regenerates the pattern");

	}

	test_stopRandPatternStopsTheEvolution {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		CaosBox.randPattern(\kick, density: 1, every: 1);
		CaosBox.stopRandPattern(\kick);
		track.clear;

		CaosBox.prRandPatternLoop(nil);

		this.assert(track.isEmpty, "a stopped pattern is not regenerated");

	}

	test_restorePatternReturnsToThePreviousPattern {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([0, 2]);
		track.flam(2, 0.5, 1);

		CaosBox.randPattern(\kick, density: 0);
		this.assert(track.isEmpty, "randPattern replaced the old pattern");

		CaosBox.restorePattern(\kick);

		this.assertEquals(track.indices, [0, 2],
			"restorePattern brings back the previous steps");
		this.assertEquals(track.flamAt(2)[\amount], 0.5,
			"restorePattern brings back the previous flams");

	}

	test_restorePatternKeepsTheOriginalThroughPeriodicLoops {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([0]);

		CaosBox.randPattern(\kick, density: 0, every: 1);
		CaosBox.prRandPatternLoop(nil);

		CaosBox.restorePattern(\kick);

		this.assertEquals(track.indices, [0],
			"periodic regenerations do not overwrite the saved pattern");

	}

	test_restorePatternStopsThePeriodicEvolution {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		CaosBox.randPattern(\kick, density: 1, every: 1);
		CaosBox.restorePattern(\kick);

		this.assert(track.isEmpty,
			"restorePattern brings back the original empty pattern");

		CaosBox.prRandPatternLoop(nil);

		this.assert(track.isEmpty,
			"the loop does not regenerate a restored pattern");

	}

	test_restorePatternWithoutHistoryIsSafe {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([1]);

		CaosBox.restorePattern(\kick);

		this.assertEquals(track.indices, [1],
			"without history the current pattern is untouched");

	}

	test_trackProbabilityApi {

		var track = CaosTrack.new(\bass, \live, 4);

		~cbox_tracks = Dictionary[\bass -> track];

		this.assertEquals(CaosBox.trackProbability(\bass), 1.0,
			"a new track is at 100 percent");
		this.assertEquals(CaosBox.trackProbability(\bass, 0.75), 0.75,
			"the setter returns the new chance");
		this.assertEquals(track.probability, 0.75,
			"the API reaches the track");

		CaosBox.trackProbability(\bass, 1.5);
		CaosBox.trackProbability(\bass, -0.1);

		this.assertEquals(track.probability, 0.75,
			"invalid chances leave the track untouched");

	}

	test_trackProbabilitySurvivesPatternChanges {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		CaosBox.trackProbability(\kick, 0.25);
		track.setIndices([0]);

		CaosBox.randPattern(\kick, density: 1);
		this.assertEquals(track.probability, 0.25,
			"randPattern does not change the playback chance");

		CaosBox.restorePattern(\kick);
		this.assertEquals(track.probability, 0.25,
			"restorePattern does not change the playback chance");

	}

	test_repeaterApi {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];

		this.assertEquals(CaosBox.repeater(\kick, [0, 2], 4, 1/2), track,
			"repeater returns the track");
		this.assertEquals(CaosBox.repeaterAt(\kick, 0)[\repetitions], 4);
		this.assertEquals(CaosBox.repeaterAt(\kick, 0)[\metric], 0.5);

		CaosBox.removeRepeater(\kick, [0, 2]);

		this.assert(CaosBox.repeaterAt(\kick, 0).isNil,
			"removeRepeater clears the marks");

	}

	test_repeaterValidatesMetricAndRepetitions {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];

		CaosBox.repeater(\kick, [0], 4, 0.37);
		CaosBox.repeater(\kick, [0], 17, 1);

		this.assert(CaosBox.repeaterAt(\kick, 0).isNil,
			"invalid arguments leave the step unmarked");

	}

	test_patternHistoryTracksRandomAndFill {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([0]);

		this.assert(CaosBox.hasPatternHistory(\kick).not,
			"a fresh track has no pattern history");

		CaosBox.randPattern(\kick, density: 0);
		this.assert(CaosBox.hasPatternHistory(\kick),
			"randPattern leaves something to restore");

		CaosBox.restorePattern(\kick);
		this.assert(CaosBox.hasPatternHistory(\kick).not,
			"restorePattern consumes the history");

		CaosBox.fill(\kick, density: 1);
		this.assert(CaosBox.hasPatternHistory(\kick),
			"a fill also leaves a base to restore");

		CaosBox.prRandPatternLoop(nil);
		this.assert(CaosBox.hasPatternHistory(\kick).not,
			"the automatic restore consumes the fill history");

	}

	test_fillRestoresAfterOneLoop {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([0]);

		CaosBox.fill(\kick, density: 1);
		this.assertEquals(track.indices, (0 .. 3),
			"fill replaces the pattern immediately");

		CaosBox.prRandPatternLoop(nil);

		this.assertEquals(track.indices, [0],
			"the base pattern returns after one loop");

	}

	test_fillSpansSeveralLoops {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([0]);

		CaosBox.fill(\kick, density: 1, loops: 2);

		CaosBox.prRandPatternLoop(nil);
		this.assertEquals(track.indices, (0 .. 3),
			"the fill survives the first loop");

		CaosBox.prRandPatternLoop(nil);
		this.assertEquals(track.indices, [0],
			"the base pattern returns after the second loop");

	}

	test_restorePatternCancelsFill {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([0]);

		CaosBox.fill(\kick, density: 1, loops: 4);
		CaosBox.restorePattern(\kick);

		this.assertEquals(track.indices, [0],
			"restorePattern ends the fill immediately");

		CaosBox.prRandPatternLoop(nil);
		this.assertEquals(track.indices, [0],
			"the cancelled fill does not restore again");

	}

	test_randPatternCancelsFillWithItsBase {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([0]);

		CaosBox.fill(\kick, density: 0, loops: 4);
		CaosBox.randPattern(\kick, density: 1);
		CaosBox.restorePattern(\kick);

		this.assertEquals(track.indices, [0],
			"a new random pattern keeps the fill base as its history");

	}

	test_fillCountsFullLoopsFromTheNextBoundary {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		~cbox_seq = (index: 2);// a mitad de vuelta
		track.setIndices([0]);

		CaosBox.fill(\kick, density: 1, loops: 1);

		CaosBox.prRandPatternLoop(nil);// cierra la vuelta parcial
		this.assertEquals(track.indices, (0 .. 3),
			"the partial loop does not consume the fill");

		CaosBox.prRandPatternLoop(nil);// primera vuelta completa
		this.assertEquals(track.indices, [0],
			"the base returns after a complete loop");

	}

	test_fillStopsThePeriodicEvolution {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([0]);

		CaosBox.randPattern(\kick, density: 1, every: 1);
		track.setIndices([0]);
		CaosBox.fill(\kick, density: 1, loops: 1);

		CaosBox.prRandPatternLoop(nil);
		CaosBox.prRandPatternLoop(nil);

		this.assertEquals(track.indices, [0],
			"the periodic randPattern is stopped during the fill");

	}

	test_fillValidatesItsLoops {

		var track = CaosTrack.new(\kick, \snapshot, 4, { \fn });

		~cbox_tracks = Dictionary[\kick -> track];
		track.setIndices([0]);

		CaosBox.fill(\kick, density: 1, loops: 0);

		this.assertEquals(track.indices, [0],
			"an invalid loop count leaves the pattern untouched");

	}

	test_pauseAutomationsPausesAllIncludingFilters {

		automationNames.do {|name|
			this.assert(Tdef(name).isPlaying, name.asString ++ " should be running before pause");
		};

		CaosBox.prPauseAutomations;

		automationNames.do {|name|
			this.assert(Tdef(name).isPlaying.not, name.asString ++ " should be paused");
		};

	}

	test_playSendsMidiTransportToMasterSyncs {

		var seq = CaosTestPlaySeq.new;
		var sync = CaosTestMasterSync.new;

		~cbox_seq = seq;
		CaosMIDI.masterSyncs.put(\test, sync);

		CaosBox.play;
		this.assertEquals(sync.messages[0], \start, "play manda Start");
		this.assertEquals(seq.plays, 1);

		CaosBox.pause;
		this.assertEquals(sync.messages[1], \stop, "pause manda Stop");

		CaosBox.play;
		this.assertEquals(sync.messages[2], \continue,
			"al reanudar desde pausa manda Continue");

	}

	test_fxRouteCycleValidation {

		var routes = Dictionary[
			\pitch -> \delay,
			\delay -> \reverb,
			\reverb -> \grains
		];

		this.assert(CaosBox.prFxRouteWouldCycle(\grains, \pitch, routes),
			"reverb -> grains -> pitch cierra el ciclo");
		this.assert(CaosBox.prFxRouteWouldCycle(\grains, \delay, routes),
			"un salto largo tambien se detecta");
		this.assert(CaosBox.prFxRouteWouldCycle(\grains, \grains, routes),
			"self-routing es ciclo");
		this.assert(CaosBox.prFxRouteWouldCycle(\pitch, \master, routes).not,
			"master es terminal");

	}

	test_fxRouteDefaultsAndNames {

		this.assertEquals(CaosBox.fxRoute(\pitch), \master,
			"sin ruta explicita, el FX va a master");
		this.assert(CaosBox.fxRoute(\pitch, \pitch).isNil,
			"self-routing devuelve nil");
		this.assert(CaosBox.fxRoute(\notAnFx, \master).isNil,
			"un FX desconocido devuelve nil");
		this.assertEquals(CaosBox.fxNames.size, 7);
		this.assertEquals(CaosBox.fxDestinations.size, 8);
		this.assert(CaosBox.fxDestinations.includes(\master));
		this.assert(CaosBox.fxDestinations.includes(\grains));

	}

	test_fileNameFormat {

		var name = CaosBox.fileName("loop", 126);
		var history = CaosBox.fileName("history", 126, ".scd");
		var token = CaosBox.fileToken;
		var themed;

		this.assert(name.beginsWith("loop-caosbox_"));
		this.assert(name.endsWith(".aiff"));
		this.assert(name.find("-126_bpm-").notNil,
			"el BPM va sin fraccion y con sufijo _bpm");
		this.assert(history.beginsWith("history-caosbox_"));
		this.assert(history.endsWith(".scd"));
		this.assert(token.size >= 2 and: { token.size <= 8 },
			"el token tiene entre 2 y 8 caracteres");

		CaosBox.setNamePrefix("demo");
		CaosBox.setNameSuffix("glitch");
		themed = CaosBox.fileName("loop", 126);
		this.assert(themed.find("caosbox_demo_").notNil);
		this.assert(themed.find("-glitch-126_bpm-").notNil);
		CaosBox.setNamePrefix(nil);
		CaosBox.setNameSuffix(nil);

	}

	test_delayRanges {

		this.assertEquals(CaosBox.delayTimeMin, 0.005);
		this.assertEquals(CaosBox.delayTimeMax, 8.0,
			"el buffer alcanza figuras largas");
		this.assertEquals(CaosBox.delayDecayMax, 4.0,
			"delfeed es decay time en segundos");
		this.assertEquals(CaosBox.delayDivisionIndex, 2,
			"1/4 es el default");
		this.assertEquals(CaosBox.delayDivisionLabels.last, "Free");
		this.assertEquals(CaosBox.delayDivisionBeats[3], 2/3,
			"1/4T son dos tercios de negra");

	}

	test_delaySyncQuantizesToNearestDivision {

		this.assertEquals(CaosBox.delayNearestDivision(0.5, 2.0), 2,
			"0.5 s a 120 BPM es 1/4");
		this.assertEquals(CaosBox.delayNearestDivision(0.25, 2.0), 4,
			"0.25 s a 120 BPM es 1/8");

	}

	test_delaySecondsUsesTempoClockUnits {

		var oldDivision = CaosBox.delayDivisionIndex;

		CaosBox.delayDivisionIndex = 2;
		this.assertEquals(CaosBox.delaySeconds(2.0), 0.5,
			"1/4 a 2 beats por segundo dura 0.5 s");
		this.assertEquals(CaosBox.delaySeconds(1.0), 1.0,
			"1/4 a 1 beat por segundo dura 1 s");

		CaosBox.delayDivisionIndex = oldDivision;

	}

	test_delayDivisionUpdatesGui {

		var saved = [~cbox_bott, ~cbox_numt, ~cbox_auxtfader];
		var oldDivision = CaosBox.delayDivisionIndex;
		var oldTempo = TempoClock.default.tempo;
		var button = CaosTestGuiValue.new;
		var numt = CaosTestGuiValue.new;
		var timeFader = CaosTestGuiValue.new;

		TempoClock.default.tempo = 2.0;
		~cbox_bott = button;
		~cbox_numt = numt;
		~cbox_auxtfader = timeFader;

		CaosBox.delaySetDivision(2, 2.0);
		CaosBox.delayUpdateGui;

		this.assertEquals(button.value, 2);
		this.assert(numt.enabled.not, "en metrico el numbox no se edita");
		this.assertEquals(numt.string, "1/4");
		this.assert(timeFader.enabled.not, "el fader libre se deshabilita");
		this.assertEquals(timeFader.value, 0.5 / CaosBox.delayTimeMax,
			"el fader refleja el tiempo metrico");

		CaosBox.delaySetDivision(CaosBox.delayDivisionLabels.size - 1, 2.0);
		CaosBox.delayUpdateGui;

		this.assert(numt.enabled, "Free vuelve a habilitar el numbox");
		this.assert(timeFader.enabled, "Free vuelve a habilitar el fader");
		this.assertEquals(numt.value, 0, "Free arranca en cero");
		this.assertEquals(button.value, CaosBox.delayDivisionLabels.size - 1);

		CaosBox.delaySetDivision(oldDivision, 2.0);
		~cbox_bott = saved[0];
		~cbox_numt = saved[1];
		~cbox_auxtfader = saved[2];
		TempoClock.default.tempo = oldTempo;

	}

	test_delayUpdateFollowsTempo {

		var saved = ~cbox_mastdel;
		var oldDivision = CaosBox.delayDivisionIndex;
		var synth = CaosTestDelaySynth.new;

		~cbox_mastdel = synth;
		CaosBox.delaySetDivision(2, 2.0);
		CaosBox.delayUpdate(1.0);

		this.assertEquals(synth.params, [\deltime, 1.0],
			"un 1/4 a 60 BPM dura un segundo");

		CaosBox.delaySetDivision(oldDivision, 2.0);
		~cbox_mastdel = saved;

	}

	test_delayFxSetsNormalizedValues {

		var saved = [~cbox_numt, ~cbox_auxtfader, ~cbox_numf, ~cbox_auxffader, ~cbox_mastdel];
		var oldDivision = CaosBox.delayDivisionIndex;
		var numt = CaosTestGuiValue.new;
		var timeFader = CaosTestGuiValue.new;
		var numf = CaosTestGuiValue.new;
		var feedFader = CaosTestGuiValue.new;
		var synth = CaosTestDelaySynth.new;

		Tdef(\autod).stop;
		~cbox_numt = numt;
		~cbox_auxtfader = timeFader;
		~cbox_numf = numf;
		~cbox_auxffader = feedFader;
		~cbox_mastdel = synth;

		CaosBox.delaySetDivision(CaosBox.delayDivisionLabels.size - 1, 2.0);
		this.assertEquals(CaosBox.fx(\delay, 0.5, 1.0), "Delay Parameters, Seted");
		CaosBox.delayUpdateGui;

		this.assertEquals(numt.value, 0.5);
		this.assertEquals(timeFader.value, 0.5 / CaosBox.delayTimeMax,
			"el fader libre se normaliza a 0..1");
		this.assertEquals(numf.value, 1.0);
		this.assertEquals(feedFader.value, 0.25,
			"el fader de decay se normaliza a 0..1");
		this.assert(synth.calls.any {|call| call == [\deltime, 0.5] },
			"la API manda el tiempo libre al Synth");
		this.assert(synth.calls.any {|call| call == [\delfeed, 1.0] },
			"la API manda el decay al Synth");

		this.assert(CaosBox.fx(\delay, 0.5, 5.0).isString,
			"un decay fuera de rango se rechaza");

		CaosBox.delaySetDivision(oldDivision, 2.0);
		~cbox_numt = saved[0];
		~cbox_auxtfader = saved[1];
		~cbox_numf = saved[2];
		~cbox_auxffader = saved[3];
		~cbox_mastdel = saved[4];

	}

	test_fxTopologicalOrder {

		var routes = Dictionary[
			\reverb -> \delay,
			\delay -> \pitch,
			\pitch -> \grains
		];
		var order = CaosBox.prFxOrder(routes);

		this.assertEquals(order.size, CaosBox.fxNames.size,
			"el orden incluye todos los FX");
		this.assert(order.indexOf(\reverb) < order.indexOf(\delay),
			"reverb queda antes que delay");
		this.assert(order.indexOf(\delay) < order.indexOf(\pitch),
			"delay queda antes que pitch");
		this.assert(order.indexOf(\pitch) < order.indexOf(\grains),
			"pitch queda antes que grains");

		this.assert(CaosBox.prFxOrder(Dictionary.new).notNil,
			"sin rutas tambien hay orden");

		this.assert(CaosBox.prFxOrder(Dictionary[
			\pitch -> \delay,
			\delay -> \pitch
		]).isNil, "un ciclo no devuelve orden");

	}

}

// Secuenciador falso para probar el transporte de CaosBox
CaosTestPlaySeq {

	var <isPlaying = false;
	var <paused = false;
	var <plays = 0;

	*new { ^super.new.init }

	init { ^this }

	play {

		plays = plays + 1;
		isPlaying = true;
		paused = false;
		^this;

	}

	pause {

		isPlaying = false;
		paused = true;
		^this;

	}

}

// Tap de clock falso: solo registra el transporte
CaosTestMasterSync {

	var <messages;
	var <hasStarted = false;

	*new { ^super.new.init }

	init {

		messages = List.new;
		^this;

	}

	sendStart {

		messages.add(\start);
		hasStarted = true;
		^this;

	}

	sendContinue {

		messages.add(\continue);
		hasStarted = true;
		^this;

	}

	sendStop { messages.add(\stop); ^this }

}
