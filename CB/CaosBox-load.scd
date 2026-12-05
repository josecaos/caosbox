//CaosBox v2.9.0 Welcome
(
Task({|i|
	var texto = "CaosBox v" ++ CaosBox.version;
	var display = texto.size*7.928571429;
	var crece=Array.new(display);
	
	i=0;
	1.yield;
	display.do{
		texto.rotate(i).post;
		i=i+1;
		0.05.wait;
	};
	
	1.do{crece.join.inform; texto.quote.inform};
	1.yield;
	1.do{"To perform soundcheck, write: CaosBox.soundcheck('white');".inform};
	1.yield;
	1.do{"To enable MIDI, write: CaosMIDI.start(true);".inform};
	1.yield;
	1.do{"CaosBox is a not-so-common Algorave/Livecoding sequencer and processor. \n Written by: https://www.mixfuckedup.net".inform};
}).play;
);

for(0,~cbox_urls.size-1,{|i|

	(~cbox_url +/+ ~cbox_urls[i]).load;

});
