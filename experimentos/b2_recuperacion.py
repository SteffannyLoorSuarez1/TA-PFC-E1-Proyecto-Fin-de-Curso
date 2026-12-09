"""B2: fallos de base de datos y recuperacion del microservicio.
No modifica CSV existentes. Requiere ejecutar desde la raiz del PFC.
"""
import argparse
import csv
import datetime as dt
import json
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
    return state.get('Health', {}).get('Status', state['Status'])


def healthy(cid, timeout):
    start = time.perf_counter()
    while time.perf_counter() - start < timeout:
        if health(cid) == 'healthy':
            return time.perf_counter() - start
        time.sleep(.25)
    raise TimeoutError(f'{cid}: no alcanzo estado healthy en {timeout} s')


def request(url, token):
    req = urllib.request.Request(url, headers={'Authorization': f'Bearer {token}'})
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
    parser.add_argument('--repeticiones', type=int, default=5)
    parser.add_argument('--espera-bd', type=float, default=20, help='Segundos tras detener la BD antes de observar API/health')
    parser.add_argument('--timeout', type=float, default=180)
    parser.add_argument('--salida', required=True, help='Directorio nuevo para esta sesion; nunca se sobrescribe')
    args = parser.parse_args()
    if args.repeticiones < 5 or args.espera_bd < 0 or args.timeout <= 0:
        parser.error('Se requieren al menos cinco repeticiones y tiempos validos.')
    token = os.environ.get('B2_TOKEN')
    if not token:
        parser.error('Defina B2_TOKEN localmente con un JWT valido; no se guarda en los registros.')
    db, service = container(args.db), container(args.servicio)
    for cid in (db, service):
        if health(cid) != 'healthy':
            raise RuntimeError('Ambos contenedores deben estar healthy antes del experimento.')
    policy = inspect(service)['HostConfig']['RestartPolicy']['Name']
    if policy not in ('always', 'unless-stopped', 'on-failure'):
        raise RuntimeError('El microservicio no tiene una politica automatica de reinicio compatible.')
    status, _, _ = request(args.url, token)
    if not 200 <= status < 300:
        raise RuntimeError(f'La consulta inicial debe funcionar con JWT valido; estado obtenido: {status}')
    output = Path(args.salida)
    output.mkdir(parents=True, exist_ok=False)
    metadata = {
        'inicio_utc': dt.datetime.now(dt.timezone.utc).isoformat(),
        'maquina': platform.node(), 'sistema': platform.platform(),
        'python': platform.python_version(), 'docker': docker('version'),
        'compose': docker('compose', 'version'), 'commit': subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip(),
        'configuracion': vars(args), 'politica_reinicio': policy,
        'metodo_fallo_servicio': 'docker exec <contenedor> kill -KILL 1; se verifica incremento de RestartCount',
        'nota': 'docker stop desactiva el reinicio automatico; por eso se provoca la terminacion del PID 1 desde dentro del contenedor.',
    }
    (output/'entorno.json').write_text(json.dumps(metadata, ensure_ascii=False, indent=2), encoding='utf-8')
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
            if code in (401,403):
                raise RuntimeError('JWT vencido o permisos insuficientes: sesion incompleta; conservar registros y repetir con token valido.')
        for n in range(1, args.repeticiones+1):
            record(n, 'base')
            try:
                docker('stop', db)
                time.sleep(args.espera_bd)
                record(n, 'bd_detenida')
            finally:
                docker('start', db)
                healthy(db, args.timeout)
                healthy(service, args.timeout)
            record(n, 'bd_recuperada')
            before = inspect(service)['RestartCount']
            start = time.perf_counter()
            # La desconexion de exec puede producir salida no cero al morir el PID 1.
            result = subprocess.run(['docker','exec',service,'kill','-KILL','1'], capture_output=True, text=True)
            (output/f'fallo-servicio-{n}.txt').write_text(result.stdout+result.stderr, encoding='utf-8')
            deadline = start + args.timeout
            while time.perf_counter() < deadline:
                state = inspect(service)
                if state['RestartCount'] > before and health(service) == 'healthy':
                    break
                time.sleep(.25)
            else:
                raise TimeoutError('No se verifico reinicio automatico y salud; revisar registro sin atribuir exito.')
            elapsed = time.perf_counter()-start
            record(n, 'servicio_recuperado', elapsed, before, state['RestartCount'])
    (output/'COMPLETADO.txt').write_text('Secuencia finalizada. Revisar e interpretar CSV, errores y estados antes de concluir.\n',encoding='utf-8')


if __name__ == '__main__':
    main()
