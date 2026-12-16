///////////////////////////////////////////
//CaosBox v2.1.1 Instruments  default parameters
///////////////////////////////////////////
Tdef.defaultQuant = 1;
//
// ~cbox_b={var out=50;Out.ar(out,CaosKick.ar(0.01,0.25,1,0.25,60,64,55,1,1,0.2,0))};
~cbox_b={|out=50,att=0.01,rel=0.25|
	Out.ar(out,CaosKick.ar(
		att: att, rel: rel, modFreq: 1, modbw: 0.25,
		freq1: 60, freq2: 64, lowcutfreq: 55, gate: 1,
		amp1: 1.114, amp2: 0.2228, pan: 0
	))
};
~cbox_b2={var out=50;Out.ar(out,CaosKick2.ar(
	att: 0.01, rel: 0.7, modFreq: 2, modbw: 0.5, bw: 0.15,
	freq1: 60, freq2: 62, lowcutfreq: 45, gate: 1,
	amp: 0.119, amp2: 0.8925, pan: 0
))};
~cbox_t={var out=50;Out.ar(out,CaosSnare.ar(
	att: 0.01, rel: 0.25, highcutfreq: 360, rq: 0.25, gate: 1,
	amp1: 0.761, amp2: 0.508, pan: 0
))};
~cbox_t2={var out=50;Out.ar(out,CaosSnare2.ar(
	att: 0.01, rel: 0.16, iphase: 0.5, bw: 0.35,
	highcutfreq: 270, rq: 0.35, gate: 1,
	amp1: 1.798, amp2: 0.899, balance: 0.6, pan: 0
))};
~cbox_h={var out=50;Out.ar(out,CaosHats.ar(
	att: 0.01, rel: 0.5, highcutfreq: 8330, rq: 0.25, gate: 1,
	amp1: 0.05565, amp2: 0.00159, pan: 0
))};
~cbox_h2={var out=50;Out.ar(out,CaosHats2.ar(
	att: 0.025, rel: 0.25, highcutfreq: 6950, rq: 0.45, gate: 1,
	amp1: 1.02, amp2: 0.612, pan: 0
))};
/////////////////////////////////
//
CaosGear.new.bass(50,~cbox_mainmelody.melody(LCNE.dupOctave(Scale.minor.degrees,3),36),\seq);
CaosGear.new.bass2(50,~cbox_mainmelody.melody(LCNE.dupOctave(Scale.minor.degrees,3),48),\seq);
CaosGear.new.pad(50,~cbox_mainmelody.melody(LCNE.dupOctave(Scale.minor.degrees,4),24),\seq);
CaosGear.new.pad2(50,~cbox_mainmelody.melody(LCNE.dupOctave(Scale.minor.degrees,4),24),\seq);
CaosGear.new.chords(50,~cbox_mainmelody.melody(LCNE.dupOctave(Scale.minor.degrees,4),24),\seq);
CaosGear.new.chords2(50,~cbox_mainmelody.melody(LCNE.dupOctave(Scale.minor.degrees,4),24),\seq);
CaosGear.new.lineIn(50);
//
//DEBUG: esto se declara en la secuencia principal, buscar un mejor lugar
// ~cbox_mast=Synth(\master);
// // fx
// ~cbox_mastrev=Synth(\aux1);
// ~cbox_mastdel=Synth(\aux2);
// ~cbox_mastpit=Synth(\aux3);
// //Filtros
// ~cbox_mastlowf=Synth(\lowfilt);
// ~cbox_masthighf=Synth(\highfilt);
// ~cbox_mastbandf=Synth(\bandfilt);
// //granulador
//~cbox_grains=Synth(\granulador);