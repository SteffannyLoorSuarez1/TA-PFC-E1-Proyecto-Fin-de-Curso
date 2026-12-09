"""Genera tabla CSV, tabla LaTeX y graficos de B1 a partir de una sesion completa."""
import argparse
from collections import defaultdict
import csv
import hashlib
import json
import math
from pathlib import Path
import statistics as st
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt


def main():
 p=argparse.ArgumentParser(description=__doc__)
 p.add_argument('sesion',type=Path)
 p.add_argument('--salida',type=Path,required=True)
 p.add_argument('--permitir-ensayo',action='store_true')
 a=p.parse_args()
 if not (a.sesion/'COMPLETADO.txt').exists():p.error('Sesion incompleta; revisar logs antes de analizar.')
 meta=json.loads((a.sesion/'entorno.json').read_text(encoding='utf-8'))
 ensayo=meta.get('tipo')=='ensayo'
 if ensayo and not a.permitir_ensayo:p.error('Es un ensayo, no una medicion definitiva. Use --permitir-ensayo para diagnostico.')
 csvpath=a.sesion/'b1.csv'
 if not ensayo:
  manifest=a.sesion/'SHA256SUMS'
  if not manifest.exists():p.error('Sellar primero los CSV con experimentos/sellar_csv.py.')
  expected=hashlib.sha256(csvpath.read_bytes()).hexdigest()+'  b1.csv'
  if expected not in manifest.read_text(encoding='utf-8').splitlines():p.error('Hash b1.csv no coincide con SHA256SUMS.')
 groups=defaultdict(list); seen=set()
 with csvpath.open(encoding='utf-8',newline='') as f:
  for r in csv.DictReader(f):
   key=(int(r['repeticion']),r['variante'],r['condicion'])
   if key in seen:raise ValueError('Fila duplicada: '+str(key))
   seen.add(key)
   for name in ['duracion_s','tamano_bytes']:
    value=float(r[name])
    if not math.isfinite(value) or value<=0:raise ValueError('Valor invalido: '+name)
   if r['condicion']=='arranque' and r['salud_final']!='healthy':raise ValueError('Arranque no saludable')
   groups[(r['variante'],r['condicion'])].append(r)
 expected={(n,v,c) for n in range(1,meta['repeticiones']+1) for v in ['single','multi'] for c in ['sin_cache','con_cache_cambio','arranque']}
 if seen!=expected:raise ValueError('Cobertura de repeticiones/variantes/condiciones incompleta o inesperada.')
 if not ensayo and meta['repeticiones']<3:raise ValueError('Se requieren al menos tres repeticiones.')
 a.salida.mkdir(parents=True,exist_ok=False)
 rows=[]
 for (variant,condition),values in sorted(groups.items()):
  times=[float(r['duracion_s']) for r in values]
  rows.append(dict(variante=variant,condicion=condition,n=len(values),media_s=st.mean(times),desviacion_s=st.stdev(times) if len(times)>1 else 0,
    tamano_medio_MiB=st.mean(float(r['tamano_bytes'])/1024**2 for r in values)))
 with (a.salida/'resumen_b1.csv').open('x',newline='',encoding='utf-8') as f:
  w=csv.DictWriter(f,fieldnames=list(rows[0]));w.writeheader();w.writerows(rows)
 labels={'single':'Una etapa','multi':'Multietapa','sin_cache':'Sin cache','con_cache_cambio':'Con cache y cambio','arranque':'Arranque saludable'}
 note='ENSAYO - no corresponde a resultados definitivos' if ensayo else 'Medias y desviacion estandar muestral'
 for condition in ['sin_cache','con_cache_cambio','arranque']:
  vals=[next(r for r in rows if r['variante']==v and r['condicion']==condition) for v in ['single','multi']]
  fig,ax=plt.subplots(figsize=(6.5,4.2));ax.bar([labels[r['variante']] for r in vals],[r['media_s'] for r in vals],yerr=[r['desviacion_s'] for r in vals],capsize=5,color=['#527a99','#208778'])
  ax.set_ylabel('Tiempo (s)');ax.set_title('B1: '+labels[condition],pad=30);ax.text(.5,1.02,note,transform=ax.transAxes,ha='center',fontsize=8)
  fig.tight_layout();fig.savefig(a.salida/f'b1_{condition}.png',dpi=180);plt.close(fig)
 vals=[next(r for r in rows if r['variante']==v and r['condicion']=='sin_cache') for v in ['single','multi']]
 fig,ax=plt.subplots(figsize=(6.5,4.2));ax.bar([labels[r['variante']] for r in vals],[r['tamano_medio_MiB'] for r in vals],color=['#527a99','#208778']);ax.set_ylabel('Tamano de imagen (MiB)');ax.set_title('B1: tamano de imagen',pad=30);ax.text(.5,1.02,note,transform=ax.transAxes,ha='center',fontsize=8);fig.tight_layout();fig.savefig(a.salida/'b1_tamano.png',dpi=180);plt.close(fig)
 lines=[r'\begin{tabular}{llrrr}',r'\toprule',r'Variante & Condicion & $n$ & Media (s) & DE (s) \\',r'\midrule']
 for r in rows:lines.append(f"{labels[r['variante']]} & {labels[r['condicion']]} & {r['n']} & {r['media_s']:.3f} & {r['desviacion_s']:.3f} "+r'\\')
 lines.extend([r'\bottomrule',r'\end{tabular}'])
 (a.salida/'tabla_b1.tex').write_text('\n'.join(lines)+'\n',encoding='utf-8')
 (a.salida/'procedencia.json').write_text(json.dumps({'sesion':str(a.sesion.resolve()),'tipo':meta['tipo'],'sha256_b1_csv':hashlib.sha256(csvpath.read_bytes()).hexdigest(),'advertencia':note},ensure_ascii=False,indent=2),encoding='utf-8')
 print('Analisis generado en',a.salida)

if __name__=='__main__':main()
