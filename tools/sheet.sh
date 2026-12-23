#!/bin/sh
# Unisce piu' schermate in un foglio: sh tools/sheet.sh <uscita.png> <colonne> <larghezza> file...
OUT=$1; COLS=$2; W=$3; shift 3
N=$#; ROWS=$(( (N + COLS - 1) / COLS )); I=0; IN=""; F=""; L=""
for P in "$@"; do
  IN="$IN -i $P"; F="$F[$I:v]scale=$W:-2,setsar=1[v$I];"; L="$L[v$I]"; I=$((I + 1))
done
# shellcheck disable=SC2086
LAY=$(awk -v n="$N" -v c="$COLS" 'BEGIN{for(i=0;i<n;i++){x="0";for(k=0;k<i%c;k++)x=x"+w0";y="0";for(k=0;k<int(i/c);k++)y=y"+h0";printf "%s%s_%s",(i?"|":""),x,y}}')
ffmpeg -v error -y $IN -filter_complex "$F${L}xstack=inputs=$N:layout=$LAY:fill=black" -frames:v 1 "$OUT"
