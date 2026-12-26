# compare deux captures brutes (barre du bas et voiture) ; part de points differents
use strict; my ($a,$b)=@ARGV; my @d; for my $f($a,$b){open F,'<:raw',$f or die; local $/; push @d,scalar <F>; close F}
my $n=1280*720*4; if(length($d[1])<$n){print "capture vide\n"; exit 1} my ($x,$y)=map{length($_)-$n}@d; my($t,$k)=(0,0);
for my $z([20,640,1100,712],[660,270,1240,570]){for(my $r=$z->[1];$r<$z->[3];$r+=3){for(my $c=$z->[0];$c<$z->[2];$c+=3){my $o=($r*1280+$c)*4;$t++;my @p=unpack 'C3',substr($d[0],$x+$o,3);my @q=unpack 'C3',substr($d[1],$y+$o,3);$k++ if abs($p[0]-$q[0])+abs($p[1]-$q[1])+abs($p[2]-$q[2])>40}}}
my $p=100*$k/$t; printf "%.1f %% different\n",$p; exit($p>3?1:0);
