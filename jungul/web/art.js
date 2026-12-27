const icons={
search:'<circle cx="10.5" cy="10.5" r="7.5"/><path d="m16 16 5 5"/>',
mic:'<rect x="9" y="2" width="6" height="13" rx="3"/><path d="M5 10v1a7 7 0 0 0 14 0v-1M12 18v4"/>',
bookmark:'<path d="M5 5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16l-7-4-7 4Z"/>',
home:'<path d="M3 9.5 12 2l9 7.5V20a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1Z"/>',
grid:'<rect x="3" y="3" width="7" height="7" rx="2"/><rect x="14" y="3" width="7" height="7" rx="2"/><rect x="3" y="14" width="7" height="7" rx="2"/><rect x="14" y="14" width="7" height="7" rx="2"/>',
gear:'<circle cx="12" cy="12" r="3.5"/><path d="M9.5 2h5l.7 2.6 2.1 1.2 2.6-.6 2.1 4.1-1.9 2v2.1l1.9 1.9-2.4 4-2.5-.6-2.1 1.1-.7 2.2H9.7L9 19.7l-2.1-1.2-2.5.6-2.4-4 1.9-2v-2.3L2 8.9l2.3-4.1 2.6.7L9 4.3Z"/>',
back:'<path d="m15 5-7 7 7 7"/>',play:'<path d="M6 4.6q0-1.8 1.5-1l13 7.4q1.4 1 0 2l-13 7.4Q6 21.2 6 19.4Z"/>',
repeat:'<path d="m14 2 4 4-4 4M18 6H8a5 5 0 0 0-5 5m7 11-4-4 4-4m-4 4h10a5 5 0 0 0 5-5"/>',
replay:'<path d="M3 4v6h6M3 10a9 9 0 1 1 .9 7"/>',shuffle:'<path d="M4 6h3c5 0 5 12 10 12h4m-4-4 4 4-4 4m0-20 4 4-4 4M4 18h3c1.2 0 2.35-.8 3.1-2m4-8c.9-1.3 1.9-2 3-2H21"/>',
clock:'<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
coffee:'<path d="M3 8h14v6a6 6 0 0 1-6 6H9a6 6 0 0 1-6-6ZM17 9h1a3.5 3.5 0 0 1 0 7h-1M7 2v2m4-2v2m4-2v2"/>',
chat:'<path d="M3 12a9 9 0 1 1 4 7.5L3 21l.9-5Z"/><path d="M8 12h.1m3.9 0h.1m3.9 0h.1"/>',
bag:'<rect x="3" y="7" width="18" height="14" rx="3"/><path d="M9 7V3h6v4M8 12v4m8-4v4"/>',
work:'<rect x="2" y="5" width="20" height="14" rx="3"/><path d="M9 22h6m-3-3v3M7 10h5m-5 4h9"/>',
sun:'<circle cx="12" cy="12" r="5"/><path d="M12 2v2m0 16v2m10-10h-2M4 12H2m3-7 1 1m12 12 1 1M5 19l1-1M18 6l1-1"/>',
voice:'<path d="M3 10v4m5-8v12m4-15v18m4-14v10m5-7v4"/>',tick:'<path d="m4 12 5 5L20 6"/>',
x:'<path d="m6 6 12 12M18 6 6 18"/>',
};
const icon=k=>'<svg class="ico" aria-hidden="true" viewBox="0 0 24 24">'+icons[k]+'</svg>';
const logo='<svg aria-hidden="true" viewBox="0 0 36 36"><path fill="#583af0" d="M2 16Q2 2 18 2q16 0 16 14 0 15-16 15a22 22 0 0 1-5-.6L6 34q-1 0-.8-1L6 26Q2 23 2 16"/><path d="M10 15v4m5-8v11m6-13v15m5-10v5" stroke="white" stroke-width="3.3" stroke-linecap="round"/></svg>';
const pal=`<svg class="pal" aria-hidden="true" viewBox="0 0 164 140">
<defs>
<linearGradient id="juice" x1=".22" y1="0" x2=".7" y2="1"><stop stop-color="#bbadff"/><stop offset=".62" stop-color="#9074fc"/><stop offset="1" stop-color="#613be1"/></linearGradient>
<linearGradient id="candy" x1=".1" y1="0" x2=".95" y2="1"><stop stop-color="#ffeca8"/><stop offset=".55" stop-color="#ffc63d"/><stop offset="1" stop-color="#ff8f39"/></linearGradient>
<linearGradient id="band" x1=".6" x2="1" y1="0" y2=".6"><stop stop-color="#413180"/><stop offset="1" stop-color="#302056"/></linearGradient>
</defs>
<ellipse cx="86" cy="126" rx="44" ry="5" fill="#eeeafa"/>
<g transform="rotate(9 85 70)">
<path d="M31 77Q27 7 87 10Q141 11 138 81" stroke="url(#band)" fill="none" stroke-width="12"/>
<rect x="17" y="55" width="32" height="43" rx="15" fill="#362968"/>
<path d="M28 70Q27 24 83 24Q137 23 137 68Q138 111 84 112L59 111L40 123Q34 125 36 117L40 101Q28 89 28 70Z" fill="url(#juice)"/>
<path d="M42 51Q50 34 76 32" fill="none" stroke="#d8d0ff" opacity=".7" stroke-width="5" stroke-linecap="round"/>
<g fill="#292042"><ellipse cx="58" cy="66" rx="5.2" ry="8.4"/><ellipse cx="94" cy="65" rx="5.2" ry="8.4"/><path d="M69 77q8 12 16-1" fill="none" stroke="#292042" stroke-width="4.5" stroke-linecap="round"/></g>
<g fill="#ffb1ca"><ellipse cx="47" cy="80" rx="7" ry="4"/><ellipse cx="104" cy="77" rx="7" ry="4"/></g>
<rect x="119" y="52" width="32" height="50" rx="16" fill="#382a6c"/><rect x="126" y="55" width="27" height="43" rx="14" fill="url(#candy)"/>
<path d="M142 62q7 1 6 12" fill="none" stroke="#fff4bf" opacity=".8" stroke-width="3.5" stroke-linecap="round"/></g>
<path fill="url(#candy)" d="M19 15Q21 30 33 31Q21 34 19 46Q16 34 6 31Q17 28 19 15M143 11Q145 21 153 22Q145 24 143 33Q141 24 133 22Q141 20 143 11"/>
<circle cx="12" cy="99" r="4" fill="#c2afff"/></svg>`;
