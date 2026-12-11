"""Carga B3: 20 usuarios, 25 solicitudes por usuario, CSV original por solicitud."""
import csv
import datetime as dt
import json
import os
from pathlib import Path
import time
import gevent
from locust import HttpUser, constant, events, task
from locust.exception import StopUser

OUTPUT = Path(os.environ["B3_CSV"])
REPLICAS = int(os.environ["B3_REPLICAS"])
REPETICION = int(os.environ["B3_REPETICION"])
TOTAL = 500
writer_file = None
writer = None
environment_ref = None
count = active = peak = started = 0
first = last = None

@events.init.add_listener
def initialize(environment, **kwargs):
    global writer_file, writer, environment_ref
    environment_ref = environment
    writer_file = OUTPUT.open("x", encoding="utf-8", newline="")
    writer = csv.DictWriter(writer_file, fieldnames=[
        "repeticion", "replicas", "instante_utc", "cliente", "secuencia",
        "latencia_ms", "estado_http", "bytes", "upstream", "error"])
    writer.writeheader()

@events.request.add_listener
def record(response_time, response_length, response=None, context=None, exception=None, **kwargs):
    global count, first, last
    context = context or {}
    end = time.perf_counter()
    start = context["inicio_perf"]
    first = start if first is None else min(first, start)
    last = end if last is None else max(last, end)
    writer.writerow({
        "repeticion": REPETICION, "replicas": REPLICAS, "instante_utc": context["inicio_utc"],
        "cliente": context["cliente"], "secuencia": context["secuencia"],
        "latencia_ms": response_time, "estado_http": response.status_code if response is not None else 0,
        "bytes": response_length, "upstream": response.headers.get("X-PEU2-Upstream", "") if response is not None else "",
        "error": str(exception) if exception else ""})
    writer_file.flush()
    count += 1
    if count == TOTAL:
        gevent.spawn_later(0, environment_ref.runner.quit)

@events.test_stop.add_listener
def finish(environment, **kwargs):
    if writer_file:
        writer_file.close()
    summary = {"solicitudes": count, "usuarios_iniciados": started, "pico_usuarios": peak,
               "duracion_s": last-first if first is not None and last is not None else None,
               "replicas": REPLICAS, "repeticion": REPETICION}
    OUTPUT.with_suffix(".json").write_text(json.dumps(summary, indent=2)+"\n", encoding="utf-8")

class ConsultaEventos(HttpUser):
    wait_time = constant(0)
    def on_start(self):
        global active, peak, started
        started += 1
        self.client_id = started
        self.sequence = 0
        active += 1
        peak = max(peak, active)

    def on_stop(self):
        global active
        active -= 1

    @task
    def listar(self):
        self.sequence += 1
        context = {"cliente": self.client_id, "secuencia": self.sequence,
                   "inicio_perf": time.perf_counter(), "inicio_utc": dt.datetime.now(dt.timezone.utc).isoformat()}
        with self.client.get("/api/v1/eventos?pagina=1&tamano=10", name="GET eventos",
                             timeout=10, catch_response=True, context=context) as response:
            if response.status_code != 200:
                response.failure("HTTP "+str(response.status_code))
            else:
                try:
                    data = response.json()
                    if not isinstance(data.get("eventos"), list) or data.get("pagina") != 1:
                        response.failure("Estructura inesperada del listado")
                except (ValueError, AttributeError):
                    response.failure("Respuesta no JSON")
        if self.sequence >= 25:
            raise StopUser()
