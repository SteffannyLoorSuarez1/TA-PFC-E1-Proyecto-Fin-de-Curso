"""Orquesta B3 exclusivamente en srei-pe-u2-alm; no borra volúmenes."""
import argparse
import collections
import csv
import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import platform
import subprocess
import sys
import time
import urllib.request
import urllib.error

def docker(*args):
    return subprocess.check_output(["docker", *args], text=True, stderr=subprocess.STDOUT).strip()

def scale(n, logfile):
    command = ["docker", "compose", "-p", "srei-pe-u2-alm", "up", "-d", "--no-build",
               "--wait", "--wait-timeout", "180", "--scale", f"servicio-eventos={n}",
               "servicio-eventos", "balanceador-eventos", "gateway"]
    with logfile.open("x", encoding="utf-8") as log:
        subprocess.run(command, stdout=log, stderr=subprocess.STDOUT, check=True)
    ids = docker("compose", "-p", "srei-pe-u2-alm", "ps", "-q", "servicio-eventos").splitlines()
    if len(ids) != n:
        raise RuntimeError(f"Se esperaban {n} replicas, observadas {len(ids)}")
    selected = []
    for cid in ids:
        obj = json.loads(docker("inspect", cid))[0]
        if obj["Config"]["Labels"]["com.docker.compose.project"] != "srei-pe-u2-alm":
            raise RuntimeError("Proyecto incorrecto")
        if obj["State"].get("Health", {}).get("Status") != "healthy":
            raise RuntimeError("Replica no saludable")
        selected.append({"id": cid, "imagen": obj["Image"], "salud": obj["State"]["Health"]["Status"],
                         "ips": [net["IPAddress"] for net in obj["NetworkSettings"]["Networks"].values()]})
    if len({c["imagen"] for c in selected}) != 1:
        raise RuntimeError("Las replicas no usan la misma imagen")
    return selected

def request(url):
    before = time.perf_counter()
    try:
        with urllib.request.urlopen(url, timeout=10) as r:
            body = r.read().decode("utf-8")
            return {"estado_http": r.status, "latencia_s": time.perf_counter()-before,
                    "upstream": r.headers.get("X-PEU2-Upstream", ""), "respuesta": body}
    except urllib.error.HTTPError as e:
        return {"estado_http": e.code, "latencia_s": time.perf_counter()-before,
                "upstream": e.headers.get("X-PEU2-Upstream", ""), "respuesta": e.read().decode("utf-8", errors="replace")}
    except (urllib.error.URLError, TimeoutError) as e:
        return {"estado_http": 0, "latencia_s": time.perf_counter()-before, "upstream": "", "respuesta": str(e)}

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--salida", type=Path, required=True)
    parser.add_argument("--base-url", default="http://127.0.0.1:18000")
    parser.add_argument("--ensayo", action="store_true")
    args = parser.parse_args()
    if args.base_url not in ("http://127.0.0.1:18000", "http://localhost:8000", "http://127.0.0.1:8000"):
        parser.error("Utilice el Gateway local de esta practica")
    args.salida.mkdir(parents=True, exist_ok=False)
    root = args.salida.resolve()
    snapshots = ["experimentos/b3_escalado.py", "experimentos/locust_b3.py",
                 "experimentos/requirements-b3.txt", "docs/secciones/pe-u2-b3-protocolo.tex",
                 "docker-compose.yml", "nginx/eventos.conf"]
    hashes = {}
    for source in snapshots:
        path = Path(source); hashes[source] = hashlib.sha256(path.read_bytes()).hexdigest()
        target = root/"fuentes"/source
        target.parent.mkdir(parents=True, exist_ok=True); target.write_bytes(path.read_bytes())
    info = json.loads(docker("info", "--format", "{{json .}}"))
    environment = {"inicio_utc": dt.datetime.now(dt.timezone.utc).isoformat(), "tipo": "ensayo" if args.ensayo else "definitivo",
                   "operador": "Jordan Loor", "equipo": platform.node(), "sistema": platform.platform(),
                   "python": platform.python_version(), "locust": subprocess.check_output([sys.executable, "-m", "locust", "--version"], text=True).strip(),
                   "docker": docker("version", "--format", "{{.Server.Version}}"), "compose": docker("compose", "version"),
                   "recursos_docker": {"cpu_logicas": info["NCPU"], "memoria_bytes": info["MemTotal"]},
                   "git_head": subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip(),
                   "git_estado": subprocess.check_output(["git", "status", "--short"], text=True),
                   "parametros": {"base_url": args.base_url, "usuarios": 20, "solicitudes": 500,
                                  "solicitudes_por_usuario": 25, "calentamiento_por_replica": 100,
                                  "repeticiones": 1 if args.ensayo else 3}, "fuentes_sha256": hashes}
    (root/"entorno.json").write_text(json.dumps(environment, ensure_ascii=False, indent=2)+"\n", encoding="utf-8")
    url = args.base_url+"/api/v1/eventos?pagina=1&tamano=10"
    summaries = []
    try:
        for rep in range(1, (1 if args.ensayo else 3)+1):
            for n in ([1, 3] if rep % 2 else [3, 1]):
                prefix = root/f"r{rep}-n{n}"
                print(f"B3: repeticion {rep}, escalando a {n} replica(s)", flush=True)
                replicas = scale(n, prefix.with_suffix(".compose.log"))
                prefix.with_suffix(".contenedores.json").write_text(json.dumps(replicas, indent=2)+"\n", encoding="utf-8")
                upstreams = set(); stable = 0; deadline = time.perf_counter()+180
                with prefix.with_suffix(".preflight.jsonl").open("x", encoding="utf-8") as log:
                    while time.perf_counter() < deadline:
                        sample = request(url); sample["instante_utc"] = dt.datetime.now(dt.timezone.utc).isoformat()
                        log.write(json.dumps(sample, ensure_ascii=False)+"\n"); log.flush()
                        stable = stable+1 if sample["estado_http"] == 200 else 0
                        if sample["estado_http"] == 200 and sample["upstream"]: upstreams.add(sample["upstream"])
                        if stable >= 10 and len(upstreams) == n: break
                        time.sleep(.25)
                    else: raise RuntimeError("No se estabilizaron API y upstreams; conservar esta sesion")
                warm = collections.Counter()
                with prefix.with_suffix(".calentamiento.jsonl").open("x", encoding="utf-8") as log:
                    for i in range(n*100):
                        sample = request(url); sample["numero"] = i+1
                        log.write(json.dumps(sample, ensure_ascii=False)+"\n"); log.flush()
                        if sample["estado_http"] != 200: raise RuntimeError("Calentamiento sin base estable")
                        warm[sample["upstream"]] += 1
                env = os.environ.copy()
                env.update(B3_CSV=str(prefix.with_suffix(".csv")), B3_REPLICAS=str(n), B3_REPETICION=str(rep))
                command = [sys.executable, "-m", "locust", "-f", "experimentos/locust_b3.py",
                           "--headless", "--host", args.base_url, "--users", "20", "--spawn-rate", "1000",
                           "--only-summary", "--run-time", "120s", "--exit-code-on-error", "0"]
                with prefix.with_suffix(".locust.log").open("x", encoding="utf-8") as log:
                    subprocess.run(command, env=env, stdout=log, stderr=subprocess.STDOUT, check=True)
                summary = json.loads(prefix.with_suffix(".json").read_text(encoding="utf-8"))
                rows = list(csv.DictReader(prefix.with_suffix(".csv").open(encoding="utf-8")))
                counts = collections.Counter(int(row["cliente"]) for row in rows)
                if len(rows) != 500 or len(counts) != 20 or set(counts.values()) != {25} or summary["pico_usuarios"] != 20:
                    raise RuntimeError("La carga no completo 500 solicitudes y 20 usuarios; conservar datos")
                summary["calentamiento_por_upstream"] = dict(warm)
                summaries.append(summary)
                print(f"B3 registrada: rep={rep} replicas={n} n={len(rows)} clientes=20 duracion={summary['duracion_s']:.3f}s", flush=True)
        (root/"resumen-ejecucion.json").write_text(json.dumps(summaries, indent=2)+"\n", encoding="utf-8")
        (root/"COMPLETADO.txt").write_text("Ensayo B3 completo; no acredita tres repeticiones.\n" if args.ensayo else "B3 completo: tres repeticiones por escenario, 500 solicitudes y 20 clientes.\n", encoding="utf-8")
    finally:
        print("B3: restaurando una replica", flush=True)
        scale(1, root/"restauracion.compose.log")

if __name__ == "__main__":
    main()
