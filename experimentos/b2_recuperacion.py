"""B2: fallos de base de datos y recuperacion del microservicio.
No modifica CSV existentes. Requiere ejecutar desde la raiz del PFC.
"""
import argparse
import csv
import datetime as dt
import json
import hashlib
import os
from pathlib import Path
import platform
import subprocess
import time
import urllib.error
import urllib.request


def docker(*args):
    return subprocess.check_output(['docker', *args], text=True, stderr=subprocess.STDOUT).strip()


def container(service):
    ids = docker('compose', 'ps', '-a', '-q', service).splitlines()
    if len(ids) != 1:
        raise RuntimeError(f'{service}: se requiere exactamente un contenedor, encontrados {len(ids)}')
    return ids[0]


def inspect(cid):
    return json.loads(docker('inspect', cid))[0]


def health(cid):
    state = inspect(cid)['State']
    if not state.get('Running', False):
        return state['Status']
    return state.get('Health', {}).get('Status', state['Status'])


def healthy(cid, timeout):
    start = time.perf_counter()
    while time.perf_counter() - start < timeout:
        if health(cid) == 'healthy':
            return time.perf_counter() - start
        time.sleep(.25)
    raise TimeoutError(f'{cid}: no alcanzo estado healthy en {timeout} s')


def request(url, token):
    headers = {'Authorization': f'Bearer {token}'} if token else {}
    req = urllib.request.Request(url, headers=headers)
    start = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=10) as response:
            return response.status, response.read().decode('utf-8', errors='replace'), time.perf_counter()-start
    except urllib.error.HTTPError as error:
        return error.code, error.read().decode('utf-8', errors='replace'), time.perf_counter()-start
    except (urllib.error.URLError, TimeoutError) as error:
        return 0, str(error), time.perf_counter()-start


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--url', required=True, help='URL GET de consulta real a la base, a traves del Gateway')
    parser.add_argument('--db', default='db-eventos')
    parser.add_argument('--servicio', default='servicio-eventos')
    parser.add_argument('--repeticiones', type=int)
    parser.add_argument('--calentamiento', type=int, default=10, help='Consultas 2xx previas que se registran por separado')
    parser.add_argument('--pausas-captura', action='store_true', help='Confirmacion manual para capturas, solo en ensayo')
    parser.add_argument('--ensayo', action='store_true', help='Validacion tecnica; no acredita repeticiones definitivas')
    parser.add_argument('--hipotesis', type=Path, help='Archivo previo de hipotesis; se conserva copia y SHA256')
    parser.add_argument('--espera-bd', type=float, default=20, help='Segundos tras detener la BD antes de observar API/health')
    parser.add_argument('--timeout', type=float, default=180)
    parser.add_argument('--observacion-bd', type=float, default=0, help='Ventana fija posterior al registro de BD detenida para capturas')
    parser.add_argument('--observacion-recuperacion', type=float, default=0, help='Ventana fija posterior al tiempo de recuperacion para capturas')
    parser.add_argument('--salida', required=True, help='Directorio nuevo para esta sesion; nunca se sobrescribe')
    args = parser.parse_args()
    args.repeticiones = args.repeticiones if args.repeticiones is not None else (1 if args.ensayo else 5)
    if args.repeticiones < (1 if args.ensayo else 5) or args.espera_bd < 0 or args.timeout <= 0 or args.calentamiento < 1 or args.observacion_bd < 0 or args.observacion_recuperacion < 0:
        parser.error('Se requieren cinco repeticiones definitivas (o una de ensayo) y tiempos validos.')
    if args.pausas_captura and not args.ensayo:
        parser.error('Las pausas manuales se reservan al ensayo de capturas; la medicion definitiva usa ventanas fijas.')
    token = os.environ.get('B2_TOKEN')
    if not args.ensayo and (not args.hipotesis or not args.hipotesis.is_file()):
        parser.error('Indique --hipotesis con el archivo registrado antes de medir.')
    db, service = container(args.db), container(args.servicio)
    for cid in (db, service):
        if health(cid) != 'healthy':
            raise RuntimeError('Ambos contenedores deben estar healthy antes del experimento.')
    policy = inspect(service)['HostConfig']['RestartPolicy']['Name']
    if policy not in ('always', 'unless-stopped', 'on-failure'):
        raise RuntimeError('El microservicio no tiene una politica automatica de reinicio compatible.')
    proyectos = {inspect(cid).get('Config', {}).get('Labels', {}).get('com.docker.compose.project') for cid in (db, service)}
    if proyectos != {'srei-pe-u2-alm'}:
        raise RuntimeError('B2 solo puede actuar sobre el proyecto local srei-pe-u2-alm.')
    status, _, _ = request(args.url, token)
    if not 200 <= status < 300:
        raise RuntimeError(f'La consulta inicial del API debe responder 2xx; estado obtenido: {status}')
    output = Path(args.salida)
    output.mkdir(parents=True, exist_ok=False)
    metadata = {
        'inicio_utc': dt.datetime.now(dt.timezone.utc).isoformat(),
        'maquina': platform.node(), 'sistema': platform.platform(),
        'python': platform.python_version(), 'docker': docker('version'),
        'compose': docker('compose', 'version'), 'commit': subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip(),
        'configuracion': {k: str(v) if isinstance(v, Path) else v for k, v in vars(args).items()},
        'tipo_sesion': 'ensayo' if args.ensayo else 'definitiva', 'politica_reinicio': policy,
        'metodo_fallo_servicio': 'docker exec <contenedor> kill -TERM 1; se verifica incremento de RestartCount',
        'nota': 'Terminacion controlada de la JVM mediante SIGTERM, no caida abrupta por SIGKILL. No usa docker stop para medir reinicio automatico.',
    }
    if args.hipotesis:
        contenido_hipotesis = args.hipotesis.read_bytes()
        (output/'hipotesis-previa.tex').write_bytes(contenido_hipotesis)
        metadata['hipotesis_sha256'] = hashlib.sha256(contenido_hipotesis).hexdigest()
    codigo_usado = Path(__file__).read_bytes()
    (output/'b2_recuperacion-usado.py').write_bytes(codigo_usado)
    metadata['script_sha256'] = hashlib.sha256(codigo_usado).hexdigest()
    (output/'entorno.json').write_text(json.dumps(metadata, ensure_ascii=False, indent=2), encoding='utf-8')
    def esperar_api():
        limite = time.perf_counter() + args.timeout
        with (output/'http-restauracion.jsonl').open('a', encoding='utf-8') as registro:
            while time.perf_counter() < limite:
                code, body, latency = request(args.url, token)
                registro.write(json.dumps({'instante_utc': dt.datetime.now(dt.timezone.utc).isoformat(), 'estado_http': code, 'respuesta': body, 'latencia_s': latency}, ensure_ascii=False)+'\n')
                registro.flush()
                if 200 <= code < 300: return
                if code in (401, 403): raise RuntimeError('Autenticacion invalida al recuperar el API.')
                time.sleep(.25)
        raise TimeoutError('El API no recupero respuesta 2xx dentro del timeout.')

    with (output/'calentamiento.jsonl').open('x', encoding='utf-8') as registro:
        for n in range(1, args.calentamiento + 1):
            code, body, latency = request(args.url, token)
            registro.write(json.dumps({'numero': n, 'instante_utc': dt.datetime.now(dt.timezone.utc).isoformat(), 'estado_http': code, 'respuesta': body, 'latencia_s': latency}, ensure_ascii=False)+'\n')
            registro.flush()
            if not 200 <= code < 300:
                raise RuntimeError('Calentamiento sin base estable; conservar registros y diagnosticar antes de medir.')
            time.sleep(.25)

    fields = ['repeticion','instante_utc','fase','estado_http','respuesta','latencia_s','health_bd','health_servicio','recuperacion_s','reinicios_antes','reinicios_despues']
    with (output/'b2.csv').open('x', newline='', encoding='utf-8') as file:
        writer = csv.DictWriter(file, fieldnames=fields)
        writer.writeheader()
        def record(n, phase, elapsed='', before='', after=''):
            code, body, latency = request(args.url, token)
            writer.writerow(dict(repeticion=n, instante_utc=dt.datetime.now(dt.timezone.utc).isoformat(), fase=phase,
                estado_http=code, respuesta=body, latencia_s=latency, health_bd=health(db), health_servicio=health(service),
                recuperacion_s=elapsed, reinicios_antes=before, reinicios_despues=after))
            file.flush()
            if phase != 'bd_detenida' and not 200 <= code < 300:
                raise RuntimeError(f'Estado inesperado {code} en {phase}; conservar sesion incompleta.')
            if phase == 'bd_detenida' and not 500 <= code < 600:
                raise RuntimeError(f'La consulta con BD detenida devolvio {code}; revisar dependencia real de datos.')
            if code in (401,403):
                raise RuntimeError('JWT vencido o permisos insuficientes: sesion incompleta; conservar registros y repetir con token valido.')
        for n in range(1, args.repeticiones+1):
            record(n, 'base')
            try:
                docker('stop', db)
                time.sleep(args.espera_bd)
                record(n, 'bd_detenida')
                print(f'CAPTURA_BD: repeticion {n}; ventana {args.observacion_bd:g} s; el CSV ya contiene la respuesta observada.', flush=True)
                if args.pausas_captura:
                    input('ESPERANDO CAPTURA DE BD DETENIDA. Enter solo despues de guardar la imagen: ')
                else:
                    time.sleep(args.observacion_bd)
            finally:
                docker('start', db)
                healthy(db, args.timeout)
                healthy(service, args.timeout)
                esperar_api()
            record(n, 'bd_recuperada')
            before = inspect(service)['RestartCount']
            start = time.perf_counter()
            # La desconexion de exec puede producir salida no cero al morir el PID 1.
            result = subprocess.run(['docker','exec',service,'kill','-TERM','1'], capture_output=True, text=True)
            (output/f'fallo-servicio-{n}.txt').write_text(result.stdout+result.stderr, encoding='utf-8')
            deadline = start + args.timeout
            while time.perf_counter() < deadline:
                state = inspect(service)
                if state['RestartCount'] > before and health(service) == 'healthy':
                    break
                time.sleep(.25)
            else:
                raise TimeoutError('No se verifico reinicio automatico y salud; revisar registro sin atribuir exito.')
            esperar_api()
            elapsed = time.perf_counter()-start
            record(n, 'servicio_recuperado', elapsed, before, state['RestartCount'])
            print(f'CAPTURA_RECUPERACION: repeticion {n}; recuperacion {elapsed:.3f} s; ventana {args.observacion_recuperacion:g} s.', flush=True)
            if args.pausas_captura:
                input('ESPERANDO CAPTURA DE RECUPERACION. Enter solo despues de guardar la imagen: ')
            else:
                time.sleep(args.observacion_recuperacion)
    (output/'COMPLETADO.txt').write_text(('Ensayo tecnico finalizado; no acredita cinco repeticiones.\n' if args.ensayo else 'Secuencia definitiva finalizada; conservar e interpretar los registros.\n'),encoding='utf-8')


if __name__ == '__main__':
    main()
