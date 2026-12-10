"""B1: compara imagen monoetapa y multietapa sin editar el codigo de trabajo."""
import argparse
import csv
import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import platform
import shutil
import subprocess
import tempfile
import time

FIELDS=['repeticion','variante','condicion','inicio_utc','duracion_s','tamano_bytes','imagen_id','salud_final']

def run(*args):
    return subprocess.check_output(['docker',*args],text=True,stderr=subprocess.STDOUT).strip()

def info(cid):
    return json.loads(run('inspect',cid))[0]

def immutable(tag):
    run('pull',tag)
    digests=json.loads(run('image','inspect',tag))[0]['RepoDigests']
    if not digests: raise RuntimeError('No se pudo fijar digest para '+tag)
    return digests[0]

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--salida',type=Path,required=True)
    p.add_argument('--repeticiones',type=int,default=3)
    p.add_argument('--ensayo',action='store_true')
    p.add_argument('--hipotesis',help='Hipotesis previa del equipo, con direccion y valor esperado; obligatoria en medicion definitiva')
    p.add_argument('--timeout',type=float,default=240)
    a=p.parse_args()
    if a.repeticiones<1 or (not a.ensayo and a.repeticiones<3): p.error('Minimo tres repeticiones definitivas, o una de ensayo.')
    if not a.ensayo and not a.hipotesis: p.error('Registrar hipotesis del equipo antes de medir.')
    if a.timeout<=0:p.error('Timeout debe ser positivo.')
    root=Path.cwd(); source=root/'src/servicio-eventos'
    if not (source/'pom.xml').exists():p.error('Ejecutar desde la raiz del PFC.')
    if not (root/'.env').exists():p.error('Falta .env local.')
    if not shutil.which('docker'):p.error('Docker no disponible.')
    # Lee solo informacion del contenedor y configura el ensayo contra la BD de este Compose.
    ids=run('compose','ps','-q','db-eventos').splitlines()
    if len(ids)!=1:raise RuntimeError('Se requiere exactamente una base de eventos activa en este proyecto.')
    db=info(ids[0])
    if db['State'].get('Health',{}).get('Status')!='healthy':raise RuntimeError('Base de eventos no saludable.')
    networks=list(db['NetworkSettings']['Networks'])
    if len(networks)!=1:raise RuntimeError('Seleccion de red ambigua; revisar configuracion de BD.')
    a.salida.mkdir(parents=True,exist_ok=False)
    out=a.salida.resolve()
    (out/'plantillas').mkdir()
    for name in ['Dockerfile.single','Dockerfile.multi','SaludB1.java']:
        shutil.copy2(root/'experimentos/b1'/name,out/'plantillas'/name)
    # Las descargas se realizan antes de medir construcciones.
    builder=immutable('maven:3.9-eclipse-temurin-21')
    runtime=immutable('eclipse-temurin:21-jre-alpine')
    dirty=subprocess.check_output(['git','status','--porcelain'],text=True)
    hashes={str(f.relative_to(source)):hashlib.sha256(f.read_bytes()).hexdigest() for f in sorted(source.rglob('*')) if f.is_file() and 'target' not in f.parts and '.git' not in f.parts}
    metadata={'inicio_utc':dt.datetime.now(dt.timezone.utc).isoformat(),'tipo':'ensayo' if a.ensayo else 'medicion',
      'hipotesis':a.hipotesis,'repeticiones':a.repeticiones,'maquina':platform.node(),'sistema':platform.platform(),
      'docker':run('version'),'compose':run('compose','version'),'docker_info':run('info','--format','{{json .}}'),
      'builder':builder,'runtime':runtime,'red_bd':networks[0],
      'commit':subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip(),'estado_git':dirty,'sha256_fuentes':hashes,'sha256_plantillas':{name:hashlib.sha256((root/'experimentos/b1'/name).read_bytes()).hexdigest() for name in ['Dockerfile.single','Dockerfile.multi','SaludB1.java']},
      'protocolo':'Orden alterno por repeticion. Construccion sin cache; arranque hasta healthy; copia temporal con comentario Java; construccion con cache.',
      'limites':'No mide descarga inicial. --no-cache no elimina cache de SO ni cache remota de Maven. El arranque incluye docker run y sondeo. BD y resto del PFC siguen activos.'}
    (out/'entorno.json').write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf-8')
    with tempfile.TemporaryDirectory(prefix='srei-b1-') as temp:
      context=Path(temp)/'servicio'
      shutil.copytree(source,context,ignore=shutil.ignore_patterns('target','.git','.env','.env.*','__pycache__'))
      for name in ['Dockerfile.single','Dockerfile.multi','SaludB1.java']:
        shutil.copy2(root/'experimentos/b1'/name,context/name)
      java=context/'src/main/java/ec/edu/uteq/srei/servicioeventos/ServicioEventosApplication.java'
      original=java.read_bytes()
      with (out/'b1.csv').open('x',newline='',encoding='utf-8') as stream:
       writer=csv.DictWriter(stream,fieldnames=FIELDS);writer.writeheader()
       for n in range(1,a.repeticiones+1):
        variants=['single','multi'] if n%2 else ['multi','single']
        for variant in variants:
         java.write_bytes(original)
         image=f'srei-b1-{out.name.lower().replace("_","-")}:{variant}-{n}'
         for condition in ['sin_cache','con_cache_cambio']:
          if condition=='con_cache_cambio':java.write_bytes(original+f'\n// Cambio experimental B1: {variant} rep {n} sesion {out.name}\n'.encode('utf-8'))
          args=['docker','build','--progress=plain','--build-arg','MAVEN_BASE='+builder,'--build-arg','RUNTIME_BASE='+runtime,'-f',str(context/f'Dockerfile.{variant}'),'-t',image]
          if condition=='sin_cache':args.append('--no-cache')
          args.append(str(context));start=time.perf_counter();utc=dt.datetime.now(dt.timezone.utc).isoformat()
          with (out/f'{n}-{variant}-{condition}.log').open('x',encoding='utf-8') as log:
           subprocess.run(args,stdout=log,stderr=subprocess.STDOUT,text=True,check=True)
          elapsed=time.perf_counter()-start
          imageinfo=json.loads(run('image','inspect',image))[0]
          writer.writerow(dict(repeticion=n,variante=variant,condicion=condition,inicio_utc=utc,duracion_s=elapsed,tamano_bytes=imageinfo['Size'],imagen_id=imageinfo['Id'],salud_final=''));stream.flush()
          print(f'{n}/{a.repeticiones} {variant} {condition}: {elapsed:.3f} s',flush=True)
          if condition=='sin_cache':
           cid=None;start=time.perf_counter();utc=dt.datetime.now(dt.timezone.utc).isoformat()
           try:
            cid=run('run','-d','--network',networks[0],'--env-file',str(root/'.env'),'-e','EVENTOS_DB_HOST=db-eventos','-e','EVENTOS_DB_PORT=5432','-e','SPRING_PROFILES_ACTIVE=poc',image)
            while time.perf_counter()-start<a.timeout:
             state=info(cid)['State'];health=state.get('Health',{}).get('Status',state['Status'])
             if health=='healthy':break
             if state['Status'] in ('exited','dead'):raise RuntimeError('El contenedor termino antes de estar saludable.')
             time.sleep(.25)
            else:raise TimeoutError('No alcanzo healthy en el plazo previsto.')
            elapsed=time.perf_counter()-start
            writer.writerow(dict(repeticion=n,variante=variant,condicion='arranque',inicio_utc=utc,duracion_s=elapsed,tamano_bytes=imageinfo['Size'],imagen_id=imageinfo['Id'],salud_final=health));stream.flush()
            print(f'{n}/{a.repeticiones} {variant} arranque: {elapsed:.3f} s',flush=True)
           finally:
            if cid:
             (out/f'{n}-{variant}-arranque.log').write_text(run('logs',cid),encoding='utf-8')
             run('rm','-f',cid)
    (out/'COMPLETADO.txt').write_text('Secuencia completada; revisar registros y amenazas antes de interpretar.\n',encoding='utf-8')

if __name__=='__main__':main()
