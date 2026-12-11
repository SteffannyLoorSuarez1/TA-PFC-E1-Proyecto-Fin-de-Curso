import csv,datetime as dt,json,platform,subprocess,time,urllib.request,urllib.error
from pathlib import Path
R=Path(r'C:\Users\jhosu\OneDrive\Desktop\Aplicaciones Distribuidas\GrupoALM\GA-SUM-03-PE-U2\PFC-SREI')
OUT=R/'.ensayos'/('diagnostico-504-'+dt.datetime.now().strftime('%Y%m%d-%H%M%S'));OUT.mkdir(parents=True)
def docker(*args):return subprocess.check_output(['docker',*args],cwd=R,text=True,encoding='utf-8',errors='replace',stderr=subprocess.STDOUT,timeout=180).strip()
def cid(name):return docker('compose','ps','-q',name)
def state(c):
 d=json.loads(docker('inspect',c))[0]
 return {'nombre':d['Name'],'estado':d['State']['Status'],'salud':d['State'].get('Health',{}).get('Status'),'reinicios':d['RestartCount'],'oom':d['State']['OOMKilled'],'imagen':d['Image']}
def ready(c):
 end=time.perf_counter()+150
 while time.perf_counter()<end:
  if state(c)['salud']=='healthy':return
  time.sleep(.5)
 raise RuntimeError('Gateway no saludable')
rows=[]
def get(phase,n):
 start=time.perf_counter(); now=dt.datetime.now(dt.timezone.utc).isoformat()
 try:
  with urllib.request.urlopen('http://127.0.0.1:18000/api/v1/eventos?pagina=1&tamano=10',timeout=10) as r:code,body=r.status,r.read().decode()
 except urllib.error.HTTPError as e:code,body=e.code,e.read().decode()
 except (urllib.error.URLError,TimeoutError) as e:code,body=0,str(e)
 row={'fase':phase,'numero':n,'instante_utc':now,'estado_http':code,'latencia_ms':round((time.perf_counter()-start)*1000,3),'respuesta':body};rows.append(row)
 with (OUT/'peticiones.jsonl').open('a',encoding='utf-8') as f:f.write(json.dumps(row,ensure_ascii=False)+'\n')
 print(json.dumps(row,ensure_ascii=False),flush=True)
 return row
metadata={'inicio_utc':dt.datetime.now(dt.timezone.utc).isoformat(),'host':platform.node(),'sistema':platform.platform(),'head':subprocess.check_output(['git','rev-parse','HEAD'],cwd=R,text=True).strip(),'plan':'10 llamadas iniciales, 30 s de reposo, 5 llamadas; 3 reinicios de solo gateway con consulta directa previa y 5 llamadas por reinicio; sin cambiar timeouts','limites_gateway_ms':{'conexion':500,'respuesta':1800,'time_limiter':2000},'docker':docker('version','--format','{{.Server.Version}}'),'docker_memoria_bytes':docker('info','--format','{{.MemTotal}}'),'estado_inicial':{s:state(cid(s)) for s in ['gateway','servicio-eventos','db-eventos']}}
(OUT/'entorno.json').write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf-8')
for n in range(1,11):get('inicial_calentamiento',n);time.sleep(.2)
time.sleep(30)
for n in range(1,6):get('tras_reposo_30s',n);time.sleep(.2)
for rep in range(1,4):
 direct=docker('compose','exec','-T','gateway','sh','-c','time wget -S -O - "http://servicio-eventos:8080/api/v1/eventos?pagina=1&tamano=10"')
 (OUT/f'directa-antes-{rep}.log').write_text(direct,encoding='utf-8')
 docker('compose','restart','gateway');ready(cid('gateway'))
 for n in range(1,6):get(f'gateway_reiniciado_{rep}',n);time.sleep(.2)
(OUT/'contenedores.log').write_text(docker('compose','logs','--no-color','--since','20m','gateway','servicio-eventos'),encoding='utf-8')
(OUT/'resumen.json').write_text(json.dumps({'peticiones':len(rows),'estados':{str(c):sum(r['estado_http']==c for r in rows) for c in sorted({r['estado_http'] for r in rows})},'estado_final':{s:state(cid(s)) for s in ['gateway','servicio-eventos','db-eventos']}},ensure_ascii=False,indent=2),encoding='utf-8')
print('SALIDA='+str(OUT),flush=True)
