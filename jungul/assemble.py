from pathlib import Path
import sys
src=Path('web/index.html').read_text()
js='\n'.join(Path('web/'+name+'.js').read_text() for name in ['art','search','dialogue','journal','app'])
html=src.replace('/*JS*/',js).replace('</style>',Path('web/dialogue.css').read_text()+Path('web/journal.css').read_text()+'</style>')
Path('assets/ui.html').write_text(html)
if 'preview' in sys.argv:
    import json
    ss={x.split('\t')[0]:json.loads(x.split('\t')[1]) for x in Path('tests/actual.tsv').read_text().splitlines()}
    mock="""<script>
    const useScores=SCREENS;
    const {port1,port2}=new MessageChannel();
    port1.onmessage=e=>{const m=JSON.parse(e.data);if(m.kind==='search')port1.postMessage(JSON.stringify({kind:'result',id:m.id,scores:useScores[m.text]||[]}))};
    window.postMessage('jungeol-local','*',[port2]);
    </script>""".replace('SCREENS',json.dumps(ss,ensure_ascii=False))
    html=html.replace('/*CATALOG*/[]',Path('tests/catalog.json').read_text()).replace('</body>',mock+'</body>')
    Path('tests/dist').mkdir(exist_ok=True)
    Path('tests/dist/index.html').write_text(html)
    Path('tests/.openai').mkdir(exist_ok=True)
    Path('tests/.openai/hosting.json').write_text('{"static":{"directory":"dist"}}')
