# vraies phrases GPS : nmea.sh secondes cap altitude(m, mer) variation(m/s) ecart_geoide(m) ; 50 km/h
. "$(dirname "$0")/commun.sh"
for i in $(seq 0 $1); do
 l=$(awk -v i=$i -v c=$2 -v a=$3 -v v=$4 -v g=${5:-45} 'function x(a,b, r,p){r=0;p=1;while(a||b){if((a%2)!=(b%2))r+=p;a=int(a/2);b=int(b/2);p*=2}return r}
 function k(s, n,j,h){h=0;for(j=1;j<=length(s);j++)h=x(h,index(T,substr(s,j,1))+31);return sprintf("$%s*%02X",s,h)}
 BEGIN{for(j=32;j<127;j++)T=T sprintf("%c",j);t=strftime("%H%M%S",systime(),1);d=strftime("%d%m%y",systime(),1);m=13.9*i;p=c*3.14159265/180;la=33.57+m*cos(p)/111000;lo=7.60-m*sin(p)/92000;
 A=sprintf("%02d%07.4f,N,%03d%07.4f,W",int(la),(la-int(la))*60,int(lo),(lo-int(lo))*60);
 print k("GPGGA," t "," A ",1,09,0.9," sprintf("%.1f",a+v*i) ",M," g ".0,M,,"); print k("GPRMC," t ",A," A ",27.0," sprintf("%05.1f",c) "," d ",000.0,W")}')
 $A emu geo fix $(awk -v i=$i -v c=$2 -v a=$3 -v v=$4 'BEGIN{m=13.9*i;p=c*3.14159265/180;printf "%.6f %.6f %.1f",-(7.60-m*sin(p)/92000),33.57+m*cos(p)/111000,a+v*i}') 9 27 </dev/null >/dev/null; echo "$l" | while read -r s; do $A emu geo nmea "$s" </dev/null | tr -d '\r' | grep -v OK; done; [ $i = 0 ] && echo "$l"; sleep .8; done
